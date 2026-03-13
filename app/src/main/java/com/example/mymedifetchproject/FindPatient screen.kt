package com.example.mymedifetchproject.provider

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mymedifetchproject.data.AuthViewModel
import com.example.mymedifetchproject.data.UserProfile
import com.example.mymedifetchproject.ui.theme.MyMedifetchProjectTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalFindPatientScreen(
    authViewModel: AuthViewModel = viewModel(),
    isDarkMode: Boolean,
    onBack: () -> Unit,
    onPatientSelected: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    // Theme Colors
    val bgColor = if (isDarkMode) Color.Black else Color(0xFFF5F9FF)
    val cardColor = if (isDarkMode) Color(0xFF1A1A1A) else Color.White
    val accentBlue = if (isDarkMode) Color(0xFF64B5F6) else Color(0xFF0D47A1)
    val textColor = if (isDarkMode) Color.White else Color.Black
    val secondaryText = if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray

    // Observe Live Search States from ViewModel
    val searchResults by authViewModel.searchResults
    val isSearching by authViewModel.isSearching

    // Initial Dummy Data for when search is empty
    // ✅ FIXED: Changed 'phone_number' to 'phone' to match UserProfile variable name
    val dummyPatients = listOf(
        UserProfile(id = "dummy1", full_name = "Alice Thompson", phone = "08011112222"),
        UserProfile(id = "dummy2", full_name = "Bob Richards", phone = "09033334444")
    )

    // Determine what to show: Search results or recent/dummy data
    val displayList = if (searchQuery.isEmpty()) dummyPatients else searchResults

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Find Patient", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text("Search hospital directory", fontSize = 12.sp, color = secondaryText)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = accentBlue)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = bgColor)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor)
                .padding(padding)
                .padding(horizontal = 20.dp)
        ) {
            // --- SEARCH BAR SECTION ---
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    // Trigger Supabase search if text is not empty
                    if (it.isNotEmpty()) {
                        authViewModel.performPatientSearch(it)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                placeholder = { Text("Search by name or ID...", color = secondaryText) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = accentBlue) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", tint = secondaryText)
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentBlue,
                    unfocusedBorderColor = secondaryText.copy(alpha = 0.3f),
                    focusedContainerColor = cardColor,
                    unfocusedContainerColor = cardColor
                )
            )

            // --- RESULTS HEADER ---
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (searchQuery.isEmpty()) "Suggested Patients" else "Search Results (${displayList.size})",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = secondaryText
                )

                if (isSearching) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = accentBlue)
                }
            }

            // --- PATIENT LIST ---
            if (displayList.isEmpty() && !isSearching) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No patients found matching '$searchQuery'", color = secondaryText)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    items(displayList) { patient ->
                        PatientSearchCard(
                            patient = patient,
                            cardColor = cardColor,
                            textColor = textColor,
                            accentColor = accentBlue,
                            onClick = { onPatientSelected(patient.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PatientSearchCard(
    patient: UserProfile,
    cardColor: Color,
    textColor: Color,
    accentColor: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(0.5.dp, Color.Gray.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar Placeholder
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Person, contentDescription = null, tint = accentColor, modifier = Modifier.size(28.dp))
            }

            Spacer(Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = patient.full_name ?: "Unknown Patient",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = textColor
                )
                Text(
                    text = "ID: ${patient.id.take(8).uppercase()}",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }

            // Optional "View" Indicator
            Text(
                "SELECT",
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                color = accentColor,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

// --- PREVIEWS ---

@Preview(name = "Light Mode", showBackground = true, showSystemUi = true)
@Composable
fun FindPatientLightPreview() {
    MyMedifetchProjectTheme(darkTheme = false) {
        GlobalFindPatientScreen(
            isDarkMode = false,
            onBack = {},
            onPatientSelected = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true, showSystemUi = true)
@Composable
fun FindPatientDarkPreview() {
    MyMedifetchProjectTheme(darkTheme = true) {
        GlobalFindPatientScreen(
            isDarkMode = true,
            onBack = {},
            onPatientSelected = {}
        )
    }
}