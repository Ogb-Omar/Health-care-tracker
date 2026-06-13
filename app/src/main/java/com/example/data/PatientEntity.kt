package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "patients")
data class PatientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val identifier: String, // e.g. "44921-FHIR"
    val name: String,
    val gender: String,
    val birthDate: String,
    val bloodType: String,
    val conditions: String, // Comma-separated or JSON string, e.g. "High Blood Pressure, Type 2 Diabetes"
    val medications: String, // Comma-separated or JSON string, e.g. "Lisinopril 10mg, Metformin 500mg"
    val allergies: String, // e.g. "Penicillin, Peanuts"
    
    // Vitals
    val systolicBp: Int,
    val diastolicBp: Int,
    val heartRate: Int,
    val bloodSugar: Int, // mg/dL
    val oxygenSaturation: Int, // %
    val temperatureC: Float,
    
    // GPS Location
    val latitude: Double,
    val longitude: Double,
    val address: String,
    val phone: String,
    
    val updatedAt: Long = System.currentTimeMillis()
)
