package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.PatientEntity
import com.example.ui.HealthViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PatientsScreen(
    viewModel: HealthViewModel,
    onNavigateToMap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val patients by viewModel.patients.collectAsState()
    val selectedPatientId by viewModel.selectedPatientId.collectAsState()
    
    var showAddDialog by remember { mutableStateOf(false) }
    var showEditVitalsDialog by remember { mutableStateOf<PatientEntity?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredPatients = remember(patients, searchQuery) {
        if (searchQuery.isBlank()) patients else {
            patients.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                it.conditions.contains(searchQuery, ignoreCase = true) ||
                it.identifier.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Header Info
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "Patients",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Clinical Patient EHR",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Manage patient information, real-time vitals & geolocations",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search by Patient Name, ID, or Condition") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("patient_search"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (filteredPatients.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Empty",
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (searchQuery.isNotEmpty()) "No matching patients found" else "No patients enrolled in database",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Enroll a new patient profile using the '+' button below",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredPatients) { patient ->
                        val isSelected = patient.id == selectedPatientId
                        
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.selectPatient(patient.id, triggerFlyTo = false) }
                                .testTag("patient_card_${patient.id}"),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            ),
                            shape = RoundedCornerShape(16.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                // Demographical info
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = patient.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "${patient.gender} • DOB: ${patient.birthDate} • Blood: ${patient.bloodType}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        text = patient.identifier,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                // Conditions & Allergies Tags
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    patient.conditions.split(",").forEach { cond ->
                                        if (cond.trim().isNotEmpty()) {
                                            SuggestionChip(
                                                onClick = {},
                                                label = { Text(cond.trim(), style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                    if (patient.allergies.isNotBlank()) {
                                        SuggestionChip(
                                            onClick = {},
                                            label = { Text("Allergies: ${patient.allergies}", style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // Active Vitals Grid Dashboard
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "REGULAR VITALS REPORT",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        VitalItem(
                                            label = "BP (mmHg)",
                                            value = "${patient.systolicBp}/${patient.diastolicBp}",
                                            isWarning = patient.systolicBp >= 130 || patient.diastolicBp >= 85,
                                            modifier = Modifier.weight(1f)
                                        )
                                        VitalItem(
                                            label = "Heart Rate",
                                            value = "${patient.heartRate} bpm",
                                            isWarning = patient.heartRate > 100 || patient.heartRate < 60,
                                            modifier = Modifier.weight(1f)
                                        )
                                        VitalItem(
                                            label = "Blood Sugar",
                                            value = "${patient.bloodSugar} mg/dL",
                                            isWarning = patient.bloodSugar > 140 || patient.bloodSugar < 70,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        VitalItem(
                                            label = "SpO2 Oxygen",
                                            value = "${patient.oxygenSaturation}%",
                                            isWarning = patient.oxygenSaturation < 95,
                                            modifier = Modifier.weight(1f)
                                        )
                                        VitalItem(
                                            label = "Temp (°C)",
                                            value = "${patient.temperatureC}°C",
                                            isWarning = patient.temperatureC > 37.5f || patient.temperatureC < 36.0f,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // Contact & Location details
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Home,
                                        contentDescription = "Address",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = patient.address,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // Primary Actions inside Card
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { showEditVitalsDialog = patient },
                                        modifier = Modifier.testTag("edit_vitals_btn_${patient.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Update Vitals",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    
                                    IconButton(
                                        onClick = { viewModel.deletePatient(patient.id) },
                                        modifier = Modifier.testTag("delete_patient_btn_${patient.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete Patient",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Button(
                                        onClick = {
                                            viewModel.selectPatient(patient.id)
                                            onNavigateToMap()
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.testTag("locate_patient_btn_${patient.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Locate EHR", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating button to add patient
        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
                .testTag("add_patient_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Enroll Patient")
        }
    }

    // Dialogue to Enroll a healthcare Patient
    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var idNum by remember { mutableStateOf("") }
        var gender by remember { mutableStateOf("Female") }
        var bpSystolic by remember { mutableStateOf("120") }
        var bpDiastolic by remember { mutableStateOf("80") }
        var hr by remember { mutableStateOf("72") }
        var bSugar by remember { mutableStateOf("100") }
        var spo2 by remember { mutableStateOf("98") }
        var tempC by remember { mutableStateOf("36.7") }
        var conditions by remember { mutableStateOf("Asthma") }
        var medications by remember { mutableStateOf("Albuterol") }
        var allergies by remember { mutableStateOf("None") }
        var phone by remember { mutableStateOf("(415) 555-2233") }
        var address by remember { mutableStateOf("101 Van Ness Ave, San Francisco, CA") }
        var latStr by remember { mutableStateOf("37.7760") }
        var lonStr by remember { mutableStateOf("-122.4180") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Enroll Patient Profile (FHIR EHR)") },
            confirmButton = {
                Button(
                    onClick = {
                        val sys = bpSystolic.toIntOrNull() ?: 120
                        val dia = bpDiastolic.toIntOrNull() ?: 80
                        val hrInt = hr.toIntOrNull() ?: 72
                        val sugar = bSugar.toIntOrNull() ?: 100
                        val o2 = spo2.toIntOrNull() ?: 98
                        val temp = tempC.toFloatOrNull() ?: 36.7f
                        val lat = latStr.toDoubleOrNull() ?: 37.7749
                        val lon = lonStr.toDoubleOrNull() ?: -122.4194

                        viewModel.savePatient(
                            PatientEntity(
                                identifier = if (idNum.isBlank()) "FHIR-${(10000..99999).random()}" else idNum,
                                name = name,
                                gender = gender,
                                birthDate = "1985-10-12",
                                bloodType = "O+",
                                conditions = conditions,
                                medications = medications,
                                allergies = allergies,
                                systolicBp = sys,
                                diastolicBp = dia,
                                heartRate = hrInt,
                                bloodSugar = sugar,
                                oxygenSaturation = o2,
                                temperatureC = temp,
                                latitude = lat,
                                longitude = lon,
                                address = address,
                                phone = phone
                            )
                        )
                        showAddDialog = false
                    },
                    modifier = Modifier.testTag("confirm_add_patient")
                ) {
                    Text("Develope Record")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel")
                }
            },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Patient Full Name") },
                            modifier = Modifier.fillMaxWidth().testTag("add_patient_name")
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = idNum,
                            onValueChange = { idNum = it },
                            label = { Text("FHIR ID Identifier (e.g. FHIR-PAT-009)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = { gender = "Female" },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (gender == "Female") MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                                )
                            ) {
                                Text("Female")
                            }
                            OutlinedButton(
                                onClick = { gender = "Male" },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (gender == "Male") MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                                )
                            ) {
                                Text("Male")
                            }
                        }
                    }
                    item {
                        Text("Vitals Pre-assessment", style = MaterialTheme.typography.titleSmall)
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = bpSystolic,
                                onValueChange = { bpSystolic = it },
                                label = { Text("SYS BP") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = bpDiastolic,
                                onValueChange = { bpDiastolic = it },
                                label = { Text("DIA BP") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = hr,
                                onValueChange = { hr = it },
                                label = { Text("HR (BPM)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = bSugar,
                                onValueChange = { bSugar = it },
                                label = { Text("Glucose (mg/dL)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = spo2,
                                onValueChange = { spo2 = it },
                                label = { Text("SpO2 %") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = tempC,
                                onValueChange = { tempC = it },
                                label = { Text("Temp (°C)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = conditions,
                            onValueChange = { conditions = it },
                            label = { Text("Chronic Conditions (Separated by commas)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = medications,
                            onValueChange = { medications = it },
                            label = { Text("Active Prescriptions (Separated by commas)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = allergies,
                            onValueChange = { allergies = it },
                            label = { Text("Known Allergies") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text("Home Residential Address") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = latStr,
                                onValueChange = { latStr = it },
                                label = { Text("Latitude") },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = lonStr,
                                onValueChange = { lonStr = it },
                                label = { Text("Longitude") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        )
    }

    // Dialogue to Record / Update Patient Vitals
    showEditVitalsDialog?.let { patient ->
        var sys by remember { mutableStateOf(patient.systolicBp.toString()) }
        var dia by remember { mutableStateOf(patient.diastolicBp.toString()) }
        var hr by remember { mutableStateOf(patient.heartRate.toString()) }
        var glucose by remember { mutableStateOf(patient.bloodSugar.toString()) }
        var spo2 by remember { mutableStateOf(patient.oxygenSaturation.toString()) }
        var temp by remember { mutableStateOf(patient.temperatureC.toString()) }

        AlertDialog(
            onDismissRequest = { showEditVitalsDialog = null },
            title = { Text("Record Live Vitals: ${patient.name}") },
            confirmButton = {
                Button(
                    onClick = {
                        val sBp = sys.toIntOrNull() ?: patient.systolicBp
                        val dBp = dia.toIntOrNull() ?: patient.diastolicBp
                        val hrInt = hr.toIntOrNull() ?: patient.heartRate
                        val gluc = glucose.toIntOrNull() ?: patient.bloodSugar
                        val ox = spo2.toIntOrNull() ?: patient.oxygenSaturation
                        val tmp = temp.toFloatOrNull() ?: patient.temperatureC

                        viewModel.updatePatientVitals(patient.id, sBp, dBp, hrInt, gluc, ox, tmp)
                        showEditVitalsDialog = null
                    },
                    modifier = Modifier.testTag("save_vitals_confirm")
                ) {
                    Text("Save Vitals")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditVitalsDialog = null }) {
                    Text("Cancel")
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Input freshly calculated bedside vitals below to dynamically synchronize and trigger health risk warnings.", style = MaterialTheme.typography.bodySmall)
                    
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = sys,
                            onValueChange = { sys = it },
                            label = { Text("SYS BP") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f).testTag("vitals_sys")
                        )
                        OutlinedTextField(
                            value = dia,
                            onValueChange = { dia = it },
                            label = { Text("DIA BP") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = hr,
                            onValueChange = { hr = it },
                            label = { Text("HR (BPM)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = glucose,
                            onValueChange = { glucose = it },
                            label = { Text("Sugar (mg/dL)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = spo2,
                            onValueChange = { spo2 = it },
                            label = { Text("SpO2 %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = temp,
                            onValueChange = { temp = it },
                            label = { Text("Temp (°C)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        )
    }
}

@Composable
fun VitalItem(
    label: String,
    value: String,
    isWarning: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = if (isWarning) Color(0xFFFFF5F5) else Color(0xFFF7FAFC)
        ),
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isWarning) Color(0xFFC53030) else Color(0xFF718096),
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = if (isWarning) Color(0xFF9B2C2C) else Color(0xFF2D3748)
            )
        }
    }
}
