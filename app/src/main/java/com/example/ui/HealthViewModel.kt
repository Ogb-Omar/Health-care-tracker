package com.example.ui

import android.app.Application
import android.location.Location
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.HealthCenterEntity
import com.example.data.HealthDatabase
import com.example.data.HealthRepository
import com.example.data.PatientEntity
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed class MapUiEvent {
    data class FlyTo(val lat: Double, val lon: Double, val zoom: Int = 16) : MapUiEvent()
    data class OpenPopup(val type: String, val id: Long) : MapUiEvent()
}

class HealthViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: HealthRepository

    init {
        val database = HealthDatabase.getDatabase(application, viewModelScope)
        repository = HealthRepository(database.patientDao, database.healthCenterDao)
    }

    // Patients flow
    val patients: StateFlow<List<PatientEntity>> = repository.allPatients
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Center filtering
    val centerSearchQuery = MutableStateFlow("")
    val selectedCenterType = MutableStateFlow("All") // "All", "Pharmacy", "Clinic", "Hospital", "Health Center"

    // Raw health centers flow
    val allCenters: StateFlow<List<HealthCenterEntity>> = repository.allCenters
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Filtered health centers flow
    val filteredCenters: StateFlow<List<HealthCenterEntity>> = combine(
        allCenters,
        centerSearchQuery,
        selectedCenterType
    ) { centers, query, type ->
        centers.filter { center ->
            val matchesQuery = center.name.contains(query, ignoreCase = true) ||
                    center.address.contains(query, ignoreCase = true) ||
                    center.servicesOffered.contains(query, ignoreCase = true)
            
            val matchesType = type == "All" || center.type.equals(type, ignoreCase = true)
            
            matchesQuery && matchesType
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Selection States
    private val _selectedPatientId = MutableStateFlow<Long?>(null)
    val selectedPatientId = _selectedPatientId.asStateFlow()

    private val _selectedCenterId = MutableStateFlow<Long?>(null)
    val selectedCenterId = _selectedCenterId.asStateFlow()

    val selectedPatient: StateFlow<PatientEntity?> = combine(patients, _selectedPatientId) { patientList, selectedId ->
        patientList.find { it.id == selectedId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val selectedCenter: StateFlow<HealthCenterEntity?> = combine(allCenters, _selectedCenterId) { centerList, selectedId ->
        centerList.find { it.id == selectedId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // User GPS location
    private val _userLocation = MutableStateFlow<Location?>(null)
    val userLocation = _userLocation.asStateFlow()

    // Map Event flow to WebView
    private val _mapEvents = MutableSharedFlow<MapUiEvent>()
    val mapEvents: SharedFlow<MapUiEvent> = _mapEvents.asSharedFlow()

    fun selectPatient(id: Long?, triggerFlyTo: Boolean = true) {
        _selectedPatientId.value = id
        _selectedCenterId.value = null // deselect center
        if (id != null && triggerFlyTo) {
            viewModelScope.launch {
                val patient = patients.value.find { it.id == id }
                if (patient != null) {
                    _mapEvents.emit(MapUiEvent.FlyTo(patient.latitude, patient.longitude, 16))
                    _mapEvents.emit(MapUiEvent.OpenPopup("patient", id))
                }
            }
        }
    }

    fun selectCenter(id: Long?, triggerFlyTo: Boolean = true) {
        _selectedCenterId.value = id
        _selectedPatientId.value = null // deselect patient
        if (id != null && triggerFlyTo) {
            viewModelScope.launch {
                val center = allCenters.value.find { it.id == id }
                if (center != null) {
                    _mapEvents.emit(MapUiEvent.FlyTo(center.latitude, center.longitude, 16))
                    _mapEvents.emit(MapUiEvent.OpenPopup("center", id))
                }
            }
        }
    }

    // Set User GPS Location manually or from system services
    fun updateUserLocation(lat: Double, lon: Double) {
        val location = Location("DeviceGPS").apply {
            latitude = lat
            longitude = lon
        }
        _userLocation.value = location
        viewModelScope.launch {
            _mapEvents.emit(MapUiEvent.FlyTo(lat, lon, 14))
        }
    }

    // Try fetching authentic device coordinates
    fun requestDeviceLocation() {
        try {
            val fusedLocationClient = LocationServices.getFusedLocationProviderClient(getApplication<Application>())
            fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                null
            ).addOnSuccessListener { loc: Location? ->
                if (loc != null) {
                    _userLocation.value = loc
                    viewModelScope.launch {
                        _mapEvents.emit(MapUiEvent.FlyTo(loc.latitude, loc.longitude, 14))
                    }
                }
            }.addOnFailureListener { e ->
                Log.e("HealthViewModel", "Failed to retrieve location: ", e)
            }
        } catch (unsecured: SecurityException) {
            Log.e("HealthViewModel", "Location permission lacking: ", unsecured)
        }
    }

    // DB Operations
    fun savePatient(patient: PatientEntity) {
        viewModelScope.launch {
            val id = repository.insertPatient(patient)
            // auto-select patient on creation
            selectPatient(id)
        }
    }

    fun updatePatientVitals(
        id: Long,
        systolic: Int,
        diastolic: Int,
        hr: Int,
        glucose: Int,
        spo2: Int,
        temp: Float
    ) {
        viewModelScope.launch {
            repository.updateVitals(id, systolic, diastolic, hr, glucose, spo2, temp)
        }
    }

    fun deletePatient(id: Long) {
        viewModelScope.launch {
            if (_selectedPatientId.value == id) {
                _selectedPatientId.value = null
            }
            repository.deletePatient(id)
        }
    }

    fun saveCenter(center: HealthCenterEntity) {
        viewModelScope.launch {
            val id = repository.insertCenter(center)
            selectCenter(id)
        }
    }

    fun deleteCenter(id: Long) {
        viewModelScope.launch {
            if (_selectedCenterId.value == id) {
                _selectedCenterId.value = null
            }
            repository.deleteCenter(id)
        }
    }
}
