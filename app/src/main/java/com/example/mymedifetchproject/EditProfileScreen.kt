package com.example.mymedifetchproject.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mymedifetchproject.data.AuthViewModel
import com.example.mymedifetchproject.ui.theme.MyMedifetchProjectTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    authViewModel: AuthViewModel = viewModel(),
    isDarkMode: Boolean,
    onBack: () -> Unit
) {
    val profile by authViewModel.userProfile
    val userRole = profile?.role?.lowercase() ?: "patient" // Default to patient safety

    // Form States
    var fullName by remember(profile) { mutableStateOf(profile?.full_name ?: "") }
    var phoneNumber by remember(profile) { mutableStateOf(profile?.phone ?: "") }
    var specialty by remember(profile) { mutableStateOf(profile?.specialty ?: "") }
    var isSaving by remember { mutableStateOf(false) }

    // Change Detection
    val hasChanged = fullName != (profile?.full_name ?: "") ||
            phoneNumber != (profile?.phone ?: "") ||
            (userRole != "patient" && specialty != (profile?.specialty ?: ""))

    // Theme Palette
    val bgColor = if (isDarkMode) Color.Black else Color(0xFFF5F9FF)
    val primaryText = if (isDarkMode) Color.White else Color.Black
    val secondaryText = if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray
    val accentBlue = if (isDarkMode) Color(0xFF64B5F6) else Color(0xFF0D47A1)
    val buttonBgColor = if (hasChanged) accentBlue else secondaryText.copy(alpha = 0.4f)

    Scaffold(
        containerColor = bgColor,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (userRole == "provider") "Edit Facility Profile" else "Edit Profile",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = accentBlue)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = bgColor, titleContentColor = primaryText)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor)
                .padding(padding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Instruction Text
            Text(
                text = when (userRole) {
                    "provider" -> "Update your facility details and specialty so patients can find you."
                    "labtech" -> "Update your personal info and lab specialty to keep records current."
                    else -> "Keep your contact information updated so health providers can reach you."
                },
                color = secondaryText,
                fontSize = 14.sp,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(32.dp))

            // --- NAME FIELD ---
            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text(if (userRole == "provider") "Facility / Clinic Name" else "Full Name") },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = {
                    Icon(
                        imageVector = if (userRole == "provider") Icons.Default.Business else Icons.Default.Badge,
                        contentDescription = null,
                        tint = accentBlue
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentBlue,
                    unfocusedBorderColor = secondaryText.copy(alpha = 0.5f),
                    focusedTextColor = primaryText,
                    unfocusedTextColor = primaryText,
                )
            )

            Spacer(modifier = Modifier.height(20.dp))

            // --- SPECIALTY FIELD (HIDDEN FOR PATIENTS) ---
            if (userRole != "patient") {
                OutlinedTextField(
                    value = specialty,
                    onValueChange = { specialty = it },
                    label = {
                        Text(if (userRole == "labtech") "Laboratory Specialty" else "Clinical Specialty")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Default.Work, contentDescription = null, tint = accentBlue) },
                    placeholder = { Text("e.g. Cardiology, Hematology, etc.") },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentBlue,
                        unfocusedBorderColor = secondaryText.copy(alpha = 0.5f),
                        focusedTextColor = primaryText,
                        unfocusedTextColor = primaryText,
                    )
                )
                Spacer(modifier = Modifier.height(20.dp))
            }

            // --- PHONE NUMBER FIELD ---
            OutlinedTextField(
                value = phoneNumber,
                onValueChange = { phoneNumber = it },
                label = { Text("Contact Phone Number") },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = accentBlue) },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentBlue,
                    unfocusedBorderColor = secondaryText.copy(alpha = 0.5f),
                    focusedTextColor = primaryText,
                    unfocusedTextColor = primaryText,
                )
            )

            Spacer(modifier = Modifier.height(40.dp))

            // --- SAVE ACTION BUTTON ---
            Button(
                onClick = {
                    isSaving = true
                    // Pass specialty (it will be empty string for patients, which is fine)
                    authViewModel.saveProfile(fullName, phoneNumber, specialty) { success ->
                        isSaving = false
                        if (success) onBack()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = buttonBgColor,
                    disabledContainerColor = secondaryText.copy(alpha = 0.2f)
                ),
                enabled = !isSaving && hasChanged && fullName.isNotBlank()
            ) {
                if (isSaving) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Save, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = if (hasChanged) "SAVE CHANGES" else "NO CHANGES",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Color.White
                    )
                }
            }
        }
    }
}

// --- DUAL MODE PREVIEWS ---

@Preview(showBackground = true)
@Composable
fun EditProfileLightPreview() {
    MyMedifetchProjectTheme(darkTheme = false) {
        EditProfileScreen(isDarkMode = false, onBack = {})
    }
}

@Preview(showBackground = true)
@Composable
fun EditProfileDarkPreview() {
    MyMedifetchProjectTheme(darkTheme = true) {
        EditProfileScreen(isDarkMode = true, onBack = {})
    }
}