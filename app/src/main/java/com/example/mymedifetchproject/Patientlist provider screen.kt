package com.example.mymedifetchproject.provider

import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import com.example.mymedifetchproject.data.AuthViewModel
import com.example.mymedifetchproject.ui.theme.MyMedifetchProjectTheme

data class ProviderPatient(
    val reportId: String = "",
    val patientId: String,
    val name: String,
    val phone: String = "",
    val lastUpdate: String,
    val status: String,
    val isUrgent: Boolean = false,
    val reportContent: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderPatientListScreen(
    viewModel: AuthViewModel?,
    isDarkMode: Boolean,
    onPatientClick: (String) -> Unit
) {
    val bgColor = if (isDarkMode) Color.Black else Color(0xFFF5F9FF)
    val cardBg = if (isDarkMode) Color(0xFF121212) else Color.White
    val primaryText = if (isDarkMode) Color.White else Color.Black
    val secondaryText = if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray
    val accentBlue = if (isDarkMode) Color(0xFF64B5F6) else Color(0xFF0D47A1)

    val incomingReports by viewModel?.incomingReports ?: remember { mutableStateOf(emptyList()) }
    val isSearching by viewModel?.isSearching ?: remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (viewModel != null) {
            Log.d("MediFetch_DIAG", "UI: Screen opened, calling fetchProviderInbox()")
            viewModel.fetchProviderInbox()
        }
    }

    val filteredPatients = incomingReports.filter {
        it.name.contains(searchQuery, ignoreCase = true) || it.patientId.contains(searchQuery, ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .padding(20.dp)
    ) {
        Text("Facility Patients", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = primaryText)
        Text("Manage active cases and reviews", color = secondaryText, fontSize = 14.sp)

        Spacer(modifier = Modifier.height(16.dp))

        ProviderActivityBar(reports = incomingReports, isDarkMode = isDarkMode)

        Spacer(modifier = Modifier.height(16.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Search ID or Name", fontSize = 14.sp, color = secondaryText) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = accentBlue) },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = cardBg,
                    focusedContainerColor = cardBg,
                    unfocusedBorderColor = if (isDarkMode) Color(0xFF222222) else Color.Transparent,
                    focusedBorderColor = accentBlue,
                    focusedTextColor = primaryText,
                    unfocusedTextColor = primaryText
                ),
                singleLine = true
            )
            Spacer(modifier = Modifier.width(12.dp))
            IconButton(
                onClick = {
                    viewModel?.fetchProviderInbox()
                },
                modifier = Modifier
                    .size(52.dp)
                    .background(cardBg, RoundedCornerShape(12.dp))
            ) {
                Icon(Icons.Default.FilterList, contentDescription = "Refresh", tint = accentBlue)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (isSearching) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = accentBlue)
            }
        } else {
            if (incomingReports.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No reports found.",
                        color = secondaryText,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredPatients) { patient ->
                        PatientListItem(
                            patient = patient,
                            isDarkMode = isDarkMode,
                            cardBg = cardBg,
                            primaryText = primaryText,
                            secondaryText = secondaryText,
                            accentBlue = accentBlue,
                            onClick = onPatientClick
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProviderActivityBar(reports: List<ProviderPatient>, isDarkMode: Boolean) {
    val pendingCount = reports.count { it.status.lowercase() == "pending" }
    val labCount = reports.count { it.status.lowercase() == "lab_ordered" }
    val completedCount = reports.count { it.status.lowercase() == "completed" }

    val containerBg = if (isDarkMode) Color(0xFF1E1E1E) else Color.White

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .background(containerBg, RoundedCornerShape(16.dp))
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ActivityItem(count = pendingCount, label = "New", color = Color(0xFFFF9800))
        Box(modifier = Modifier.width(1.dp).height(30.dp).background(Color.LightGray.copy(alpha = 0.3f)))
        ActivityItem(count = labCount, label = "Labs", color = Color(0xFF008080))
        Box(modifier = Modifier.width(1.dp).height(30.dp).background(Color.LightGray.copy(alpha = 0.3f)))
        ActivityItem(count = completedCount, label = "Done", color = Color(0xFF4CAF50))
    }
}

@Composable
fun ActivityItem(count: Int, label: String, color: Color) {
    // ✅ FIX: Changed to Alignment.CenterHorizontally specifically
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = count.toString(),
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            color = color
        )
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = Color.Gray
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientListItem(
    patient: ProviderPatient,
    isDarkMode: Boolean,
    cardBg: Color,
    primaryText: Color,
    secondaryText: Color,
    accentBlue: Color,
    onClick: (String) -> Unit
) {
    val statusColor = when (patient.status.lowercase()) {
        "pending" -> Color(0xFFFF9800)
        "completed" -> Color(0xFF4CAF50)
        "lab_ordered" -> Color(0xFF008080)
        else -> Color.Gray
    }

    val statusText = when (patient.status.lowercase()) {
        "pending" -> "New Case"
        "completed" -> "Advice Sent"
        "lab_ordered" -> "Lab Requested"
        else -> patient.status
    }

    Card(
        onClick = { onClick(patient.reportId) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        elevation = CardDefaults.cardElevation(if (isDarkMode) 0.dp else 1.dp),
        border = if (isDarkMode) BorderStroke(1.dp, Color(0xFF222222)) else null
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(45.dp)
                    .background(accentBlue.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                val initials = if (patient.name.isNotEmpty()) {
                    patient.name.split(" ").filter { it.isNotBlank() }.map { it.take(1) }.joinToString("")
                } else "PP"
                Text(text = initials, color = accentBlue, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(patient.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = primaryText)
                Text("Phone: ${patient.phone}", color = secondaryText, fontSize = 12.sp)
            }

            Column(horizontalAlignment = Alignment.End) {
                if (patient.isUrgent) {
                    Text("URGENT", color = Color(0xFFFF5252), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                }
                Text(
                    text = statusText.uppercase(),
                    color = if (patient.isUrgent) Color(0xFFFF5252) else statusColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(patient.lastUpdate, color = secondaryText.copy(alpha = 0.7f), fontSize = 10.sp)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ProviderPatientListLightPreview() {
    MyMedifetchProjectTheme(darkTheme = false) {
        ProviderPatientListScreen(viewModel = null, isDarkMode = false, onPatientClick = {})
    }
}