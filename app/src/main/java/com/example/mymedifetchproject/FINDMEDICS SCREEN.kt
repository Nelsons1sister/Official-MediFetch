package com.example.mymedifetchproject.patient

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
fun FindMedicalScreen(
    authViewModel: AuthViewModel = viewModel(),
    onBack: () -> Unit,
    onConsult: (UserProfile) -> Unit,
    isDarkMode: Boolean
) {
    // 🎨 Theme Definitions
    val accentBlue = if (isDarkMode) Color(0xFF64B5F6) else Color(0xFF0D47A1)
    val bgColor = if (isDarkMode) Color.Black else Color(0xFFF5F9FF)
    val cardBg = if (isDarkMode) Color(0xFF121212) else Color.White
    val primaryText = if (isDarkMode) Color.White else Color.Black

    // 🧠 State Management
    val providers by authViewModel.availableUsers
    val isLoading by authViewModel.isLoading
    var searchQuery by remember { mutableStateOf("") }

    // 🛑 Selection State: Holds the data for the BottomSheet
    var selectedProviderForProfile by remember { mutableStateOf<UserProfile?>(null) }
    var showSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState()

    // 📡 Fetch Data on Load
    LaunchedEffect(Unit) {
        authViewModel.fetchAllMedicalPersonnel()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Find Personnel", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = bgColor,
                    titleContentColor = primaryText,
                    navigationIconContentColor = accentBlue
                )
            )
        },
        containerColor = bgColor
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            // 🔍 Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search name or specialty...", fontSize = 14.sp) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = Color.Gray) },
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentBlue,
                    unfocusedBorderColor = Color.Gray.copy(alpha = 0.2f),
                    focusedContainerColor = cardBg,
                    unfocusedContainerColor = cardBg,
                    unfocusedTextColor = primaryText,
                    focusedTextColor = primaryText
                )
            )

            Spacer(Modifier.height(24.dp))

            Text(
                text = "Available Personnel",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = primaryText
            )

            Spacer(Modifier.height(12.dp))

            // 📜 The List
            if (isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = accentBlue, strokeWidth = 3.dp)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 30.dp)
                ) {
                    val filteredList = providers.filter {
                        it.full_name?.contains(searchQuery, ignoreCase = true) == true ||
                                it.specialty?.contains(searchQuery, ignoreCase = true) == true
                    }.sortedByDescending { it.is_online }

                    items(filteredList) { provider ->
                        ProviderListCard(
                            provider = provider,
                            bgColor = cardBg,
                            accent = accentBlue,
                            primaryText = primaryText,
                            onConsult = {
                                // Instead of navigating, we trigger the "Verification Phase"
                                selectedProviderForProfile = provider
                                showSheet = true
                            }
                        )
                    }
                }
            }
        }

        // 🛡️ THE VERIFICATION BOTTOM SHEET
        if (showSheet && selectedProviderForProfile != null) {
            ModalBottomSheet(
                onDismissRequest = { showSheet = false },
                sheetState = sheetState,
                containerColor = cardBg,
                dragHandle = { BottomSheetDefaults.DragHandle() }
            ) {
                ProviderVerificationContent(
                    provider = selectedProviderForProfile!!,
                    accent = accentBlue,
                    primaryText = primaryText,
                    onConfirm = {
                        showSheet = false
                        authViewModel.setSelectedDoctor(selectedProviderForProfile)
                        onConsult(selectedProviderForProfile!!)
                    }
                )
            }
        }
    }
}

@Composable
fun ProviderVerificationContent(
    provider: UserProfile,
    accent: Color,
    primaryText: Color,
    onConfirm: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "PROFESSIONAL VERIFICATION",
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            color = accent,
            letterSpacing = 1.5.sp
        )

        Spacer(Modifier.height(24.dp))

        // Large Avatar
        Surface(
            modifier = Modifier.size(90.dp),
            shape = CircleShape,
            color = accent.copy(alpha = 0.1f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    (provider.full_name ?: "U").take(1).uppercase(),
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = provider.full_name ?: "Unknown Professional",
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            color = primaryText
        )

        // Specialty & Role Badges
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Badge(text = (provider.role ?: "Provider").uppercase(), color = Color(0xFF4CAF50))
            Badge(text = provider.specialty ?: "General", color = accent)
        }

        Spacer(Modifier.height(32.dp))

        // Details List
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            VerificationRow(Icons.Default.Info, "Full Specialty", provider.specialty ?: "Not Specified", primaryText)
            VerificationRow(Icons.Default.Email, "Official Email", provider.email ?: "Not Verified", primaryText)
            VerificationRow(Icons.Default.Phone, "Direct Contact", provider.phone ?: "Private", primaryText)
        }

        Spacer(Modifier.height(40.dp))

        // Final Action Handshake
        Button(
            onClick = onConfirm,
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = accent)
        ) {
            Text("PROCEED TO CONSULTATION", fontWeight = FontWeight.Black, fontSize = 14.sp)
        }
    }
}

@Composable
fun Badge(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.1f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            fontSize = 10.sp,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun VerificationRow(icon: ImageVector, label: String, value: String, textColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = Color.Gray, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(16.dp))
        Column {
            Text(label, fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
            Text(value, fontSize = 15.sp, color = textColor, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun ProviderListCard(
    provider: UserProfile,
    bgColor: Color,
    accent: Color,
    primaryText: Color,
    onConsult: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp) // Flat design looks cleaner with sheets
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar with Online Status
            Box {
                Surface(modifier = Modifier.size(52.dp), shape = CircleShape, color = accent.copy(alpha = 0.1f)) {
                    Box(contentAlignment = Alignment.Center) {
                        Text((provider.full_name ?: "U").take(1).uppercase(), fontWeight = FontWeight.Bold, color = accent)
                    }
                }
                if (provider.is_online) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .background(bgColor, CircleShape)
                            .padding(2.dp)
                            .align(Alignment.BottomEnd)
                    ) {
                        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF4CAF50), CircleShape))
                    }
                }
            }

            Spacer(Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(provider.full_name ?: "Unknown", fontWeight = FontWeight.Bold, color = primaryText)
                Text(
                    text = "${provider.role?.uppercase()} • ${provider.specialty}",
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }

            Button(
                onClick = onConsult,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent.copy(alpha = 0.1f), contentColor = accent),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Text("CONSULT", fontSize = 11.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

// --- PREVIEWS ---
@Preview(name = "Light Mode", showBackground = true)
@Composable
fun PreviewFindMedsLight() {
    MyMedifetchProjectTheme(darkTheme = false) {
        FindMedicalScreen(onBack = {}, onConsult = {}, isDarkMode = false)
    }
}

@Preview(name = "Dark Mode", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
fun PreviewFindMedsDark() {
    MyMedifetchProjectTheme(darkTheme = true) {
        FindMedicalScreen(onBack = {}, onConsult = {}, isDarkMode = true)
    }
}