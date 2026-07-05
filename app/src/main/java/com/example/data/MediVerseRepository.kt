package com.example.data

import kotlinx.coroutines.flow.Flow

class MediVerseRepository(private val db: AppDatabase) {

    // --- User DAO operations ---
    val allUsers: Flow<List<User>> = db.userDao().getAllUsers()
    val doctors: Flow<List<User>> = db.userDao().getDoctors()

    suspend fun getUserById(id: String): User? = db.userDao().getUserById(id)
    suspend fun insertUser(user: User) = db.userDao().insertUser(user)
    suspend fun updateUser(user: User) = db.userDao().updateUser(user)
    suspend fun verifyDoctor(id: String, isVerified: Boolean) = db.userDao().verifyDoctor(id, isVerified)
    suspend fun deleteUser(id: String) = db.userDao().deleteUser(id)

    // --- Appointment DAO operations ---
    val allAppointments: Flow<List<Appointment>> = db.appointmentDao().getAllAppointments()

    fun getAppointmentsForPatient(patientId: String): Flow<List<Appointment>> =
        db.appointmentDao().getAppointmentsForPatient(patientId)

    fun getAppointmentsForDoctor(doctorId: String): Flow<List<Appointment>> =
        db.appointmentDao().getAppointmentsForDoctor(doctorId)

    suspend fun insertAppointment(appointment: Appointment) =
        db.appointmentDao().insertAppointment(appointment)

    suspend fun updateAppointmentStatus(id: Int, status: String) =
        db.appointmentDao().updateAppointmentStatus(id, status)

    suspend fun getAppointmentById(id: Int): Appointment? =
        db.appointmentDao().getAppointmentById(id)

    // --- Chat Message DAO operations ---
    fun getMessagesForAppointment(appointmentId: Int): Flow<List<ChatMessage>> =
        db.chatMessageDao().getMessagesForAppointment(appointmentId)

    suspend fun insertMessage(message: ChatMessage) =
        db.chatMessageDao().insertMessage(message)

    // --- Prescription DAO operations ---
    val allPrescriptions: Flow<List<Prescription>> = db.prescriptionDao().getAllPrescriptions()

    fun getPrescriptionsForPatient(patientId: String): Flow<List<Prescription>> =
        db.prescriptionDao().getPrescriptionsForPatient(patientId)

    fun getPrescriptionsForDoctor(doctorId: String): Flow<List<Prescription>> =
        db.prescriptionDao().getPrescriptionsForDoctor(doctorId)

    suspend fun insertPrescription(prescription: Prescription) =
        db.prescriptionDao().insertPrescription(prescription)

    // --- Medicine DAO operations ---
    val allMedicines: Flow<List<Medicine>> = db.medicineDao().getAllMedicines()

    fun searchMedicines(query: String): Flow<List<Medicine>> =
        db.medicineDao().searchMedicines(query)

    suspend fun insertMedicine(medicine: Medicine) =
        db.medicineDao().insertMedicine(medicine)

    suspend fun updateMedicine(medicine: Medicine) =
        db.medicineDao().updateMedicine(medicine)

    suspend fun deleteMedicine(id: Int) =
        db.medicineDao().deleteMedicine(id)

    // --- Fake News DAO operations ---
    val allFakeNews: Flow<List<FakeNewsItem>> = db.fakeNewsDao().getAllFakeNews()

    fun searchFakeNews(query: String): Flow<List<FakeNewsItem>> =
        db.fakeNewsDao().searchFakeNews(query)

    suspend fun insertFakeNews(item: FakeNewsItem) =
        db.fakeNewsDao().insertFakeNews(item)

    suspend fun deleteFakeNews(id: Int) =
        db.fakeNewsDao().deleteFakeNews(id)
}
