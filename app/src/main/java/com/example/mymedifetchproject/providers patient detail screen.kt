package com.example.mymedifetchproject.provider

import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mymedifetchproject.data.AuthViewModel
import com.example.mymedifetchproject.data.HealthReport
import com.example.mymedifetchproject.data.UserProfile
import com.example.mymedifetchproject.ui.theme.MyMedifetchProjectTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderPatientDetailScreen(
    reportId: String,               // This is the ID passed from NavGraph
    authViewModel: AuthViewModel? = null,
    isDarkMode: Boolean,
    onBack: () -> Unit,
    onComplete: () -> Unit
) {
    // --- 0. STATE MANAGEMENT ---
    var showSuccessDialog by remember { mutableStateOf(false) }
    var successMessage by remember { mutableStateOf("") }
    var patientProfile by remember { mutableStateOf<UserProfile?>(null) }
    var latestReport by remember { mutableStateOf<HealthReport?>(null) }

    var isLoading by remember { mutableStateOf(authViewModel != null) }
    var doctorNotes by remember { mutableStateOf("") }

    // ✅ FIXED LOGIC: Multi-step fetch to avoid "dormant" UI
    LaunchedEffect(reportId) {
        if (authViewModel != null) {
            isLoading = true
            try {
                Log.d("MediFetch_DIAG", "Detail Screen: Fetching for Report ID: $reportId")

                // 1. Fetch the specific health report first using the new repository function
                val report = authViewModel.repository.getReportById(reportId)

                if (report != null) {
                    latestReport = report
                    // 2. Use the patient_id found INSIDE the report to fetch the profile
                    patientProfile = authViewModel.repository.getProfile(report.patient_id)
                    Log.d("MediFetch_DIAG", "Detail Screen: Successfully linked to ${patientProfile?.full_name}")
                } else {
                    Log.w("MediFetch_DIAG", "Detail Screen: Report not found for ID: $reportId")
                }

            } catch (e: Exception) {
                Log.e("MediFetch_DIAG", "Detail Screen Error: ${e.localizedMessage}")
            } finally {
                isLoading = false
            }
        }
    }

    val bgColor = if (isDarkMode) Color.Black else Color(0xFFF5F9FF)
    val cardBg = if (isDarkMode) Color(0xFF121212) else Color.White
    val primaryText = if (isDarkMode) Color.White else Color.Black
    val secondaryText = if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray
    val accentBlue = if (isDarkMode) Color(0xFF64B5F6) else Color(0xFF0D47A1)

    // --- 2. SUCCESS DIALOG ---
    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = { showSuccessDialog = false },
            icon = { Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF4CAF50), modifier = Modifier.size(40.dp)) },
            title = { Text("Update Successful", fontWeight = FontWeight.Bold) },
            text = { Text(successMessage) },
            confirmButton = {
                TextButton(onClick = {
                    showSuccessDialog = false
                    onComplete() // Navigates back via NavGraph logic
                }) {
                    Text("DONE", color = accentBlue, fontWeight = FontWeight.Bold)
                }
            },
            shape = RoundedCornerShape(16.dp),
            containerColor = cardBg,
            titleContentColor = primaryText,
            textContentColor = secondaryText
        )
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Case Review", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = bgColor, titleContentColor = primaryText
                )
            )
        }
    ) { padding ->
        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = accentBlue)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bgColor)
                    .padding(padding)
                    .padding(horizontal = 20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(modifier = Modifier.height(10.dp))

                // --- 3. PATIENT IDENTITY CARD ---
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = CircleShape, color = accentBlue.copy(0.1f), modifier = Modifier.size(50.dp)) {
                            Icon(Icons.Default.Person, null, tint = accentBlue, modifier = Modifier.padding(10.dp))
                        }
                        Spacer(modifier = Modifier.width(15.dp))
                        Column {
                            // Displays actual name from fetched profile
                            Text(
                                text = patientProfile?.full_name ?: "Unknown Patient",
                                fontWeight = FontWeight.Bold,
                                color = primaryText
                            )
                            // Displays actual phone from fetched profile
                            Text(
                                text = "Phone: ${patientProfile?.phone ?: "Not available"}",
                                color = secondaryText,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text("Health Statement (Sent by Patient)", fontWeight = FontWeight.Bold, color = accentBlue, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = cardBg,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (isDarkMode) Color.DarkGray else Color.LightGray)
                ) {
                    // Displays actual symptoms from fetched report
                    Box(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = latestReport?.symptoms ?: "No symptom description provided.",
                            color = primaryText,
                            lineHeight = 22.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(25.dp))

                Text("Your Clinical Assessment", fontWeight = FontWeight.Bold, color = secondaryText, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = doctorNotes,
                    onValueChange = { doctorNotes = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Type advice, prescription, or lab instructions...", fontSize = 14.sp) },
                    shape = RoundedCornerShape(12.dp),
                    minLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = primaryText,
                        unfocusedTextColor = primaryText,
                        focusedBorderColor = accentBlue
                    )
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            if (reportId.isNotEmpty() && authViewModel != null) {
                                authViewModel.submitDoctorAssessment(
                                    reportId = reportId,
                                    notes = doctorNotes,
                                    isLabOrder = false
                                ) { success ->
                                    if (success) {
                                        successMessage = "Advice sent. This case is now marked as Completed."
                                        showSuccessDialog = true
                                    }
                                }
                            }
                        },
                        modifier = Modifier.weight(1f).height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("GIVE ADVICE", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            if (reportId.isNotEmpty() && authViewModel != null) {
                                authViewModel.submitDoctorAssessment(
                                    reportId = reportId,
                                    notes = doctorNotes,
                                    isLabOrder = true
                                ) { success ->
                                    if (success) {
                                        successMessage = "Lab test ordered. The patient will be notified to find a laboratory."
                                        showSuccessDialog = true
                                    }
                                }
                            }
                        },
                        modifier = Modifier.weight(1f).height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accentBlue),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("ORDER LAB", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(30.dp))
            }
        }
    }
}

// --- DUAL MODE PREVIEWS ---

@Preview(name = "Light Mode", showBackground = true)
@Composable
fun ProviderPatientDetailLightPreview() {
    MyMedifetchProjectTheme(darkTheme = false) {
        ProviderPatientDetailScreen(
            reportId = "123",
            authViewModel = null,
            isDarkMode = false,
            onBack = {},
            onComplete = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
fun ProviderPatientDetailDarkPreview() {
    MyMedifetchProjectTheme(darkTheme = true) {
        ProviderPatientDetailScreen(
            reportId = "123",
            authViewModel = null,
            isDarkMode = true,
            onBack = {},
            onComplete = {}
        )
    }
}