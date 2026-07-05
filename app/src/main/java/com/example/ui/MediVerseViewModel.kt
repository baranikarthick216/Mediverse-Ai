package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.network.GeminiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CallState(
    val id: Int,
    val appointment: Appointment,
    val isVideo: Boolean,
    val status: String, // "RINGING", "CONNECTED", "DISCONNECTED"
    val durationSeconds: Int = 0
)

data class ChatBotMessage(
    val sender: String, // "USER" or "AI"
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

class MediVerseViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val repository = MediVerseRepository(database)

    // ==========================================
    // 1. ACTIVE USER STATE & AUTH
// ==========================================
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    val allUsers: StateFlow<List<User>> = repository.allUsers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val doctors: StateFlow<List<User>> = repository.doctors
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // Auto-login to patient_1 by default on startup for ease of testing!
        viewModelScope.launch {
            // Wait briefly for seed database to write
            delay(500)
            val defaultUser = repository.getUserById("patient_1")
            _currentUser.value = defaultUser
        }
    }

    fun loginAs(userId: String) {
        viewModelScope.launch {
            val user = repository.getUserById(userId)
            if (user != null) {
                _currentUser.value = user
            }
        }
    }

    fun registerUser(id: String, name: String, email: String, role: String, specialty: String? = null) {
        viewModelScope.launch {
            val newUser = User(
                id = id,
                name = name,
                email = email,
                role = role,
                specialty = specialty,
                isVerified = role == "PATIENT" || id == "admin_1" // Patients/Admin auto verified; Doctors require Admin click
            )
            repository.insertUser(newUser)
            _currentUser.value = newUser
        }
    }

    fun logout() {
        _currentUser.value = null
    }

    // ==========================================
    // 2. APPOINTMENTS
    // ==========================================
    val allAppointments: StateFlow<List<Appointment>> = repository.allAppointments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val patientAppointments: StateFlow<List<Appointment>> = currentUser
        .flatMapLatest { user ->
            if (user?.role == "PATIENT") {
                repository.getAppointmentsForPatient(user.id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val doctorAppointments: StateFlow<List<Appointment>> = currentUser
        .flatMapLatest { user ->
            if (user?.role == "DOCTOR") {
                repository.getAppointmentsForDoctor(user.id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun bookAppointment(doctorId: String, doctorName: String, date: String, time: String, symptoms: String, type: String) {
        val patient = currentUser.value ?: return
        viewModelScope.launch {
            val newAppointment = Appointment(
                patientId = patient.id,
                patientName = patient.name,
                doctorId = doctorId,
                doctorName = doctorName,
                date = date,
                time = time,
                status = "PENDING",
                symptoms = symptoms,
                type = type
            )
            repository.insertAppointment(newAppointment)
        }
    }

    fun updateAppointmentStatus(appointmentId: Int, status: String) {
        viewModelScope.launch {
            repository.updateAppointmentStatus(appointmentId, status)
        }
    }

    // ==========================================
    // 3. SECURE TELEMEDICINE CHAT & CALL SIMULATION
    // ==========================================
    private val _activeAppointmentId = MutableStateFlow<Int?>(null)
    val activeAppointmentId: StateFlow<Int?> = _activeAppointmentId.asStateFlow()

    val chatMessages: StateFlow<List<ChatMessage>> = _activeAppointmentId
        .flatMapLatest { appointmentId ->
            if (appointmentId != null) {
                repository.getMessagesForAppointment(appointmentId)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectAppointmentChat(appointmentId: Int?) {
        _activeAppointmentId.value = appointmentId
    }

    fun sendChatMessage(appointmentId: Int, message: String, senderId: String, receiverId: String) {
        viewModelScope.launch {
            val chatMsg = ChatMessage(
                appointmentId = appointmentId,
                senderId = senderId,
                receiverId = receiverId,
                message = message
            )
            repository.insertMessage(chatMsg)
        }
    }

    // Call simulation state
    private val _activeCall = MutableStateFlow<CallState?>(null)
    val activeCall: StateFlow<CallState?> = _activeCall.asStateFlow()

    private var callTimerJob: kotlinx.coroutines.Job? = null

    fun initiateCall(appointment: Appointment, isVideo: Boolean) {
        _activeCall.value = CallState(
            id = appointment.id,
            appointment = appointment,
            isVideo = isVideo,
            status = "RINGING"
        )
        // Auto-answer after 3 seconds for simulation flow
        viewModelScope.launch {
            delay(3000)
            if (_activeCall.value?.status == "RINGING") {
                connectCall()
            }
        }
    }

    fun connectCall() {
        val current = _activeCall.value ?: return
        _activeCall.value = current.copy(status = "CONNECTED", durationSeconds = 0)
        startCallTimer()
        // Save Call Notice to Chat
        viewModelScope.launch {
            val systemMsg = ChatMessage(
                appointmentId = current.appointment.id,
                senderId = current.appointment.patientId, // simple reference
                receiverId = current.appointment.doctorId,
                message = "${if (current.isVideo) "Video" else "Voice"} Call Connected",
                callType = if (current.isVideo) "VIDEO" else "VOICE"
            )
            repository.insertMessage(systemMsg)
        }
    }

    private fun startCallTimer() {
        callTimerJob?.cancel()
        callTimerJob = viewModelScope.launch {
            while (_activeCall.value?.status == "CONNECTED") {
                delay(1000)
                val current = _activeCall.value ?: break
                _activeCall.value = current.copy(durationSeconds = current.durationSeconds + 1)
            }
        }
    }

    fun endCall() {
        val current = _activeCall.value
        callTimerJob?.cancel()
        _activeCall.value = null
        if (current != null) {
            val durationStr = String.format("%02d:%02d", current.durationSeconds / 60, current.durationSeconds % 60)
            viewModelScope.launch {
                val endMsg = ChatMessage(
                    appointmentId = current.appointment.id,
                    senderId = current.appointment.patientId,
                    receiverId = current.appointment.doctorId,
                    message = "${if (current.isVideo) "Video" else "Voice"} Call Ended (Duration: $durationStr)",
                    callType = if (current.isVideo) "VIDEO" else "VOICE",
                    callDuration = durationStr
                )
                repository.insertMessage(endMsg)
            }
        }
    }

    // ==========================================
    // 4. PRESCRIPTIONS
    // ==========================================
    val allPrescriptions: StateFlow<List<Prescription>> = repository.allPrescriptions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val patientPrescriptions: StateFlow<List<Prescription>> = currentUser
        .flatMapLatest { user ->
            if (user?.role == "PATIENT") {
                repository.getPrescriptionsForPatient(user.id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val doctorPrescriptions: StateFlow<List<Prescription>> = currentUser
        .flatMapLatest { user ->
            if (user?.role == "DOCTOR") {
                repository.getPrescriptionsForDoctor(user.id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun writePrescription(appointmentId: Int, diagnosis: String, medicines: String, instructions: String) {
        val doctor = currentUser.value ?: return
        viewModelScope.launch {
            val appointment = repository.getAppointmentById(appointmentId) ?: return@launch
            val newPrescription = Prescription(
                appointmentId = appointmentId,
                patientId = appointment.patientId,
                patientName = appointment.patientName,
                doctorId = doctor.id,
                doctorName = doctor.name,
                symptoms = appointment.symptoms,
                diagnosis = diagnosis,
                medicines = medicines,
                instructions = instructions
            )
            repository.insertPrescription(newPrescription)
            // Complete appointment
            repository.updateAppointmentStatus(appointmentId, "COMPLETED")
        }
    }

    // ==========================================
    // 5. MEDICINES & VERIFICATION
    // ==========================================
    val allMedicines: StateFlow<List<Medicine>> = repository.allMedicines
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _medicineQuery = MutableStateFlow("")
    val medicineQuery: StateFlow<String> = _medicineQuery.asStateFlow()

    val searchedMedicines: StateFlow<List<Medicine>> = _medicineQuery
        .flatMapLatest { query ->
            if (query.isBlank()) {
                repository.allMedicines
            } else {
                repository.searchMedicines(query)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setMedicineQuery(query: String) {
        _medicineQuery.value = query
    }

    fun addMedicine(name: String, description: String, dosage: String, sideEffects: String, verified: Boolean, category: String) {
        viewModelScope.launch {
            repository.insertMedicine(Medicine(
                name = name,
                description = description,
                dosage = dosage,
                sideEffects = sideEffects,
                verified = verified,
                category = category
            ))
        }
    }

    fun updateMedicineVerification(medicine: Medicine, verified: Boolean) {
        viewModelScope.launch {
            repository.updateMedicine(medicine.copy(verified = verified))
        }
    }

    fun deleteMedicine(id: Int) {
        viewModelScope.launch {
            repository.deleteMedicine(id)
        }
    }

    // AI-powered verification
    private val _aiMedicineCheckResult = MutableStateFlow<String?>(null)
    val aiMedicineCheckResult: StateFlow<String?> = _aiMedicineCheckResult.asStateFlow()

    private val _aiMedicineCheckLoading = MutableStateFlow(false)
    val aiMedicineCheckLoading: StateFlow<Boolean> = _aiMedicineCheckLoading.asStateFlow()

    fun verifyMedicineWithAI(medicineName: String) {
        _aiMedicineCheckLoading.value = true
        _aiMedicineCheckResult.value = null
        viewModelScope.launch {
            val prompt = """
                As an expert AI Pharmacist, provide a comprehensive verified medical breakdown for the medicine: "$medicineName".
                Please format your response clearly with these sections:
                1. 🔬 DESCRIPTION & PRIMARY USES: What is it, what does it treat?
                2. 💊 RECOMMENDED DOSAGE: Standard adult dosages.
                3. ⚠️ IMPORTANT SIDE EFFECTS & WARNINGS: High priority safety information.
                4. 🚫 DRUG INTERACTIONS: Key substances to avoid.
                5. ⚕️ VERIFICATION STATUS: Based on global FDA/WHO standards, is this considered a safe and verified drug?
                Keep the tone extremely helpful, highly professional, objective, and medically accurate.
            """.trimIndent()

            val response = GeminiClient.generateResponse(
                prompt = prompt,
                systemInstruction = "You are a professional clinical pharmacist. Provide accurate, clear, and structured drug information."
            )
            _aiMedicineCheckResult.value = response
            _aiMedicineCheckLoading.value = false
        }
    }

    // ==========================================
    // 6. FAKE NEWS & MEDICAL MYTHS DATASET
    // ==========================================
    val allFakeNews: StateFlow<List<FakeNewsItem>> = repository.allFakeNews
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _fakeNewsQuery = MutableStateFlow("")
    val fakeNewsQuery: StateFlow<String> = _fakeNewsQuery.asStateFlow()

    val searchedFakeNews: StateFlow<List<FakeNewsItem>> = _fakeNewsQuery
        .flatMapLatest { query ->
            if (query.isBlank()) {
                repository.allFakeNews
            } else {
                repository.searchFakeNews(query)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setFakeNewsQuery(query: String) {
        _fakeNewsQuery.value = query
    }

    fun addFakeNewsItem(myth: String, fact: String, explanation: String, category: String) {
        viewModelScope.launch {
            repository.insertFakeNews(FakeNewsItem(
                myth = myth,
                fact = fact,
                explanation = explanation,
                category = category
            ))
        }
    }

    fun deleteFakeNewsItem(id: Int) {
        viewModelScope.launch {
            repository.deleteFakeNews(id)
        }
    }

    // AI Myth buster check
    private val _aiMythCheckResult = MutableStateFlow<String?>(null)
    val aiMythCheckResult: StateFlow<String?> = _aiMythCheckResult.asStateFlow()

    private val _aiMythCheckLoading = MutableStateFlow(false)
    val aiMythCheckLoading: StateFlow<Boolean> = _aiMythCheckLoading.asStateFlow()

    fun checkMythWithAI(userClaim: String) {
        _aiMythCheckLoading.value = true
        _aiMythCheckResult.value = null
        viewModelScope.launch {
            val prompt = """
                Analyze the following health claim/myth: "$userClaim".
                Provide a structured medical assessment.
                1. 🚨 VERDICT: (Start with either "TRUE", "FALSE", "PARTIALLY TRUE" or "MISLEADING" in bold).
                2. 🔍 THE TRUTH (THE FACT): State the medical fact concisely.
                3. 🧠 SCIENTIFIC EXPLANATION: Explain why in simple but accurate clinical terms.
                4. 💡 SAFE RECOMMENDATION: Give safe clinical guidance to the patient.
                Keep it clear, engaging, educational, and evidence-based.
            """.trimIndent()

            val response = GeminiClient.generateResponse(
                prompt = prompt,
                systemInstruction = "You are a clinical investigator debunking medical misinformation. Provide evidence-based, compassionate explanations."
            )
            _aiMythCheckResult.value = response
            _aiMythCheckLoading.value = false
        }
    }

    // ==========================================
    // 7. COMPASSIONATE AI CLINICAL CHATBOT
    // ==========================================
    private val _chatbotMessages = MutableStateFlow<List<ChatBotMessage>>(listOf(
        ChatBotMessage("AI", "Hello! I am your MediVerse Clinical Companion. How can I help you manage your health today?")
    ))
    val chatbotMessages: StateFlow<List<ChatBotMessage>> = _chatbotMessages.asStateFlow()

    private val _chatbotLoading = MutableStateFlow(false)
    val chatbotLoading: StateFlow<Boolean> = _chatbotLoading.asStateFlow()

    fun sendChatbotMessage(text: String) {
        if (text.isBlank()) return
        val currentMsg = ChatBotMessage("USER", text)
        _chatbotMessages.value = _chatbotMessages.value + currentMsg

        _chatbotLoading.value = true
        viewModelScope.launch {
            val conversationContext = _chatbotMessages.value.takeLast(10).joinToString("\n") {
                "${it.sender}: ${it.text}"
            }

            val prompt = """
                The user says: "$text"
                
                Here is the recent context of the chat for reference:
                $conversationContext
                
                Respond compassionately and clinically accurately as an AI medical assistant.
                - Never diagnose definitively.
                - Use clear bullet points if giving advice.
                - If symptoms seem high-risk, advise consulting a professional doctor immediately and suggest booking an appointment inside MediVerse.
                - Keep responses friendly, objective, and supportive.
            """.trimIndent()

            val response = GeminiClient.generateResponse(
                prompt = prompt,
                systemInstruction = "You are a compassionate, knowledgeable AI clinical companion built into MediVerse. You give general health advice, answer questions, debunk worries, and guide users to proper care. You do not give diagnostic finality."
            )

            _chatbotMessages.value = _chatbotMessages.value + ChatBotMessage("AI", response)
            _chatbotLoading.value = false
        }
    }

    fun clearChatbotHistory() {
        _chatbotMessages.value = listOf(
            ChatBotMessage("AI", "Hello! I am your MediVerse Clinical Companion. How can I help you manage your health today?")
        )
    }

    // ==========================================
    // 8. AI SYMPTOM CHECKER & DISEASE PREDICTION
    // ==========================================
    private val _symptomCheckResult = MutableStateFlow<String?>(null)
    val symptomCheckResult: StateFlow<String?> = _symptomCheckResult.asStateFlow()

    private val _symptomCheckLoading = MutableStateFlow(false)
    val symptomCheckLoading: StateFlow<Boolean> = _symptomCheckLoading.asStateFlow()

    fun analyzeSymptoms(symptoms: String, age: String, gender: String, duration: String) {
        _symptomCheckLoading.value = true
        _symptomCheckResult.value = null
        viewModelScope.launch {
            val prompt = """
                A patient presents with the following details:
                - Age: $age
                - Gender: $gender
                - Symptoms: $symptoms
                - Duration of symptoms: $duration

                Conduct a clinical symptom check and disease prediction analysis.
                Format the response clearly:
                1. 🤒 POSSIBLE CONDITIONS (DISEASE PREDICTION): Predict 2-3 potential conditions (with estimated probability percentages e.g., Common Cold [75%]). Explain why they match the symptoms.
                2. 🔍 CRITICAL SYMPTOMS CHECK: Highlight if any symptoms indicate danger or emergency signs.
                3. 🏠 SELF-CARE & FIRST AID ACTIONS: Give immediate safe home care steps.
                4. 👨‍⚕️ SPECIALIST RECOMMENDATION: What type of doctor specialty (e.g., Cardiologist, ENT) should they consult?
                
                ⚠️ DISCLAIMER: Boldly include a clinical disclaimer that this is an AI-powered prediction and does not replace professional physical consultation.
            """.trimIndent()

            val response = GeminiClient.generateResponse(
                prompt = prompt,
                systemInstruction = "You are an advanced clinical triage advisor. You perform symptom assessment and potential disease mapping based on statistical and clinical criteria, while providing strict safety warnings."
            )
            _symptomCheckResult.value = response
            _symptomCheckLoading.value = false
        }
    }

    // ==========================================
    // 9. ADMIN DOCTOR VERIFICATION ACTIONS
    // ==========================================
    fun verifyDoctorByAdmin(doctorId: String, verify: Boolean) {
        viewModelScope.launch {
            repository.verifyDoctor(doctorId, verify)
        }
    }
}
