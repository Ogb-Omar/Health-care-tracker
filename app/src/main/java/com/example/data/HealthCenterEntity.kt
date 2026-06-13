package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "health_centers")
data class HealthCenterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String, // e.g., "Pharmacy", "Clinic", "Hospital", "Health Center"
    val latitude: Double,
    val longitude: Double,
    val address: String,
    val phone: String,
    val operatingHours: String,
    val servicesOffered: String, // e.g. "Vaccinations, Prescriptions, Primary Care, Emergency"
    val isEmergencyOpen24_7: Boolean = false
)
