package com.example.mymedifetchproject.patient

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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mymedifetchproject.data.AuthViewModel
import com.example.mymedifetchproject.data.HealthReport
import com.example.mymedifetchproject.shared.Screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardPatientScreen(
    authViewModel: AuthViewModel = viewModel(),
    onNavigate: (String) -> Unit,
    isDarkMode: Boolean
) {
    // --- 0. DATA FETCHING ---
    LaunchedEffect(Unit) {
        authViewModel.fetchUserProfile()
        authViewModel.fetchLatestReport()
    }
    val profile by authViewModel.userProfile
    val currentUser = authViewModel.currentUser
    val latestReport by authViewModel.latestReport

    val displayName = profile?.full_name ?: "Valued Patient"
    val initials = displayName.split(" ")
        .mapNotNull { it.firstOrNull()?.toString() }
        .take(2)
        .joinToString("")
        .uppercase()

    // --- 1. DYNAMIC THEME ---
    val bgColor = if (isDarkMode) Color.Black else Color(0xFFF5F9FF)
    val cardBg = if (isDarkMode) Color(0xFF121212) else Color.White
    val primaryText = if (isDarkMode) Color.White else Color.Black
    val secondaryText = if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray
    val accentBlue = if (isDarkMode) Color(0xFF64B5F6) else Color(0xFF0D47A1)
    val accentTeal = Color(0xFF2C7B76)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        // --- 3. HEADER ---
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(45.dp).background(accentBlue, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(initials, color = Color.White, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(displayName, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = primaryText)
                Text("ID: ${currentUser?.uid?.take(8)?.uppercase() ?: "SYNCING"}", color = secondaryText, fontSize = 12.sp)
            }
            BadgedBox(badge = { Badge { Text("0") } }) {
                Icon(Icons.Filled.Notifications, contentDescription = null, tint = primaryText)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // --- 4. DYNAMIC ALERT SECTION WITH CLIPBOARD ---
        latestReport?.let { report ->
            if (report.status.lowercase() != "pending") {
                PatientAlertSection(report = report, isDarkMode = isDarkMode)
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // --- 5. STATS / SERVICES GRID ---
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                title = "Reports",
                count = "0",
                icon = Icons.Filled.Description,
                cardBg = cardBg,
                iconColor = accentBlue,
                primaryText = primaryText,
                secondaryText = secondaryText,
                isDarkMode = isDarkMode,
                modifier = Modifier.weight(1f)
            ) {
                onNavigate(Screen.PatientReports.route)
            }
            StatCard(
                title = "Personnel",
                count = "Find",
                icon = Icons.Filled.PersonSearch,
                cardBg = cardBg,
                iconColor = Color(0xFF66BB6A),
                primaryText = primaryText,
                secondaryText = secondaryText,
                isDarkMode = isDarkMode,
                modifier = Modifier.weight(1f)
            ) {
                onNavigate(Screen.FindDoctors.route)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // ✅ REPLACED: "Find Labs" is now "Recent Lab Records" history card
        StatCard(
            title = "Recent Lab Records",
            count = "History",
            icon = Icons.Filled.History,
            cardBg = cardBg,
            iconColor = Color(0xFF42A5F5),
            primaryText = primaryText,
            secondaryText = secondaryText,
            isDarkMode = isDarkMode,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Logic: Navigates to history instead of discovery
            onNavigate(Screen.PatientReports.route)
        }

        Spacer(modifier = Modifier.height(24.dp))

        // --- 6. ACTIVITY PROGRESS TRACKER ---
        Text("Active Medical Case Progress", fontWeight = FontWeight.Bold, color = primaryText, modifier = Modifier.padding(bottom = 8.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = cardBg),
            shape = RoundedCornerShape(16.dp),
            border = if (isDarkMode) BorderStroke(1.dp, Color(0xFF222222)) else null
        ) {
            if (latestReport != null) {
                ActivityProgressBar(status = latestReport!!.status, accentTeal = accentTeal)
            } else {
                Column(
                    modifier = Modifier.padding(24.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.History, null, modifier = Modifier.size(40.dp), tint = Color.LightGray)
                    Spacer(Modifier.height(8.dp))
                    Text("No active medical cases", color = secondaryText, fontSize = 14.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(100.dp))
    }
}

// --- EMBEDDED COMPONENTS ---

@Composable
fun PatientAlertSection(report: HealthReport, isDarkMode: Boolean) {
    val status = report.status.lowercase()
    val clipboardManager = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current

    val isLab = status.contains("lab")
    val alertTitle = if (isLab) "URGENT: Go to Labs" else "New Medical Advice"
    val alertColor = if (isLab) Color(0xFFFF5252) else Color(0xFF4CAF50)
    val icon = if (isLab) Icons.Default.Science else Icons.Default.CheckCircle

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = alertColor.copy(alpha = 0.1f)),
        border = BorderStroke(1.dp, alertColor),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = alertColor, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(12.dp))
                Text(alertTitle, fontWeight = FontWeight.ExtraBold, color = alertColor, modifier = Modifier.weight(1f))

                // ✅ ADDED: Clipboard Copy Button
                IconButton(onClick = {
                    report.doctors_notes?.let {
                        clipboardManager.setText(AnnotatedString(it))
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                }) {
                    Icon(Icons.Default.ContentCopy, "Copy Advice", tint = alertColor, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(Modifier.height(4.dp))

            Text(
                text = report.doctors_notes ?: "Check your latest assessment for details.",
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = if (isDarkMode) Color.White else Color.Black,
                modifier = Modifier.padding(start = 40.dp)
            )
        }
    }
}

@Composable
fun ActivityProgressBar(status: String, accentTeal: Color) {
    val progress = when (status.lowercase()) {
        "pending" -> 0.25f
        "completed" -> 0.75f
        "lab_ordered" -> 1.0f
        else -> 0.1f
    }

    val statusText = when (status.lowercase()) {
        "pending" -> "Reviewing your symptoms..."
        "completed" -> "Advice received! Results ready."
        "lab_ordered" -> "Action required at Laboratory."
        else -> "Tracking progress..."
    }

    Column(modifier = Modifier.padding(16.dp)) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Process Status", fontSize = 12.sp, color = Color.Gray)
            Text("${(progress * 100).toInt()}%", fontWeight = FontWeight.Bold, color = accentTeal)
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = progress,
            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
            color = accentTeal,
            trackColor = Color.LightGray.copy(alpha = 0.3f)
        )
        Spacer(Modifier.height(8.dp))
        Text(statusText, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatCard(
    title: String,
    count: String,
    icon: ImageVector,
    cardBg: Color,
    iconColor: Color,
    primaryText: Color,
    secondaryText: Color,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = if (isDarkMode) BorderStroke(1.dp, Color(0xFF222222)) else null
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(modifier = Modifier.size(40.dp).background(iconColor.copy(alpha = 0.1f), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(24.dp))
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(title, color = secondaryText, fontSize = 14.sp)
            Text(count, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = primaryText)
        }
    }
}