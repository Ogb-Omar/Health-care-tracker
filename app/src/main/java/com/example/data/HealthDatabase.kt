package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Dao
interface PatientDao {
    @Query("SELECT * FROM patients ORDER BY name ASC")
    fun getAllPatients(): Flow<List<PatientEntity>>

    @Query("SELECT * FROM patients WHERE id = :id LIMIT 1")
    suspend fun getPatientById(id: Long): PatientEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPatient(patient: PatientEntity): Long

    @Query("UPDATE patients SET systolicBp = :systolic, diastolicBp = :diastolic, heartRate = :hr, bloodSugar = :glucose, oxygenSaturation = :spo2, temperatureC = :temp, updatedAt = :timestamp WHERE id = :id")
    suspend fun updateVitals(id: Long, systolic: Int, diastolic: Int, hr: Int, glucose: Int, spo2: Int, temp: Float, timestamp: Long)

    @Query("DELETE FROM patients WHERE id = :id")
    suspend fun deletePatient(id: Long)
}

@Dao
interface HealthCenterDao {
    @Query("SELECT * FROM health_centers ORDER BY name ASC")
    fun getAllCenters(): Flow<List<HealthCenterEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCenter(center: HealthCenterEntity): Long

    @Query("DELETE FROM health_centers WHERE id = :id")
    suspend fun deleteCenter(id: Long)
}

@Database(entities = [PatientEntity::class, HealthCenterEntity::class], version = 1, exportSchema = false)
abstract class HealthDatabase : RoomDatabase() {
    abstract val patientDao: PatientDao
    abstract val healthCenterDao: HealthCenterDao

    companion object {
        @Volatile
        private var INSTANCE: HealthDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): HealthDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    HealthDatabase::class.java,
                    "health_care_db"
                )
                .addCallback(HealthDatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class HealthDatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateDb(database.patientDao, database.healthCenterDao)
                }
            }
        }

        suspend fun populateDb(patientDao: PatientDao, centerDao: HealthCenterDao) {
            // Seed Patients around San Francisco (Downtown / Mission / Nob Hill area)
            // Center is at 37.7749, -122.4194 (San Francisco City Hall)
            val patients = listOf(
                PatientEntity(
                    identifier = "FHIR-PAT-001",
                    name = "Evelyn Sterling",
                    gender = "Female",
                    birthDate = "1963-04-12",
                    bloodType = "A+",
                    conditions = "Hypertension, Type 2 Diabetes, Mild Osteoarthritis",
                    medications = "Lisinopril 10mg QD, Metformin 500mg BID, Glipizide 5mg",
                    allergies = "Sulfa drugs, Penicillin",
                    systolicBp = 132,
                    diastolicBp = 82,
                    heartRate = 74,
                    bloodSugar = 142,
                    oxygenSaturation = 97,
                    temperatureC = 36.6f,
                    latitude = 37.7793,
                    longitude = -122.4184,
                    address = "250 McAllister St, San Francisco, CA 94102",
                    phone = "(415) 555-0143"
                ),
                PatientEntity(
                    identifier = "FHIR-PAT-002",
                    name = "Marcus Vance",
                    gender = "Male",
                    birthDate = "1948-11-28",
                    bloodType = "O-",
                    conditions = "Chronic Kidney Disease Stage 3, Gout",
                    medications = "Allopurinol 100mg, Losartan 50mg, Sodium Bicarbonate",
                    allergies = "Aspirin",
                    systolicBp = 124,
                    diastolicBp = 78,
                    heartRate = 68,
                    bloodSugar = 105,
                    oxygenSaturation = 96,
                    temperatureC = 36.8f,
                    latitude = 37.7833,
                    longitude = -122.4082,
                    address = "831 Market St, San Francisco, CA 94103",
                    phone = "(415) 555-0199"
                ),
                PatientEntity(
                    identifier = "FHIR-PAT-003",
                    name = "Sophia Chen",
                    gender = "Female",
                    birthDate = "1989-08-15",
                    bloodType = "B+",
                    conditions = "Persistent Asthma, Seasonal Allergies",
                    medications = "Albuterol HFA Inhaler, Fluticasone Propionate nasal spray",
                    allergies = "Pollen, Dust Mites, Shellfish",
                    systolicBp = 114,
                    diastolicBp = 70,
                    heartRate = 82,
                    bloodSugar = 92,
                    oxygenSaturation = 99,
                    temperatureC = 37.0f,
                    latitude = 37.7944,
                    longitude = -122.4078,
                    address = "750 Kearny St, San Francisco, CA 94108",
                    phone = "(415) 555-0121"
                ),
                PatientEntity(
                    identifier = "FHIR-PAT-004",
                    name = "Amir Al-Otaibi",
                    gender = "Male",
                    birthDate = "1975-02-03",
                    bloodType = "AB+",
                    conditions = "Hypercholesterolemia, Gastroesophageal Reflux Disease (GERD)",
                    medications = "Atorvastatin 20mg, Omeprazole 20mg Daily",
                    allergies = "None reported",
                    systolicBp = 120,
                    diastolicBp = 80,
                    heartRate = 70,
                    bloodSugar = 110,
                    oxygenSaturation = 98,
                    temperatureC = 36.5f,
                    latitude = 37.7651,
                    longitude = -122.4201,
                    address = "198 Guerrero St, San Francisco, CA 94103",
                    phone = "(415) 555-0177"
                ),
                PatientEntity(
                    identifier = "FHIR-PAT-005",
                    name = "Elena Rostova",
                    gender = "Female",
                    birthDate = "1954-07-22",
                    bloodType = "O+",
                    conditions = "Chronic Obstructive Pulmonary Disease (COPD), Osteoporosis",
                    medications = "Tiotropium Bromide (Spiriva), Alendronate Sodium 70mg weekly",
                    allergies = "Amoxicillin, Latex",
                    systolicBp = 138,
                    diastolicBp = 85,
                    heartRate = 88,
                    bloodSugar = 118,
                    oxygenSaturation = 93,
                    temperatureC = 36.9f,
                    latitude = 37.7599,
                    longitude = -122.4347,
                    address = "420 Castro St, San Francisco, CA 94114",
                    phone = "(415) 555-0155"
                )
            )

            patients.forEach { patientDao.insertPatient(it) }

            // Seed Community Pharmacies and Health Centers Centered in San Francisco
            val centers = listOf(
                HealthCenterEntity(
                    name = "Walgreens Community Pharmacy",
                    type = "Pharmacy",
                    latitude = 37.7797,
                    longitude = -122.4181,
                    address = "1301 Market St, San Francisco, CA 94103",
                    phone = "(415) 861-4010",
                    operatingHours = "08:00 AM - 10:00 PM Daily",
                    servicesOffered = "Prescriptions, Flu Shots, Med Consultation, COVID-19 Boosters",
                    isEmergencyOpen24_7 = false
                ),
                HealthCenterEntity(
                    name = "CVS Specialty Pharmacy & Clinic",
                    type = "Pharmacy",
                    latitude = 37.7845,
                    longitude = -122.4085,
                    address = "789 Market St, San Francisco, CA 94103",
                    phone = "(415) 543-1250",
                    operatingHours = "07:00 AM - Midnight Daily",
                    servicesOffered = "Prescriptions, Vaccinations, Blood Pressure Checks, Diabetes Counseling",
                    isEmergencyOpen24_7 = false
                ),
                HealthCenterEntity(
                    name = "Mission Neighborhood Health Center",
                    type = "Health Center",
                    latitude = 37.7610,
                    longitude = -122.4190,
                    address = "240 Shotwell St, San Francisco, CA 94110",
                    phone = "(415) 552-3870",
                    operatingHours = "08:30 AM - 05:30 PM (Mon-Fri)",
                    servicesOffered = "Primary Care, Dental Care, Prenatal Care, Specialized Chronic Disease Support",
                    isEmergencyOpen24_7 = false
                ),
                HealthCenterEntity(
                    name = "Saint Francis Memorial Hospital",
                    type = "Hospital",
                    latitude = 37.7892,
                    longitude = -122.4137,
                    address = "900 Hyde St, San Francisco, CA 94109",
                    phone = "(415) 353-6000",
                    operatingHours = "Open 24 Hours",
                    servicesOffered = "Emergency Department, Intensive Critical Care, General Practice, Inpatient Diagnostics",
                    isEmergencyOpen24_7 = true
                ),
                HealthCenterEntity(
                    name = "UCSF Health Urgent Care - Divisadero",
                    type = "Clinic",
                    latitude = 37.7836,
                    longitude = -122.4382,
                    address = "1701 Divisadero St, San Francisco, CA 94115",
                    phone = "(415) 353-7999",
                    operatingHours = "08:00 AM - 08:00 PM Daily",
                    servicesOffered = "Urgent Injury & Illness, X-Rays, Rapid Lb Tests, Stitches & Caste",
                    isEmergencyOpen24_7 = false
                ),
                HealthCenterEntity(
                    name = "SF City Clinic & Public Health Center",
                    type = "Health Center",
                    latitude = 37.7719,
                    longitude = -122.4121,
                    address = "356 7th St, San Francisco, CA 94103",
                    phone = "(415) 487-5500",
                    operatingHours = "08:00 AM - 05:00 PM (Mon-Fri)",
                    servicesOffered = "Immunizations, Wellness Screening, Infectious disease therapy",
                    isEmergencyOpen24_7 = false
                ),
                HealthCenterEntity(
                    name = "Sutter Urgent Care - Mission",
                    type = "Clinic",
                    latitude = 37.7516,
                    longitude = -122.4206,
                    address = "3700 24th St, San Francisco, CA 94114",
                    phone = "(415) 600-6000",
                    operatingHours = "08:00 AM - 06:00 PM Weekend, 09:00 AM - 08:00 PM Weekday",
                    servicesOffered = "Walk-in Urgent Care, Lab services, Pediatric support",
                    isEmergencyOpen24_7 = false
                )
            )

            centers.forEach { centerDao.insertCenter(it) }
        }
    }
}
