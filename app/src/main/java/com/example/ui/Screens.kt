package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.*
import java.text.SimpleDateFormat
import java.util.*

// ==========================================
// NAVIGATION DEF
// ==========================================
sealed class Screen {
    object Login : Screen()
    object PatientDashboard : Screen()
    object PatientSymptomChecker : Screen()
    object PatientDiseasePrediction : Screen()
    object PatientChatbot : Screen()
    object PatientMedicineVerification : Screen()
    object PatientFakeNews : Screen()
    object PatientBookAppointment : Screen()
    data class ChatRoom(val appointment: Appointment) : Screen()
    
    object DoctorDashboard : Screen()
    data class DoctorConsultation(val appointment: Appointment) : Screen()
    
    object AdminDashboard : Screen()
    object AdminDoctorVerify : Screen()
    object AdminManageMedicines : Screen()
    object AdminManageFakeNews : Screen()
}

// ==========================================
// CENTRAL TOP BAR COMPOSABLES (M3 COMPLIANT)
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediVerseTopAppBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        title = { Text(title, fontWeight = FontWeight.Bold, fontSize = 20.sp) },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = MaterialTheme.colorScheme.onPrimary,
            navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimary
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediVerseCustomTopAppBar(
    title: @Composable () -> Unit,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        title = title,
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = MaterialTheme.colorScheme.onPrimary,
            navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimary
        )
    )
}

// ==========================================
// MAIN RECEPTACLE & ENTRY LAYOUT
// ==========================================
@Composable
fun MediVerseApp(viewModel: MediVerseViewModel) {
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Login) }
    val currentUser by viewModel.currentUser.collectAsState()
    val activeCall by viewModel.activeCall.collectAsState()

    // Enforce role redirection if user changes or log out happens
    LaunchedEffect(currentUser) {
        if (currentUser == null) {
            currentScreen = Screen.Login
        } else {
            when (currentUser?.role) {
                "PATIENT" -> {
                    if (currentScreen is Screen.Login) currentScreen = Screen.PatientDashboard
                }
                "DOCTOR" -> {
                    if (currentScreen is Screen.Login) currentScreen = Screen.DoctorDashboard
                }
                "ADMIN" -> {
                    if (currentScreen is Screen.Login) currentScreen = Screen.AdminDashboard
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            bottomBar = {
                if (currentUser != null && activeCall == null) {
                    MediVerseBottomNavigation(
                        currentScreen = currentScreen,
                        role = currentUser?.role ?: "PATIENT",
                        onNavigate = { currentScreen = it },
                        onLogout = {
                            viewModel.logout()
                            currentScreen = Screen.Login
                        }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                AnimatedContent(
                    targetState = currentScreen,
                    transitionSpec = {
                        fadeIn() togetherWith fadeOut()
                    },
                    label = "ScreenTransition"
                ) { screen ->
                    when (screen) {
                        is Screen.Login -> LoginScreen(viewModel = viewModel)
                        
                        // Patient screens
                        is Screen.PatientDashboard -> PatientDashboardScreen(
                            viewModel = viewModel,
                            onNavigate = { currentScreen = it }
                        )
                        is Screen.PatientSymptomChecker -> PatientSymptomCheckerScreen(
                            viewModel = viewModel,
                            onBack = { currentScreen = Screen.PatientDashboard }
                        )
                        is Screen.PatientDiseasePrediction -> PatientDiseasePredictionScreen(
                            viewModel = viewModel,
                            onBack = { currentScreen = Screen.PatientDashboard }
                        )
                        is Screen.PatientChatbot -> PatientChatbotScreen(
                            viewModel = viewModel,
                            onBack = { currentScreen = Screen.PatientDashboard }
                        )
                        is Screen.PatientMedicineVerification -> PatientMedicineVerificationScreen(
                            viewModel = viewModel,
                            onBack = { currentScreen = Screen.PatientDashboard }
                        )
                        is Screen.PatientFakeNews -> PatientFakeNewsScreen(
                            viewModel = viewModel,
                            onBack = { currentScreen = Screen.PatientDashboard }
                        )
                        is Screen.PatientBookAppointment -> PatientBookAppointmentScreen(
                            viewModel = viewModel,
                            onBack = { currentScreen = Screen.PatientDashboard }
                        )
                        is Screen.ChatRoom -> ChatRoomScreen(
                            viewModel = viewModel,
                            appointment = screen.appointment,
                            onBack = { currentScreen = Screen.PatientDashboard }
                        )
                        
                        // Doctor screens
                        is Screen.DoctorDashboard -> DoctorDashboardScreen(
                            viewModel = viewModel,
                            onNavigate = { currentScreen = it }
                        )
                        is Screen.DoctorConsultation -> DoctorConsultationScreen(
                            viewModel = viewModel,
                            appointment = screen.appointment,
                            onBack = { currentScreen = Screen.DoctorDashboard }
                        )
                        
                        // Admin screens
                        is Screen.AdminDashboard -> AdminDashboardScreen(
                            viewModel = viewModel,
                            onNavigate = { currentScreen = it }
                        )
                        is Screen.AdminDoctorVerify -> AdminDoctorVerifyScreen(
                            viewModel = viewModel,
                            onBack = { currentScreen = Screen.AdminDashboard }
                        )
                        is Screen.AdminManageMedicines -> AdminManageMedicinesScreen(
                            viewModel = viewModel,
                            onBack = { currentScreen = Screen.AdminDashboard }
                        )
                        is Screen.AdminManageFakeNews -> AdminManageFakeNewsScreen(
                            viewModel = viewModel,
                            onBack = { currentScreen = Screen.AdminDashboard }
                        )
                    }
                }
            }
        }

        // Calling overlay layer
        activeCall?.let { call ->
            SimulatedCallScreen(
                callState = call,
                onEndCall = { viewModel.endCall() }
            )
        }
    }
}

// ==========================================
// BOTTOM NAVIGATION WITH EXPLICIT PADDING
// ==========================================
@Composable
fun MediVerseBottomNavigation(
    currentScreen: Screen,
    role: String,
    onNavigate: (Screen) -> Unit,
    onLogout: () -> Unit
) {
    NavigationBar(
        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
        tonalElevation = 8.dp
    ) {
        when (role) {
            "PATIENT" -> {
                NavigationBarItem(
                    selected = currentScreen is Screen.PatientDashboard || currentScreen is Screen.ChatRoom,
                    onClick = { onNavigate(Screen.PatientDashboard) },
                    icon = { Icon(Icons.Filled.Home, contentDescription = "Home") },
                    label = { Text("Home") },
                    modifier = Modifier.testTag("nav_patient_home")
                )
                NavigationBarItem(
                    selected = currentScreen is Screen.PatientBookAppointment,
                    onClick = { onNavigate(Screen.PatientBookAppointment) },
                    icon = { Icon(Icons.Filled.DateRange, contentDescription = "Book") },
                    label = { Text("Book") },
                    modifier = Modifier.testTag("nav_patient_book")
                )
                NavigationBarItem(
                    selected = currentScreen is Screen.PatientChatbot,
                    onClick = { onNavigate(Screen.PatientChatbot) },
                    icon = { Icon(Icons.Filled.QuestionAnswer, contentDescription = "AI Bot") },
                    label = { Text("AI Bot") },
                    modifier = Modifier.testTag("nav_patient_bot")
                )
            }
            "DOCTOR" -> {
                NavigationBarItem(
                    selected = currentScreen is Screen.DoctorDashboard || currentScreen is Screen.DoctorConsultation,
                    onClick = { onNavigate(Screen.DoctorDashboard) },
                    icon = { Icon(Icons.Filled.Dashboard, contentDescription = "Dashboard") },
                    label = { Text("Consult") },
                    modifier = Modifier.testTag("nav_doctor_home")
                )
            }
            "ADMIN" -> {
                NavigationBarItem(
                    selected = currentScreen is Screen.AdminDashboard,
                    onClick = { onNavigate(Screen.AdminDashboard) },
                    icon = { Icon(Icons.Filled.AdminPanelSettings, contentDescription = "Dashboard") },
                    label = { Text("Admin") },
                    modifier = Modifier.testTag("nav_admin_home")
                )
                NavigationBarItem(
                    selected = currentScreen is Screen.AdminDoctorVerify,
                    onClick = { onNavigate(Screen.AdminDoctorVerify) },
                    icon = { Icon(Icons.Filled.HowToReg, contentDescription = "Verify Doctors") },
                    label = { Text("Verify") },
                    modifier = Modifier.testTag("nav_admin_verify")
                )
            }
        }
        NavigationBarItem(
            selected = false,
            onClick = onLogout,
            icon = { Icon(Icons.Filled.Logout, contentDescription = "Logout") },
            label = { Text("Logout") },
            modifier = Modifier.testTag("nav_logout")
        )
    }
}

// ==========================================
// 1. AUTH / LOGIN SCREEN
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(viewModel: MediVerseViewModel) {
    var idInput by remember { mutableStateOf("patient_1") }
    var nameInput by remember { mutableStateOf("") }
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("••••••••") }
    var selectedRole by remember { mutableStateOf("PATIENT") }
    var selectedSpecialty by remember { mutableStateOf("General Physician") }
    
    var isRegisterMode by remember { mutableStateOf(false) }
    val allUsers by viewModel.allUsers.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(90.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.primary)
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.HealthAndSafety,
                contentDescription = "MediVerse Logo",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "MediVerse AI",
            style = MaterialTheme.typography.headlineLarge.copy(
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.SansSerif,
                color = MaterialTheme.colorScheme.primary
            )
        )
        Text(
            text = "AI-Powered Telemedicine Platform",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
        )

        Spacer(modifier = Modifier.height(32.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isRegisterMode) "Create Account" else "Sign In",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(16.dp))

                if (isRegisterMode) {
                    OutlinedTextField(
                        value = idInput,
                        onValueChange = { idInput = it },
                        label = { Text("Choose User ID (e.g., john_doe)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reg_id_input"),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Full Name") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reg_name_input"),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        label = { Text("Email Address") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reg_email_input"),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text("Select Account Type:", style = MaterialTheme.typography.bodySmall)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            listOf("PATIENT", "DOCTOR", "ADMIN").forEach { role ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable { selectedRole = role }
                                ) {
                                    RadioButton(
                                        selected = selectedRole == role,
                                        onClick = { selectedRole = role }
                                    )
                                    Text(role.lowercase().replaceFirstChar { it.uppercase() })
                                }
                            }
                        }
                    }

                    if (selectedRole == "DOCTOR") {
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = selectedSpecialty,
                            onValueChange = { selectedSpecialty = it },
                            label = { Text("Doctor Specialty") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }
                } else {
                    Text(
                        "Demo Accounts Switcher:",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        allUsers.forEach { user ->
                            FilterChip(
                                selected = idInput == user.id,
                                onClick = {
                                    idInput = user.id
                                    selectedRole = user.role
                                },
                                label = {
                                    Text("${user.name} (${user.role})")
                                },
                                modifier = Modifier.testTag("demo_chip_${user.id}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = idInput,
                        onValueChange = { idInput = it },
                        label = { Text("User ID") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_id_input"),
                        singleLine = true
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = passwordInput,
                    onValueChange = { passwordInput = it },
                    label = { Text("Password") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        if (isRegisterMode) {
                            if (idInput.isNotBlank() && nameInput.isNotBlank() && emailInput.isNotBlank()) {
                                viewModel.registerUser(
                                    id = idInput,
                                    name = nameInput,
                                    email = emailInput,
                                    role = selectedRole,
                                    specialty = if (selectedRole == "DOCTOR") selectedSpecialty else null
                                )
                            }
                        } else {
                            viewModel.loginAs(idInput)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("login_submit_btn")
                ) {
                    Text(if (isRegisterMode) "Register" else "Login")
                }

                Spacer(modifier = Modifier.height(12.dp))

                TextButton(
                    onClick = { isRegisterMode = !isRegisterMode },
                    modifier = Modifier.testTag("toggle_auth_mode")
                ) {
                    Text(
                        if (isRegisterMode) "Already have an account? Sign In"
                        else "New to MediVerse? Create an Account"
                    )
                }
            }
        }
    }
}

// ==========================================
// 2. PATIENT DASHBOARD SCREEN
// ==========================================
@Composable
fun PatientDashboardScreen(viewModel: MediVerseViewModel, onNavigate: (Screen) -> Unit) {
    val currentUser by viewModel.currentUser.collectAsState()
    val appointments by viewModel.patientAppointments.collectAsState()
    val prescriptions by viewModel.patientPrescriptions.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                            )
                        )
                    )
                    .padding(horizontal = 24.dp, vertical = 28.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Welcome to MediVerse,",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                            )
                            Text(
                                text = currentUser?.name ?: "Patient",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f),
                            modifier = Modifier.size(52.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccountCircle,
                                contentDescription = "Profile",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .height(160.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer)
            ) {
                AsyncImage(
                    model = R.drawable.mediverse_hero_banner_1783232826483,
                    contentDescription = "Telemedicine Hero Banner",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    error = painterResource(id = android.R.drawable.stat_notify_chat)
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.6f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "AI Clinical Triage",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "Symptom check & instant verified results",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { onNavigate(Screen.PatientSymptomChecker) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text("Check Now", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Text(
                    text = "AI Smart Health Services",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ServiceCard(
                        title = "Symptom Checker",
                        description = "Verify health signs",
                        icon = Icons.Filled.HealthAndSafety,
                        backgroundColor = Color(0xFF0F766E),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_symptom_btn"),
                        onClick = { onNavigate(Screen.PatientSymptomChecker) }
                    )
                    ServiceCard(
                        title = "Disease Predictor",
                        description = "Check probabilities",
                        icon = Icons.Filled.Troubleshoot,
                        backgroundColor = Color(0xFF14B8A6),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_prediction_btn"),
                        onClick = { onNavigate(Screen.PatientDiseasePrediction) }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ServiceCard(
                        title = "Medicine Database",
                        description = "Verify safe dosages",
                        icon = Icons.Filled.MedicalInformation,
                        backgroundColor = Color(0xFF0D9488),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_medicines_btn"),
                        onClick = { onNavigate(Screen.PatientMedicineVerification) }
                    )
                    ServiceCard(
                        title = "Fact vs Myth",
                        description = "Bust healthcare myths",
                        icon = Icons.Filled.FactCheck,
                        backgroundColor = Color(0xFFF43F5E),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_fakenews_btn"),
                        onClick = { onNavigate(Screen.PatientFakeNews) }
                    )
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Appointments & Tele-Consult",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    TextButton(onClick = { onNavigate(Screen.PatientBookAppointment) }) {
                        Text("Book New")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                if (appointments.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Filled.DateRange, contentDescription = "None", modifier = Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No appointments booked yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
                        }
                    }
                } else {
                    appointments.forEach { appt ->
                        AppointmentCard(
                            appointment = appt,
                            onJoinChat = {
                                viewModel.selectAppointmentChat(appt.id)
                                onNavigate(Screen.ChatRoom(appt))
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Medical Prescription History",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(12.dp))

                if (prescriptions.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    ) {
                        Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                            Text("No prescription records found.", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
                        }
                    }
                } else {
                    prescriptions.forEach { rx ->
                        PrescriptionCard(prescription = rx)
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun ServiceCard(
    title: String,
    description: String,
    icon: ImageVector,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(115.dp)
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        colors = CardDefaults.cardColors(containerColor = backgroundColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(32.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                    color = Color.White.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun AppointmentCard(appointment: Appointment, onJoinChat: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = appointment.doctorName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${appointment.date} • ${appointment.time}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                }
                val statusBg = when (appointment.status) {
                    "PENDING" -> MaterialTheme.colorScheme.tertiaryContainer
                    "ACCEPTED" -> Color(0xFFDCFCE7)
                    "COMPLETED" -> MaterialTheme.colorScheme.secondaryContainer
                    else -> MaterialTheme.colorScheme.errorContainer
                }
                val statusText = when (appointment.status) {
                    "PENDING" -> MaterialTheme.colorScheme.onTertiaryContainer
                    "ACCEPTED" -> Color(0xFF166534)
                    "COMPLETED" -> MaterialTheme.colorScheme.onSecondaryContainer
                    else -> MaterialTheme.colorScheme.onErrorContainer
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(statusBg)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(appointment.status, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = statusText)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = when (appointment.type) {
                            "VIDEO" -> Icons.Filled.VideoCall
                            "VOICE" -> Icons.Filled.Phone
                            else -> Icons.Filled.Chat
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = "Session Type: ${appointment.type}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (appointment.status == "ACCEPTED" || appointment.status == "COMPLETED") {
                    Button(
                        onClick = onJoinChat,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp).testTag("join_chat_btn_${appointment.id}")
                    ) {
                        Text("Enter Consult Room", fontSize = 11.sp)
                    }
                } else if (appointment.status == "PENDING") {
                    Text(
                        "Awaiting doctor confirmation",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }
    }
}

@Composable
fun PrescriptionCard(prescription: Prescription) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Rx", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(prescription.doctorName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text("MediVerse Verified Clinical Rx", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
                val dateStr = SimpleDateFormat("dd MMM, yyyy", Locale.getDefault()).format(Date(prescription.timestamp))
                Text(dateStr, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text("Diagnosis:", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
            Text(prescription.diagnosis, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))

            Spacer(modifier = Modifier.height(8.dp))
            Text("Medicines:", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            ) {
                Text(
                    prescription.medicines,
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(10.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text("Instructions:", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
            Text(prescription.instructions, style = MaterialTheme.typography.bodySmall)
        }
    }
}

// ==========================================
// 3. SYMPTOM CHECKER SCREEN
// ==========================================
@Composable
fun PatientSymptomCheckerScreen(viewModel: MediVerseViewModel, onBack: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("28") }
    var gender by remember { mutableStateOf("Male") }
    var duration by remember { mutableStateOf("3 Days") }

    val result by viewModel.symptomCheckResult.collectAsState()
    val loading by viewModel.symptomCheckLoading.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        MediVerseTopAppBar(
            title = "Clinical AI Symptom Checker",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Text(
                "Symptom Assessment",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                "Describe how you feel to query our clinical AI model for a preliminary screening and disease prediction.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(20.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Describe your symptoms...") },
                placeholder = { Text("e.g., sharp pain in lower abdomen, chest tightness with dry cough") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .testTag("symptom_input"),
                maxLines = 5
            )
            Spacer(modifier = Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = age,
                    onValueChange = { age = it },
                    label = { Text("Age") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = gender,
                    onValueChange = { gender = it },
                    label = { Text("Gender") },
                    modifier = Modifier.weight(1.2f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = duration,
                    onValueChange = { duration = it },
                    label = { Text("Duration") },
                    modifier = Modifier.weight(1.2f),
                    singleLine = true
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = { viewModel.analyzeSymptoms(query, age, gender, duration) },
                enabled = query.isNotBlank() && !loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("symptom_check_submit")
            ) {
                if (loading) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(24.dp))
                } else {
                    Text("Analyze Symptoms with AI")
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (result != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Assignment, contentDescription = "Diagnosis", tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("AI Triage Analysis Report", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        }
                        Spacer(modifier = Modifier.height(16.dp))

                        Text(result ?: "", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

// ==========================================
// 4. DISEASE PREDICTION SCREEN
// ==========================================
@Composable
fun PatientDiseasePredictionScreen(viewModel: MediVerseViewModel, onBack: () -> Unit) {
    var symptomsInput by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("30") }
    var gender by remember { mutableStateOf("Female") }
    var duration by remember { mutableStateOf("1 Week") }

    val result by viewModel.symptomCheckResult.collectAsState()
    val loading by viewModel.symptomCheckLoading.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        MediVerseTopAppBar(
            title = "Clinical Disease Prediction",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Text(
                "Disease Probability & Mapping",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                "Input physical attributes and symptoms to map statistical disease predictions utilizing deep clinical AI matching.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(20.dp))

            OutlinedTextField(
                value = symptomsInput,
                onValueChange = { symptomsInput = it },
                label = { Text("Enter detailed health changes / symptoms") },
                placeholder = { Text("e.g. constant dry mouth, increased urination frequency, extreme fatigue") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .testTag("disease_input"),
                maxLines = 4
            )
            Spacer(modifier = Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = age,
                    onValueChange = { age = it },
                    label = { Text("Age") },
                    modifier = Modifier.weight(1.2f),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = gender,
                    onValueChange = { gender = it },
                    label = { Text("Gender") },
                    modifier = Modifier.weight(1.2f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = duration,
                    onValueChange = { duration = it },
                    label = { Text("Duration") },
                    modifier = Modifier.weight(1.2f),
                    singleLine = true
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = { viewModel.analyzeSymptoms(symptomsInput, age, gender, duration) },
                enabled = symptomsInput.isNotBlank() && !loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("predict_submit")
            ) {
                if (loading) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(24.dp))
                } else {
                    Text("Predict Potential Conditions")
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (result != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.OnlinePrediction, contentDescription = "Prediction", tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("AI Disease Probability Report", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        }
                        Spacer(modifier = Modifier.height(16.dp))

                        Text(result ?: "", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

// ==========================================
// 5. AI CLINICAL CHATBOT SCREEN
// ==========================================
@Composable
fun PatientChatbotScreen(viewModel: MediVerseViewModel, onBack: () -> Unit) {
    val messages by viewModel.chatbotMessages.collectAsState()
    val loading by viewModel.chatbotLoading.collectAsState()
    var input by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        MediVerseTopAppBar(
            title = "Clinical AI Companion",
            onBack = onBack,
            actions = {
                IconButton(onClick = { viewModel.clearChatbotHistory() }, modifier = Modifier.testTag("chatbot_clear")) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Clear Chat")
                }
            }
        )

        Column(modifier = Modifier.weight(1f).padding(horizontal = 16.dp)) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages) { msg ->
                    ChatBubble(msg = msg)
                }
                if (loading) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("AI is responding...", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Ask about symptoms, medical science...") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chatbot_input"),
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 3
                )
                IconButton(
                    onClick = {
                        viewModel.sendChatbotMessage(input)
                        input = ""
                    },
                    enabled = input.isNotBlank() && !loading,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (input.isNotBlank() && !loading) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        )
                        .testTag("chatbot_send"),
                    colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                }
            }
        }
    }
}

@Composable
fun ChatBubble(msg: ChatBotMessage) {
    val isUser = msg.sender == "USER"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!isUser) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Android, contentDescription = "AI", tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        Box(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isUser) 16.dp else 0.dp,
                        bottomEnd = if (isUser) 0.dp else 16.dp
                    )
                )
                .background(
                    if (isUser) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceVariant
                )
                .padding(12.dp)
        ) {
            Text(
                text = msg.text,
                color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp
            )
        }

        if (isUser) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Person, contentDescription = "User", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

// ==========================================
// 6. MEDICINE VERIFICATION SCREEN
// ==========================================
@Composable
fun PatientMedicineVerificationScreen(viewModel: MediVerseViewModel, onBack: () -> Unit) {
    var nameQuery by remember { mutableStateOf("") }
    val searchResults by viewModel.searchedMedicines.collectAsState()
    val aiResult by viewModel.aiMedicineCheckResult.collectAsState()
    val aiLoading by viewModel.aiMedicineCheckLoading.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        MediVerseTopAppBar(
            title = "Clinical Medicine Database",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Text(
                "Verify Medicines & Dosages",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Search our certified medicine database or query Clinical AI to verify standard usage, safety parameters, and side effects.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedTextField(
                value = nameQuery,
                onValueChange = {
                    nameQuery = it
                    viewModel.setMedicineQuery(it)
                },
                label = { Text("Search medicine name (e.g., Amoxicillin)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("med_search_input"),
                trailingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                singleLine = true
            )

            Spacer(modifier = Modifier.height(20.dp))

            if (nameQuery.isNotBlank()) {
                Button(
                    onClick = { viewModel.verifyMedicineWithAI(nameQuery) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("med_ai_check_btn")
                ) {
                    if (aiLoading) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = "AI")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Request In-Depth AI Medical Breakdown")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }

            if (aiResult != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = "AI Report", tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("AI Pharmacist Assessment Report", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(aiResult ?: "", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Text(
                "Local Registry Search Results:",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(bottom = 8.dp)
            )

            if (searchResults.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text("No local records found. Try the AI Breakdown option!", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
                }
            } else {
                searchResults.forEach { med ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Medication, contentDescription = "Med", tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(med.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                }

                                val verifyBg = if (med.verified) Color(0xFFDCFCE7) else MaterialTheme.colorScheme.errorContainer
                                val verifyText = if (med.verified) Color(0xFF166534) else MaterialTheme.colorScheme.onErrorContainer
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(verifyBg)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        if (med.verified) "VERIFIED CLINICAL" else "UNVERIFIED TRIAL",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = verifyText
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Category: ${med.category}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text(med.description, style = MaterialTheme.typography.bodyMedium)

                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Standard Dosage:", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text(med.dosage, style = MaterialTheme.typography.bodyMedium)

                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Side Effects & Risks:", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text(med.sideEffects, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 7. FAKE NEWS / MYTH BUSTER SCREEN
// ==========================================
@Composable
fun PatientFakeNewsScreen(viewModel: MediVerseViewModel, onBack: () -> Unit) {
    var searchMyth by remember { mutableStateOf("") }
    val localMyths by viewModel.searchedFakeNews.collectAsState()
    val aiResult by viewModel.aiMythCheckResult.collectAsState()
    val aiLoading by viewModel.aiMythCheckLoading.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        MediVerseTopAppBar(
            title = "Clinical Myth Buster",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Text(
                "Debunk Medical Misinformation",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Health myths spread fast. Submit claims to our clinical AI, or search our compiled Medical Truth index to verify what is healthy.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedTextField(
                value = searchMyth,
                onValueChange = {
                    searchMyth = it
                    viewModel.setFakeNewsQuery(it)
                },
                label = { Text("Search myth or submit a health claim to verify...") },
                placeholder = { Text("e.g. Does vitamin C prevent the flu?") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("myth_input_search"),
                singleLine = false,
                maxLines = 3
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (searchMyth.isNotBlank()) {
                Button(
                    onClick = { viewModel.checkMythWithAI(searchMyth) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("myth_ai_check_btn")
                ) {
                    if (aiLoading) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.HealthAndSafety, contentDescription = "Shield")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Verify Claim with Clinical AI")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }

            if (aiResult != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.FactCheck, contentDescription = "AI Verification", tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Clinical AI Verdict", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(aiResult ?: "", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Text(
                "Compiled Medical Truths Index:",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(bottom = 12.dp)
            )

            if (localMyths.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text("No index match. Enter a custom claim to run the AI checker!", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
                }
            } else {
                localMyths.forEach { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Cancel, contentDescription = "Myth", tint = MaterialTheme.colorScheme.error)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "Myth: ${item.myth}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Fact", tint = Color(0xFF166534))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "Fact: ${item.fact}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF166534)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = item.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 8. BOOK APPOINTMENT SCREEN
// ==========================================
@Composable
fun PatientBookAppointmentScreen(viewModel: MediVerseViewModel, onBack: () -> Unit) {
    val doctors by viewModel.doctors.collectAsState()
    var selectedDoctor by remember { mutableStateOf<User?>(null) }
    var dateInput by remember { mutableStateOf("2026-07-10") }
    var timeInput by remember { mutableStateOf("11:00 AM") }
    var symptomInput by remember { mutableStateOf("") }
    var sessionType by remember { mutableStateOf("VIDEO") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        MediVerseTopAppBar(
            title = "Schedule Tele-Consultation",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Text(
                "1. Choose Verified Physician",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (doctors.isEmpty()) {
                Text("No physicians registered yet.")
            } else {
                doctors.forEach { doc ->
                    val isSelected = selectedDoctor?.id == doc.id
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { selectedDoctor = doc }
                            .testTag("doctor_select_${doc.id}"),
                        border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                            else MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.AccountCircle, contentDescription = "Doc", modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(doc.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                    if (doc.isVerified) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(Icons.Filled.Verified, contentDescription = "Verified", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text("Specialty: ${doc.specialty ?: "General Physician"}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                "2. Session Details",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = dateInput,
                onValueChange = { dateInput = it },
                label = { Text("Consultation Date (YYYY-MM-DD)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = timeInput,
                onValueChange = { timeInput = it },
                label = { Text("Preferred Time Slot (e.g. 10:30 AM)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = symptomInput,
                onValueChange = { symptomInput = it },
                label = { Text("Describe Symptoms/Reason for visit") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .testTag("book_symptoms_input"),
                maxLines = 4
            )

            Spacer(modifier = Modifier.height(16.dp))
            Text("Preferred Consult Mode:", style = MaterialTheme.typography.bodySmall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf("VIDEO", "VOICE", "CHAT").forEach { type ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { sessionType = type }
                    ) {
                        RadioButton(selected = sessionType == type, onClick = { sessionType = type })
                        Text(type)
                    }
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            Button(
                onClick = {
                    selectedDoctor?.let { doc ->
                        viewModel.bookAppointment(
                            doctorId = doc.id,
                            doctorName = doc.name,
                            date = dateInput,
                            time = timeInput,
                            symptoms = symptomInput,
                            type = sessionType
                        )
                        onBack()
                    }
                },
                enabled = selectedDoctor != null && symptomInput.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("book_submit_btn")
            ) {
                Text("Confirm & Book Appointment")
            }
        }
    }
}

// ==========================================
// 9. SECURE TELEMED CHATROOM SCREEN
// ==========================================
@Composable
fun ChatRoomScreen(viewModel: MediVerseViewModel, appointment: Appointment, onBack: () -> Unit) {
    val messages by viewModel.chatMessages.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    var inputMessage by remember { mutableStateOf("") }

    val otherUserName = if (currentUser?.role == "PATIENT") appointment.doctorName else appointment.patientName

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        MediVerseCustomTopAppBar(
            title = {
                Column {
                    Text(otherUserName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text("Secure clinical connection active", fontSize = 10.sp, color = Color.White.copy(alpha = 0.8f))
                }
            },
            onBack = onBack,
            actions = {
                if (appointment.status == "ACCEPTED") {
                    IconButton(onClick = { viewModel.initiateCall(appointment, isVideo = false) }, modifier = Modifier.testTag("trigger_audio_call")) {
                        Icon(Icons.Filled.Phone, contentDescription = "Voice Call")
                    }
                    IconButton(onClick = { viewModel.initiateCall(appointment, isVideo = true) }, modifier = Modifier.testTag("trigger_video_call")) {
                        Icon(Icons.Filled.VideoCall, contentDescription = "Video Call")
                    }
                }
            }
        )

        Column(modifier = Modifier.weight(1f).padding(horizontal = 16.dp)) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Clinical notes: \"${appointment.symptoms}\"",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages) { msg ->
                    val isOwn = msg.senderId == currentUser?.id
                    
                    if (msg.callType != null) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (msg.callType == "VIDEO") Icons.Filled.VideoCall else Icons.Filled.Phone,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(msg.message, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isOwn) Arrangement.End else Arrangement.Start
                        ) {
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 280.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isOwn) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = msg.message,
                                    color = if (isOwn) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputMessage,
                    onValueChange = { inputMessage = it },
                    placeholder = { Text("Secure message...") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_text_input"),
                    shape = RoundedCornerShape(24.dp)
                )
                IconButton(
                    onClick = {
                        val receiver = if (currentUser?.role == "PATIENT") appointment.doctorId else appointment.patientId
                        viewModel.sendChatMessage(
                            appointmentId = appointment.id,
                            message = inputMessage,
                            senderId = currentUser?.id ?: "",
                            receiverId = receiver
                        )
                        inputMessage = ""
                    },
                    enabled = inputMessage.isNotBlank(),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (inputMessage.isNotBlank()) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        )
                        .testTag("chat_send_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.White)
                }
            }
        }
    }
}

// ==========================================
// 10. DOCTOR DASHBOARD SCREEN
// ==========================================
@Composable
fun DoctorDashboardScreen(viewModel: MediVerseViewModel, onNavigate: (Screen) -> Unit) {
    val currentUser by viewModel.currentUser.collectAsState()
    val appointments by viewModel.doctorAppointments.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                        )
                    )
                )
                .padding(horizontal = 24.dp, vertical = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = currentUser?.name ?: "Doctor",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        if (currentUser?.isVerified == true) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.Filled.Verified, contentDescription = "Verified Clinic", tint = Color(0xFFDCFCE7), modifier = Modifier.size(20.dp))
                        }
                    }
                    Text(
                        text = "Physician Consultation Portal • ${currentUser?.specialty ?: "General Medicine"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (currentUser?.isVerified == true) Color(0xFFDCFCE7) else MaterialTheme.colorScheme.errorContainer)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        if (currentUser?.isVerified == true) "VERIFIED" else "PENDING VERIFICATION",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (currentUser?.isVerified == true) Color(0xFF166534) else MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        if (currentUser?.isVerified == false) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Warning, contentDescription = "Warning", tint = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        "Your physician credentials are awaiting Admin verification. You can review appointments but cannot accept/trigger consultations until approved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
        ) {
            item {
                Text(
                    text = "Tele-Consultation Bookings",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            if (appointments.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    ) {
                        Box(modifier = Modifier.padding(32.dp), contentAlignment = Alignment.Center) {
                            Text("No consultation bookings scheduled yet.", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
                        }
                    }
                }
            } else {
                items(appointments) { appt ->
                    DoctorAppointmentItem(
                        appointment = appt,
                        isVerified = currentUser?.isVerified ?: false,
                        onAccept = { viewModel.updateAppointmentStatus(appt.id, "ACCEPTED") },
                        onReject = { viewModel.updateAppointmentStatus(appt.id, "REJECTED") },
                        onConsult = {
                            viewModel.selectAppointmentChat(appt.id)
                            onNavigate(Screen.DoctorConsultation(appt))
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
fun DoctorAppointmentItem(
    appointment: Appointment,
    isVerified: Boolean,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    onConsult: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(appointment.patientName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text("Session ID: #${appointment.id} • ${appointment.date} @ ${appointment.time}", style = MaterialTheme.typography.bodySmall)
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            when (appointment.status) {
                                "PENDING" -> MaterialTheme.colorScheme.tertiaryContainer
                                "ACCEPTED" -> Color(0xFFDCFCE7)
                                "COMPLETED" -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.errorContainer
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        appointment.status,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = when (appointment.status) {
                            "PENDING" -> MaterialTheme.colorScheme.onTertiaryContainer
                            "ACCEPTED" -> Color(0xFF166534)
                            "COMPLETED" -> MaterialTheme.colorScheme.onSecondaryContainer
                            else -> MaterialTheme.colorScheme.onErrorContainer
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
            Spacer(modifier = Modifier.height(12.dp))

            Text("Symptom Description:", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
            Text("\"${appointment.symptoms}\"", style = MaterialTheme.typography.bodyMedium)

            Spacer(modifier = Modifier.height(16.dp))

            if (appointment.status == "PENDING") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onReject,
                        enabled = isVerified,
                        modifier = Modifier.weight(1f).testTag("doc_reject_${appointment.id}"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Decline")
                    }
                    Button(
                        onClick = onAccept,
                        enabled = isVerified,
                        modifier = Modifier.weight(1f).testTag("doc_accept_${appointment.id}")
                    ) {
                        Text("Accept Visit")
                    }
                }
            } else if (appointment.status == "ACCEPTED" || appointment.status == "COMPLETED") {
                Button(
                    onClick = onConsult,
                    modifier = Modifier.fillMaxWidth().testTag("doc_consult_btn_${appointment.id}")
                ) {
                    Text(if (appointment.status == "COMPLETED") "View consultation log" else "Enter Consultation Room")
                }
            }
        }
    }
}

// ==========================================
// 11. DOCTOR CONSULTATION SCREEN (Rx WRITING)
// ==========================================
@Composable
fun DoctorConsultationScreen(viewModel: MediVerseViewModel, appointment: Appointment, onBack: () -> Unit) {
    var diagnosisInput by remember { mutableStateOf("") }
    var medicinesInput by remember { mutableStateOf("") }
    var instructionsInput by remember { mutableStateOf("") }
    var showRxSheet by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            MediVerseCustomTopAppBar(
                title = { Text("Consulting: ${appointment.patientName}", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                onBack = onBack,
                actions = {
                    if (appointment.status == "ACCEPTED") {
                        IconButton(onClick = { viewModel.initiateCall(appointment, isVideo = false) }) {
                            Icon(Icons.Filled.Phone, contentDescription = "Voice Call")
                        }
                        IconButton(onClick = { viewModel.initiateCall(appointment, isVideo = true) }) {
                            Icon(Icons.Filled.VideoCall, contentDescription = "Video Call")
                        }
                    }
                }
            )

            Column(modifier = Modifier.weight(1f)) {
                Box(modifier = Modifier.weight(1f)) {
                    ChatRoomScreen(viewModel = viewModel, appointment = appointment, onBack = onBack)
                }

                if (appointment.status == "ACCEPTED") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Session Active", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Button(
                                onClick = { showRxSheet = true },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                modifier = Modifier.testTag("doc_write_rx_trigger")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Create, contentDescription = "Rx", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Write Prescription (Rx)")
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showRxSheet) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(Color.Transparent)
                    .padding(top = 80.dp),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 16.dp),
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.PostAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("MediVerse Clinical Prescription Pad", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        }
                        IconButton(onClick = { showRxSheet = false }) {
                            Icon(Icons.Filled.Close, contentDescription = "Close")
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = diagnosisInput,
                        onValueChange = { diagnosisInput = it },
                        label = { Text("Diagnosis details") },
                        modifier = Modifier.fillMaxWidth().testTag("rx_diagnosis_input"),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = medicinesInput,
                        onValueChange = { medicinesInput = it },
                        label = { Text("Medicines & Dosages") },
                        placeholder = { Text("e.g.\n- Paracetamol 500mg (3 times a day for 5 days)\n- Amoxicillin 250mg (twice daily after food)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .testTag("rx_medicines_input"),
                        maxLines = 5
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = instructionsInput,
                        onValueChange = { instructionsInput = it },
                        label = { Text("Dietary & General patient instructions") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .testTag("rx_instructions_input"),
                        maxLines = 3
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            viewModel.writePrescription(
                                appointmentId = appointment.id,
                                diagnosis = diagnosisInput,
                                medicines = medicinesInput,
                                instructions = instructionsInput
                            )
                            showRxSheet = false
                            onBack()
                        },
                        enabled = diagnosisInput.isNotBlank() && medicinesInput.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("rx_submit_btn")
                    ) {
                        Text("Sign & Authorize Prescription")
                    }
                }
            }
        }
    }
}

// ==========================================
// 12. ADMIN ANALYTICS DASHBOARD
// ==========================================
@Composable
fun AdminDashboardScreen(viewModel: MediVerseViewModel, onNavigate: (Screen) -> Unit) {
    val appointments by viewModel.allAppointments.collectAsState()
    val doctors by viewModel.doctors.collectAsState()
    val medicines by viewModel.allMedicines.collectAsState()
    val myths by viewModel.allFakeNews.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.primary)
                .padding(horizontal = 24.dp, vertical = 28.dp)
        ) {
            Column {
                Text(
                    text = "MediVerse Central Command",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Text(
                    text = "Global System Analytics & Resource Management",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
        ) {
            item {
                Text(
                    "Platform Metrics",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard(
                        title = "Total Doctors",
                        value = "${doctors.size}",
                        color = Color(0xFF0F766E),
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Visits Scheduled",
                        value = "${appointments.size}",
                        color = Color(0xFF14B8A6),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard(
                        title = "Medicines catalog",
                        value = "${medicines.size}",
                        color = Color(0xFF0D9488),
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Myths Tracked",
                        value = "${myths.size}",
                        color = Color(0xFFF43F5E),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(28.dp))
                Text(
                    "Administrative Operations",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(12.dp))

                AdminCommandItem(
                    title = "Doctor Registry Verification",
                    description = "Verify and authorize pending credentials of physicians",
                    icon = Icons.Filled.HowToReg,
                    modifier = Modifier.testTag("admin_goto_verify_docs"),
                    onClick = { onNavigate(Screen.AdminDoctorVerify) }
                )

                Spacer(modifier = Modifier.height(10.dp))

                AdminCommandItem(
                    title = "Clinical Medicine Catalog",
                    description = "Manage, edit, and certify verified medical pharmaceuticals",
                    icon = Icons.Filled.Medication,
                    modifier = Modifier.testTag("admin_goto_medicines"),
                    onClick = { onNavigate(Screen.AdminManageMedicines) }
                )

                Spacer(modifier = Modifier.height(10.dp))

                AdminCommandItem(
                    title = "Medical Truth Dataset Manager",
                    description = "Maintain compiled medical myths and true scientific facts",
                    icon = Icons.Filled.Dataset,
                    modifier = Modifier.testTag("admin_goto_myths"),
                    onClick = { onNavigate(Screen.AdminManageFakeNews) }
                )
            }
        }
    }
}

@Composable
fun MetricCard(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.height(90.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.08f)),
        border = BorderStroke(1.dp, color.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = color)
            Text(title, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
        }
    }
}

@Composable
fun AdminCommandItem(title: String, description: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null)
        }
    }
}

// ==========================================
// 13. ADMIN DOCTOR VERIFICATION SCREEN
// ==========================================
@Composable
fun AdminDoctorVerifyScreen(viewModel: MediVerseViewModel, onBack: () -> Unit) {
    val doctors by viewModel.doctors.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        MediVerseTopAppBar(
            title = "Physician Authorization Center",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
        ) {
            item {
                Text("Doctor License Registry Approval", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Text("Authorize incoming physician registrations based on board certification checks.", style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(16.dp))
            }

            if (doctors.isEmpty()) {
                item {
                    Text("No doctors registered on platform yet.")
                }
            } else {
                items(doctors) { doc ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(doc.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Text("Specialty: ${doc.specialty}", style = MaterialTheme.typography.bodySmall)
                                Text("Email: ${doc.email}", style = MaterialTheme.typography.bodySmall)
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (doc.isVerified) {
                                    OutlinedButton(
                                        onClick = { viewModel.verifyDoctorByAdmin(doc.id, false) },
                                        modifier = Modifier.testTag("admin_unverify_${doc.id}"),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                    ) {
                                        Text("Revoke")
                                    }
                                } else {
                                    Button(
                                        onClick = { viewModel.verifyDoctorByAdmin(doc.id, true) },
                                        modifier = Modifier.testTag("admin_verify_${doc.id}"),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF166534))
                                    ) {
                                        Text("Approve")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 14. ADMIN MEDICINE MANAGER
// ==========================================
@Composable
fun AdminManageMedicinesScreen(viewModel: MediVerseViewModel, onBack: () -> Unit) {
    val medicines by viewModel.allMedicines.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    var medName by remember { mutableStateOf("") }
    var medDesc by remember { mutableStateOf("") }
    var medDose by remember { mutableStateOf("") }
    var medSide by remember { mutableStateOf("") }
    var medCategory by remember { mutableStateOf("Analgesic") }
    var medVerified by remember { mutableStateOf(true) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            MediVerseTopAppBar(
                title = "Manage Medicines Registry",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showAddDialog = true }, modifier = Modifier.testTag("admin_add_med_btn")) {
                        Icon(Icons.Filled.Add, contentDescription = "Add Medicine")
                    }
                }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
            ) {
                items(medicines) { med ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(med.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                IconButton(
                                    onClick = { viewModel.deleteMedicine(med.id) },
                                    modifier = Modifier.testTag("admin_delete_med_${med.id}")
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            Text("Category: ${med.category}", style = MaterialTheme.typography.bodySmall)
                            Text(med.description, style = MaterialTheme.typography.bodyMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = med.verified,
                                        onCheckedChange = { viewModel.updateMedicineVerification(med, it) }
                                    )
                                    Text("Verified Standard Status", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showAddDialog) {
            AlertDialog(
                onDismissRequest = { showAddDialog = false },
                title = { Text("Register New Pharmaceutical") },
                text = {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        OutlinedTextField(value = medName, onValueChange = { medName = it }, label = { Text("Medicine Name") }, modifier = Modifier.testTag("admin_med_name_input"))
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(value = medCategory, onValueChange = { medCategory = it }, label = { Text("Category") })
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(value = medDesc, onValueChange = { medDesc = it }, label = { Text("Description") })
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(value = medDose, onValueChange = { medDose = it }, label = { Text("Default Dosage") })
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(value = medSide, onValueChange = { medSide = it }, label = { Text("Side Effects") })
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (medName.isNotBlank()) {
                                viewModel.addMedicine(medName, medDesc, medDose, medSide, medVerified, medCategory)
                                showAddDialog = false
                                medName = ""
                                medDesc = ""
                                medDose = ""
                                medSide = ""
                            }
                        },
                        modifier = Modifier.testTag("admin_submit_med")
                    ) {
                        Text("Add")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

// ==========================================
// 15. ADMIN FAKE NEWS / MYTH MANAGER
// ==========================================
@Composable
fun AdminManageFakeNewsScreen(viewModel: MediVerseViewModel, onBack: () -> Unit) {
    val myths by viewModel.allFakeNews.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    var mythText by remember { mutableStateOf("") }
    var factText by remember { mutableStateOf("") }
    var explanationText by remember { mutableStateOf("") }
    var categoryText by remember { mutableStateOf("Nutrition") }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            MediVerseTopAppBar(
                title = "Medical Truth Dataset",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showAddDialog = true }, modifier = Modifier.testTag("admin_add_myth_btn")) {
                        Icon(Icons.Filled.Add, contentDescription = "Add Myth")
                    }
                }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
            ) {
                items(myths) { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Category: ${item.category}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                IconButton(
                                    onClick = { viewModel.deleteFakeNewsItem(item.id) },
                                    modifier = Modifier.testTag("admin_delete_myth_${item.id}")
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Myth: ${item.myth}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.error)
                            Text("Fact: ${item.fact}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = Color(0xFF166534))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(item.explanation, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        if (showAddDialog) {
            AlertDialog(
                onDismissRequest = { showAddDialog = false },
                title = { Text("Register Clinical Truth Card") },
                text = {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        OutlinedTextField(value = mythText, onValueChange = { mythText = it }, label = { Text("Common Myth/Claim") }, modifier = Modifier.testTag("admin_myth_input"))
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(value = factText, onValueChange = { factText = it }, label = { Text("Medical Scientific Fact") }, modifier = Modifier.testTag("admin_fact_input"))
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(value = explanationText, onValueChange = { explanationText = it }, label = { Text("Clinical Explanation") }, modifier = Modifier.testTag("admin_myth_explanation"))
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(value = categoryText, onValueChange = { categoryText = it }, label = { Text("Category (e.g. Vaccines)") })
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (mythText.isNotBlank() && factText.isNotBlank()) {
                                viewModel.addFakeNewsItem(mythText, factText, explanationText, categoryText)
                                showAddDialog = false
                                mythText = ""
                                factText = ""
                                explanationText = ""
                            }
                        },
                        modifier = Modifier.testTag("admin_submit_myth")
                    ) {
                        Text("Save")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

// ==========================================
// 16. SIMULATED ACTIVE TELEMED CALL SCREEN (Voice/Video)
// ==========================================
@Composable
fun SimulatedCallScreen(
    callState: CallState,
    onEndCall: () -> Unit
) {
    val durationStr = String.format("%02d:%02d", callState.durationSeconds / 60, callState.durationSeconds % 60)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B132B))
            .padding(24.dp)
    ) {
        if (callState.isVideo && callState.status == "CONNECTED") {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF1E293B)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.AccountBox,
                        contentDescription = "Doctor Video feed",
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                        modifier = Modifier.size(140.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Physician Camera Stream Active",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(100.dp, 150.dp)
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.4f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Person, contentDescription = "Patient Stream", tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(36.dp))
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (callState.isVideo) Icons.Filled.VideoCall else Icons.Filled.PhoneInTalk,
                        contentDescription = "Active Call",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(64.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = callState.appointment.doctorName,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )

                Text(
                    text = "MediVerse Secure Telehealth Protocol",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.6f)
                )

                if (callState.status == "RINGING") {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Establishing secure line...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (callState.status == "CONNECTED") {
                Text(
                    text = "Duration: $durationStr",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {},
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.15f))
                ) {
                    Icon(Icons.Filled.Mic, contentDescription = "Mute", tint = Color.White)
                }

                IconButton(
                    onClick = onEndCall,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.error)
                        .testTag("end_simulated_call")
                ) {
                    Icon(Icons.Filled.CallEnd, contentDescription = "End Call", tint = Color.White, modifier = Modifier.size(36.dp))
                }

                IconButton(
                    onClick = {},
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.15f))
                ) {
                    Icon(Icons.Filled.VolumeUp, contentDescription = "Volume", tint = Color.White)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
