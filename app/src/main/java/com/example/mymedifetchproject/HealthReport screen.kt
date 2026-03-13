package com.example.mymedifetchproject.patient

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MedicalInformation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymedifetchproject.data.AuthViewModel
import com.example.mymedifetchproject.data.UserProfile
import androidx.lifecycle.viewmodel.compose.viewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportSicknessScreen(
    authViewModel: AuthViewModel,
    targetProvider: UserProfile? = null,
    onBack: () -> Unit,
    onSubmitted: () -> Unit,
    isDarkMode: Boolean
) {
    // --- 1. THEME PALETTE ---
    val bgColor = if (isDarkMode) Color.Black else Color(0xFFF5F9FF)
    val primaryText = if (isDarkMode) Color.White else Color.Black
    val secondaryText = if (isDarkMode) Color(0xFFB0B0B0) else Color(0xFF424242)
    val accentBlue = if (isDarkMode) Color(0xFF64B5F6) else Color(0xFF0D47A1)
    val fieldBg = if (isDarkMode) Color(0xFF1A1A1A) else Color.White
    val dialogBg = if (isDarkMode) Color(0xFF1E1E1E) else Color.White

    // --- 2. STATE MANAGEMENT ---
    var symptomText by remember { mutableStateOf("") }
    val isSending by authViewModel.isLoading
    var showSuccessDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    // --- 3. SUCCESS DIALOG LOGIC ---
    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = { },
            containerColor = dialogBg,
            icon = {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = accentBlue,
                    modifier = Modifier.size(64.dp)
                )
            },
            title = {
                Text(
                    "Report Sent!",
                    fontWeight = FontWeight.Bold,
                    color = primaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                val providerName = targetProvider?.full_name ?: "your provider"
                Text(
                    "$providerName has received your report. Please keep an eye on your notifications for next steps.",
                    color = secondaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSuccessDialog = false
                        onSubmitted()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accentBlue),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Back to Dashboard", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Report Sickness", fontSize = 20.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = !isSending) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = bgColor,
                    titleContentColor = primaryText,
                    navigationIconContentColor = accentBlue
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor)
                .padding(padding)
                .padding(20.dp)
        ) {
            // --- SELECTED PROVIDER BADGE ---
            targetProvider?.let {
                Surface(
                    color = accentBlue.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.MedicalInformation,
                            contentDescription = null,
                            tint = accentBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Consulting: ${it.full_name}",
                            fontWeight = FontWeight.Bold,
                            color = accentBlue,
                            fontSize = 14.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            Text(
                text = "Describe how you feel",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = primaryText
            )
            Text(
                text = "Be as specific as possible about your symptoms.",
                color = secondaryText,
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            // --- TEXT AREA ---
            OutlinedTextField(
                value = symptomText,
                onValueChange = { symptomText = it },
                enabled = !isSending,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                placeholder = {
                    Text(
                        "Describe symptoms here...",
                        color = secondaryText.copy(alpha = 0.6f)
                    )
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentBlue,
                    unfocusedBorderColor = if (isDarkMode) Color(0xFF333333) else Color.LightGray,
                    unfocusedContainerColor = fieldBg,
                    focusedContainerColor = fieldBg,
                    unfocusedTextColor = primaryText,
                    focusedTextColor = primaryText
                )
            )

            Spacer(modifier = Modifier.height(32.dp))

            // --- SEND BUTTON ---
            Button(
                onClick = {
                    // ✅ FIXED: Using the ID from the UI and passing it to the ViewModel
                    val doctorId = targetProvider?.id ?: ""
                    if (doctorId.isNotEmpty() && symptomText.isNotBlank()) {
                        authViewModel.submitHealthReport(doctorId, symptomText) { success ->
                            if (success) {
                                showSuccessDialog = true
                            } else {
                                Toast.makeText(context, "Database Error. Try again.", Toast.LENGTH_LONG).show()
                            }
                        }
                    } else if (doctorId.isEmpty()) {
                        Toast.makeText(context, "No doctor selected.", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = symptomText.isNotBlank() && !isSending,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentBlue,
                    disabledContainerColor = accentBlue.copy(alpha = 0.4f)
                )
            ) {
                if (isSending) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Send to Provider", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = "Note: In case of emergency, please visit the nearest hospital immediately.",
                fontSize = 12.sp,
                color = secondaryText,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// --- 4. PREVIEWS ---

@Preview(showBackground = true, name = "Light Mode")
@Composable
fun ReportSicknessPreviewLight() {
    val dummyProvider = UserProfile(
        id = "123",
        full_name = "Dr. Sarah Jenkins",
        email = "sarah@medifetch.com",
        role = "doctor"
    )
    ReportSicknessScreen(
        authViewModel = viewModel(),
        targetProvider = dummyProvider,
        onBack = {},
        onSubmitted = {},
        isDarkMode = false
    )
}

@Preview(showBackground = true, name = "Dark Mode")
@Composable
fun ReportSicknessPreviewDark() {
    val dummyProvider = UserProfile(
        id = "123",
        full_name = "Dr. Sarah Jenkins",
        email = "sarah@medifetch.com",
        role = "doctor"
    )
    ReportSicknessScreen(
        authViewModel = viewModel(),
        targetProvider = dummyProvider,
        onBack = {},
        onSubmitted = {},
        isDarkMode = true
    )
}