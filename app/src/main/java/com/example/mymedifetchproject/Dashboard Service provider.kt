package com.example.mymedifetchproject.provider

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mymedifetchproject.data.AuthViewModel
import com.example.mymedifetchproject.ui.theme.MyMedifetchProjectTheme
import com.example.mymedifetchproject.shared.Screen // ✅ Added to access createRoute

// --- DATA MODELS ---
enum class ProviderTab(val label: String, val icon: ImageVector) {
    Home("Home", Icons.Default.Dashboard),
    Patients("Directory", Icons.Default.People),
    Prescription("Prescribe", Icons.Default.Assignment),
    Profile("Account", Icons.Default.Person)
}

@Composable
fun DashboardServiceProviderScreen(
    authViewModel: AuthViewModel = viewModel(),
    isDarkMode: Boolean,
    onThemeToggle: (Boolean) -> Unit,
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit = {}
) {
    LaunchedEffect(Unit) { authViewModel.fetchUserProfile() }

    val profile by authViewModel.userProfile
    val currentUser = authViewModel.currentUser
    var selectedTab by remember { mutableStateOf(ProviderTab.Home) }
    var showLabInbox by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    val bgColor = if (isDarkMode) Color.Black else Color(0xFFF8FAFF)
    val accentBlue = if (isDarkMode) Color(0xFF64B5F6) else Color(0xFF0D47A1)
    val cardBg = if (isDarkMode) Color(0xFF1A1A1A) else Color.White

    // --- LOGOUT CONFIRMATION DIALOG ---
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Confirm Logout") },
            text = { Text("Are you sure you want to sign out of your account?") },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutDialog = false
                    onLogout()
                }) {
                    Text("Logout", color = Color.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        bottomBar = {
            if (!showLabInbox) {
                NavigationBar(containerColor = cardBg, tonalElevation = 8.dp) {
                    ProviderTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            label = { Text(tab.label, fontSize = 10.sp) },
                            icon = { Icon(imageVector = tab.icon, contentDescription = tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = accentBlue,
                                indicatorColor = accentBlue.copy(alpha = 0.1f)
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize().background(bgColor)) {

            if (!showLabInbox && selectedTab != ProviderTab.Profile) {
                SharedProviderHeader(
                    authViewModel = authViewModel,
                    name = profile?.full_name ?: "Fetching...",
                    role = profile?.role ?: "Provider",
                    specialty = profile?.specialty ?: "Specialist",
                    id = currentUser?.uid?.take(8)?.uppercase() ?: "SYNCING",
                    isDarkMode = isDarkMode,
                    accentBlue = accentBlue
                )
            }

            when {
                showLabInbox -> ProviderLabInboxView(isDarkMode, accentBlue) { showLabInbox = false }
                selectedTab == ProviderTab.Home -> ProviderHomeContent(
                    accentBlue,
                    onDir = { selectedTab = ProviderTab.Patients },
                    onLab = { showLabInbox = true },
                    onRx = { selectedTab = ProviderTab.Prescription }
                )
                // ✅ EMBEDDED DIRECTORY LIST
                selectedTab == ProviderTab.Patients -> ProviderPatientListScreen(
                    viewModel = authViewModel,
                    isDarkMode = isDarkMode,
                    onPatientClick = { reportId ->
                        // Use the createRoute helper from your Screen.kt
                        val route = Screen.PatientDetail.createRoute(reportId)
                        onNavigate(route)
                    }
                )
                selectedTab == ProviderTab.Prescription -> ProviderPrescriptionContent(accentBlue, isDarkMode)
                selectedTab == ProviderTab.Profile -> ProfessionalProfileView(
                    authViewModel, isDarkMode, onThemeToggle,
                    onLogoutClick = { showLogoutDialog = true },
                    onEditProfile = { onNavigate("edit_profile") }
                )
            }
        }
    }
}

// --- HOME CONTENT ---
@Composable
fun ProviderHomeContent(accentBlue: Color, onDir: () -> Unit, onLab: () -> Unit, onRx: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth().height(100.dp).clickable { onDir() },
            colors = CardDefaults.cardColors(accentBlue),
            shape = RoundedCornerShape(16.dp)
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("FIND & ACCESS PATIENTS", color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp, textAlign = TextAlign.Center)
            }
        }

        Button(onClick = onRx, modifier = Modifier.fillMaxWidth().height(56.dp), colors = ButtonDefaults.buttonColors(accentBlue), shape = RoundedCornerShape(12.dp)) {
            Text("NEW PRESCRIPTION", fontWeight = FontWeight.Bold)
        }

        OutlinedButton(onClick = onLab, modifier = Modifier.fillMaxWidth().height(56.dp), border = BorderStroke(1.dp, accentBlue), shape = RoundedCornerShape(12.dp)) {
            Text("REVIEW LAB RESULTS", color = accentBlue, fontWeight = FontWeight.Bold)
        }
    }
}

// --- PRESCRIPTION CONTENT ---
@Composable
fun ProviderPrescriptionContent(accentBlue: Color, isDarkMode: Boolean) {
    var drugName by remember { mutableStateOf("") }
    var dosage by remember { mutableStateOf("") }
    var instructions by remember { mutableStateOf("") }
    val cardBg = if (isDarkMode) Color(0xFF1A1A1A) else Color.White

    Column(Modifier.padding(20.dp).verticalScroll(rememberScrollState())) {
        Text("New Prescription", fontSize = 22.sp, fontWeight = FontWeight.Black, color = accentBlue)
        Spacer(Modifier.height(16.dp))

        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(cardBg)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = drugName, onValueChange = { drugName = it }, label = { Text("Drug Name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = dosage, onValueChange = { dosage = it }, label = { Text("Dosage / Strength") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Instructions") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { /* Logic to save */ },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(accentBlue),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(imageVector = Icons.Default.Send, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("SEND TO PATIENT", fontWeight = FontWeight.Bold)
        }
    }
}

// --- PROFILE VIEW (REFINED) ---
@Composable
fun ProfessionalProfileView(
    authViewModel: AuthViewModel,
    isDarkMode: Boolean,
    onThemeToggle: (Boolean) -> Unit,
    onLogoutClick: () -> Unit,
    onEditProfile: () -> Unit
) {
    val profile by authViewModel.userProfile
    val cardBg = if (isDarkMode) Color(0xFF1A1A1A) else Color.White
    val accentBlue = if (isDarkMode) Color(0xFF64B5F6) else Color(0xFF0D47A1)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(100.dp).clip(CircleShape).background(accentBlue.copy(0.1f)), contentAlignment = Alignment.Center) {
                Icon(imageVector = Icons.Default.Person, contentDescription = null, modifier = Modifier.size(50.dp), tint = accentBlue)
            }
            Spacer(Modifier.height(12.dp))
            Text(profile?.full_name ?: "Loading...", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(profile?.role ?: "Medical Provider", color = Color.Gray, fontSize = 14.sp)
        }

        Spacer(Modifier.height(32.dp))

        Text("Personal Information", fontWeight = FontWeight.Bold, color = accentBlue, fontSize = 12.sp)
        Card(Modifier.fillMaxWidth().padding(vertical = 8.dp), colors = CardDefaults.cardColors(cardBg)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                ProfileDetailRow(Icons.Default.Email, "Email", profile?.email ?: "Not set")
                ProfileDetailRow(Icons.Default.Phone, "Phone", profile?.phone ?: "Not set")
                ProfileDetailRow(Icons.Default.Work, "Specialty", profile?.specialty ?: "General")
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("Settings", fontWeight = FontWeight.Bold, color = accentBlue, fontSize = 12.sp)
        Card(Modifier.fillMaxWidth().padding(vertical = 8.dp), colors = CardDefaults.cardColors(cardBg)) {
            Column {
                Row(
                    Modifier.fillMaxWidth().clickable { onEditProfile() }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Default.Edit, contentDescription = null, tint = accentBlue)
                    Spacer(Modifier.width(12.dp))
                    Text("Edit Profile Info", Modifier.weight(1f))
                    Icon(imageVector = Icons.Default.ChevronRight, contentDescription = null, tint = Color.Gray)
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp, color = Color.Gray.copy(alpha = 0.2f))
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = if(isDarkMode) Icons.Default.DarkMode else Icons.Default.LightMode, contentDescription = null, tint = Color.Gray)
                    Spacer(Modifier.width(12.dp))
                    Text("Dark Mode", Modifier.weight(1f))
                    Switch(checked = isDarkMode, onCheckedChange = onThemeToggle)
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onLogoutClick,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFEBEE)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(imageVector = Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = Color.Red)
            Spacer(Modifier.width(8.dp))
            Text("LOGOUT", color = Color.Red, fontWeight = FontWeight.Bold)
        }
    }
}

// --- HELPERS ---
@Composable
fun ProfileDetailRow(icon: ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, modifier = Modifier.size(20.dp), tint = Color.Gray)
        Spacer(Modifier.width(16.dp))
        Column {
            Text(label, fontSize = 11.sp, color = Color.Gray)
            Text(value, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun SharedProviderHeader(authViewModel: AuthViewModel, name: String, role: String, specialty: String, id: String, isDarkMode: Boolean, accentBlue: Color) {
    val cardBg = if (isDarkMode) Color(0xFF1A1A1A) else Color.White
    val isOnline by authViewModel.isOnline
    Card(modifier = Modifier.fillMaxWidth().padding(16.dp), colors = CardDefaults.cardColors(cardBg), elevation = CardDefaults.cardElevation(2.dp)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(45.dp).background(accentBlue.copy(alpha = 0.1f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(imageVector = Icons.Default.MedicalServices, contentDescription = null, tint = accentBlue)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("ID: $id | $role ($specialty)", fontSize = 10.sp, color = Color.Gray)
            }
            Switch(checked = isOnline, onCheckedChange = { authViewModel.updateAvailability(it) }, modifier = Modifier.scale(0.7f))
        }
    }
}

@Composable fun ProviderLabInboxView(isDark: Boolean, accentBlue: Color, onBack: () -> Unit) {
    val cardBg = if (isDark) Color(0xFF1A1A1A) else Color.White
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null) }
            Text("Lab Results Inbox", fontSize = 22.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.height(20.dp))
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(cardBg)) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Science, null, tint = accentBlue, modifier = Modifier.size(32.dp))
                Spacer(Modifier.width(16.dp))
                Column {
                    Text("Blood Group Test", fontWeight = FontWeight.Bold)
                    Text("Patient: Jane Doe", fontSize = 12.sp, color = Color.Gray)
                }
                Spacer(Modifier.weight(1f))
                Text("NEW", color = Color.Red, fontWeight = FontWeight.Bold, fontSize = 10.sp)
            }
        }
    }
}

// --- DUAL-MODE PREVIEWS ---
@Preview(showBackground = true, name = "Light Mode")
@Composable
fun ProviderDashboardPreviewLight() {
    MyMedifetchProjectTheme(darkTheme = false) {
        DashboardServiceProviderScreen(isDarkMode = false, onThemeToggle = {}, onNavigate = {}, onLogout = {})
    }
}

@Preview(showBackground = true, name = "Dark Mode")
@Composable
fun ProviderDashboardPreviewDark() {
    MyMedifetchProjectTheme(darkTheme = true) {
        DashboardServiceProviderScreen(isDarkMode = true, onThemeToggle = {}, onNavigate = {}, onLogout = {})
    }
}