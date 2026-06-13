package com.example.data

import kotlinx.coroutines.flow.Flow

class HealthRepository(
    private val patientDao: PatientDao,
    private val healthCenterDao: HealthCenterDao
) {
    val allPatients: Flow<List<PatientEntity>> = patientDao.getAllPatients()
    val allCenters: Flow<List<HealthCenterEntity>> = healthCenterDao.getAllCenters()

    suspend fun getPatientById(id: Long): PatientEntity? {
        return patientDao.getPatientById(id)
    }

    suspend fun insertPatient(patient: PatientEntity): Long {
        return patientDao.insertPatient(patient)
    }

    suspend fun updateVitals(
        id: Long,
        systolic: Int,
        diastolic: Int,
        hr: Int,
        glucose: Int,
        spo2: Int,
        temp: Float
    ) {
        patientDao.updateVitals(
            id = id,
            systolic = systolic,
            diastolic = diastolic,
            hr = hr,
            glucose = glucose,
            spo2 = spo2,
            temp = temp,
            timestamp = System.currentTimeMillis()
        )
    }

    suspend fun deletePatient(id: Long) {
        patientDao.deletePatient(id)
    }

    suspend fun insertCenter(center: HealthCenterEntity): Long {
        return healthCenterDao.insertCenter(center)
    }

    suspend fun deleteCenter(id: Long) {
        healthCenterDao.deleteCenter(id)
    }
}
