package com.example.data

import android.content.Context
import androidx.room.*
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

// ==========================================
// 1. ROOM ENTITIES
// ==========================================

@Entity(tableName = "users")
data class User(
    @PrimaryKey val id: String, // e.g. "patient_1", "doctor_1", "admin_1"
    val name: String,
    val email: String,
    val role: String, // "PATIENT", "DOCTOR", "ADMIN"
    val specialty: String? = null, // only for DOCTOR
    val avatarUrl: String? = null,
    val isVerified: Boolean = false // only for DOCTOR
)

@Entity(tableName = "appointments")
data class Appointment(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val patientId: String,
    val patientName: String,
    val doctorId: String,
    val doctorName: String,
    val date: String,
    val time: String,
    val status: String, // "PENDING", "ACCEPTED", "REJECTED", "COMPLETED"
    val symptoms: String,
    val type: String // "CHAT", "VOICE", "VIDEO"
)

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val appointmentId: Int,
    val senderId: String,
    val receiverId: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis(),
    val callType: String? = null, // "VOICE", "VIDEO" if it is a call notice
    val callDuration: String? = null // e.g. "05:23"
)

@Entity(tableName = "prescriptions")
data class Prescription(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val appointmentId: Int,
    val patientId: String,
    val patientName: String,
    val doctorId: String,
    val doctorName: String,
    val symptoms: String,
    val diagnosis: String,
    val medicines: String, // List of medicines as string, e.g. "Aspirin 100mg - Once daily"
    val instructions: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "medicines")
data class Medicine(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String,
    val dosage: String,
    val sideEffects: String,
    val verified: Boolean = false,
    val category: String
)

@Entity(tableName = "fake_news")
data class FakeNewsItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val myth: String,
    val fact: String,
    val explanation: String,
    val category: String,
    val addedBy: String = "Admin"
)

// ==========================================
// 2. ROOM DAOS
// ==========================================

@Dao
interface UserDao {
    @Query("SELECT * FROM users")
    fun getAllUsers(): Flow<List<User>>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: String): User?

    @Query("SELECT * FROM users WHERE role = 'DOCTOR'")
    fun getDoctors(): Flow<List<User>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: User)

    @Update
    suspend fun updateUser(user: User)

    @Query("UPDATE users SET isVerified = :isVerified WHERE id = :id")
    suspend fun verifyDoctor(id: String, isVerified: Boolean)

    @Query("DELETE FROM users WHERE id = :id")
    suspend fun deleteUser(id: String)
}

@Dao
interface AppointmentDao {
    @Query("SELECT * FROM appointments ORDER BY id DESC")
    fun getAllAppointments(): Flow<List<Appointment>>

    @Query("SELECT * FROM appointments WHERE patientId = :patientId ORDER BY id DESC")
    fun getAppointmentsForPatient(patientId: String): Flow<List<Appointment>>

    @Query("SELECT * FROM appointments WHERE doctorId = :doctorId ORDER BY id DESC")
    fun getAppointmentsForDoctor(doctorId: String): Flow<List<Appointment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppointment(appointment: Appointment)

    @Query("UPDATE appointments SET status = :status WHERE id = :id")
    suspend fun updateAppointmentStatus(id: Int, status: String)

    @Query("SELECT * FROM appointments WHERE id = :id LIMIT 1")
    suspend fun getAppointmentById(id: Int): Appointment?
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages WHERE appointmentId = :appointmentId ORDER BY timestamp ASC")
    fun getMessagesForAppointment(appointmentId: Int): Flow<List<ChatMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessage)
}

@Dao
interface PrescriptionDao {
    @Query("SELECT * FROM prescriptions ORDER BY timestamp DESC")
    fun getAllPrescriptions(): Flow<List<Prescription>>

    @Query("SELECT * FROM prescriptions WHERE patientId = :patientId ORDER BY timestamp DESC")
    fun getPrescriptionsForPatient(patientId: String): Flow<List<Prescription>>

    @Query("SELECT * FROM prescriptions WHERE doctorId = :doctorId ORDER BY timestamp DESC")
    fun getPrescriptionsForDoctor(doctorId: String): Flow<List<Prescription>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrescription(prescription: Prescription)
}

@Dao
interface MedicineDao {
    @Query("SELECT * FROM medicines ORDER BY name ASC")
    fun getAllMedicines(): Flow<List<Medicine>>

    @Query("SELECT * FROM medicines WHERE name LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' ORDER BY name ASC")
    fun searchMedicines(query: String): Flow<List<Medicine>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedicine(medicine: Medicine)

    @Update
    suspend fun updateMedicine(medicine: Medicine)

    @Query("DELETE FROM medicines WHERE id = :id")
    suspend fun deleteMedicine(id: Int)
}

@Dao
interface FakeNewsDao {
    @Query("SELECT * FROM fake_news ORDER BY id DESC")
    fun getAllFakeNews(): Flow<List<FakeNewsItem>>

    @Query("SELECT * FROM fake_news WHERE myth LIKE '%' || :query || '%' OR fact LIKE '%' || :query || '%' ORDER BY id DESC")
    fun searchFakeNews(query: String): Flow<List<FakeNewsItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFakeNews(item: FakeNewsItem)

    @Query("DELETE FROM fake_news WHERE id = :id")
    suspend fun deleteFakeNews(id: Int)
}

// ==========================================
// 3. ROOM DATABASE WITH SEED DATA
// ==========================================

@Database(
    entities = [
        User::class,
        Appointment::class,
        ChatMessage::class,
        Prescription::class,
        Medicine::class,
        FakeNewsItem::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun appointmentDao(): AppointmentDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun prescriptionDao(): PrescriptionDao
    abstract fun medicineDao(): MedicineDao
    abstract fun fakeNewsDao(): FakeNewsDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mediverse_database"
                )
                    .addCallback(DatabaseCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        seedDatabase(database)
                    }
                }
            }

            private suspend fun seedDatabase(db: AppDatabase) {
                // Seed Users
                val admin = User("admin_1", "System Admin", "admin@mediverse.ai", "ADMIN", isVerified = true)
                val doctor1 = User("doctor_1", "Dr. Sarah Johnson", "sarah.j@mediverse.ai", "DOCTOR", "Cardiologist", isVerified = true)
                val doctor2 = User("doctor_2", "Dr. Alex Patel", "alex.p@mediverse.ai", "DOCTOR", "Pediatrician", isVerified = false)
                val doctor3 = User("doctor_3", "Dr. Elena Rostova", "elena.r@mediverse.ai", "DOCTOR", "General Physician", isVerified = true)
                val patient = User("patient_1", "John Doe", "john.doe@gmail.com", "PATIENT")

                db.userDao().insertUser(admin)
                db.userDao().insertUser(doctor1)
                db.userDao().insertUser(doctor2)
                db.userDao().insertUser(doctor3)
                db.userDao().insertUser(patient)

                // Seed Medicines
                db.medicineDao().insertMedicine(Medicine(
                    name = "Paracetamol",
                    description = "Analgesic and antipyretic medicine used to treat pain and fever.",
                    dosage = "500mg - 1000mg every 4 to 6 hours as needed. Maximum 4g daily.",
                    sideEffects = "Rare, but can cause liver damage if overdosed or combined with alcohol.",
                    verified = true,
                    category = "Analgesic"
                ))
                db.medicineDao().insertMedicine(Medicine(
                    name = "Amoxicillin",
                    description = "Penicillin antibiotic used to treat bacterial infections like pneumonia and bronchitis.",
                    dosage = "250mg - 500mg three times a day, or 500mg - 875mg twice a day.",
                    sideEffects = "Diarrhea, nausea, skin rash, or allergic reactions.",
                    verified = true,
                    category = "Antibiotic"
                ))
                db.medicineDao().insertMedicine(Medicine(
                    name = "Atorvastatin",
                    description = "Statin medication used to prevent cardiovascular disease and lower lipids.",
                    dosage = "10mg - 80mg once daily.",
                    sideEffects = "Muscle pain, headache, joint pain, increased risk of diabetes.",
                    verified = true,
                    category = "Cardiovascular"
                ))
                db.medicineDao().insertMedicine(Medicine(
                    name = "Glycerol Cough Syrup",
                    description = "Demulcent syrup used to soothe tickly dry coughs.",
                    dosage = "10ml three to four times a day.",
                    sideEffects = "None known under normal use.",
                    verified = false,
                    category = "Cough/Cold"
                ))

                // Seed Fake News (Myths & Facts)
                db.fakeNewsDao().insertFakeNews(FakeNewsItem(
                    myth = "Drinking hot water kills the coronavirus or other respiratory viruses.",
                    fact = "Drinking hot water does not kill respiratory viruses and won't cure infections.",
                    explanation = "Viruses multiply inside the host cells, where the temperature is tightly regulated. Drinking hot water can only soothe a sore throat but has no antiviral effect and can cause burns if too hot.",
                    category = "COVID-19 / Viruses"
                ))
                db.fakeNewsDao().insertFakeNews(FakeNewsItem(
                    myth = "Vaccines contain tracking microchips.",
                    fact = "Vaccines contain standard medical ingredients and do not contain any electronic devices.",
                    explanation = "This is a widespread conspiracy theory with absolutely no scientific basis. Vaccine ingredients are publicly listed and audited globally; fluid injection syringes cannot transmit microchips.",
                    category = "Vaccines"
                ))
                db.fakeNewsDao().insertFakeNews(FakeNewsItem(
                    myth = "Antibiotics can cure a common cold or flu.",
                    fact = "Antibiotics only kill bacteria. Colds and flu are caused by viruses.",
                    explanation = "Using antibiotics for viral infections is ineffective and contributes to antibiotic resistance, making bacteria harder to treat in the future.",
                    category = "Pharmacology"
                ))

                // Seed a mock completed appointment with prescription to make history rich
                db.appointmentDao().insertAppointment(Appointment(
                    id = 1,
                    patientId = "patient_1",
                    patientName = "John Doe",
                    doctorId = "doctor_1",
                    doctorName = "Dr. Sarah Johnson",
                    date = "2026-06-15",
                    time = "10:30 AM",
                    status = "COMPLETED",
                    symptoms = "Occasional chest tightness and palpitations.",
                    type = "VIDEO"
                ))

                db.prescriptionDao().insertPrescription(Prescription(
                    appointmentId = 1,
                    patientId = "patient_1",
                    patientName = "John Doe",
                    doctorId = "doctor_1",
                    doctorName = "Dr. Sarah Johnson",
                    symptoms = "Chest tightness & mild palpitations",
                    diagnosis = "Mild anxiety-induced tachycardia",
                    medicines = "Propranolol 10mg (Once daily in the morning) for palpitations\nMagnesium Chelated 250mg (At night) for relaxation",
                    instructions = "Avoid caffeine after 12 PM. Practice deep diaphragmatic breathing daily for 10 minutes. Follow up in 3 weeks.",
                    timestamp = System.currentTimeMillis() - 20 * 24 * 60 * 60 * 1000L // 20 days ago
                ))
            }
        }
    }
}
