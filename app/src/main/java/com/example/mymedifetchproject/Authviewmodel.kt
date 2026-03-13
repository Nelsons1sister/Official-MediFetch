package com.example.mymedifetchproject.data

import android.util.Log
import android.util.Patterns
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymedifetchproject.provider.ProviderPatient
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.filter.*
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class AuthViewModel : ViewModel() {

    val repository = AuthRepository(
        firebaseAuth = FirebaseAuth.getInstance(),
        supabase = SupabaseManager.client
    )

    val currentUser: FirebaseUser? get() = FirebaseAuth.getInstance().currentUser

    // --- STATE MANAGEMENT ---
    private val _currentUserRole = mutableStateOf<String?>(null)
    val currentUserRole: State<String?> = _currentUserRole

    private val _userProfile = mutableStateOf<UserProfile?>(null)
    val userProfile: State<UserProfile?> = _userProfile

    private val _isLoading = mutableStateOf(false)
    val isLoading: State<Boolean> = _isLoading

    private val _errorMessage = mutableStateOf<String?>(null)
    val errorMessage: State<String?> = _errorMessage

    private val _fieldErrors = mutableStateOf<Map<String, String>>(emptyMap())
    val fieldErrors: State<Map<String, String>> = _fieldErrors

    // --- AVAILABILITY & SEARCH STATE ---
    private val _isOnline = mutableStateOf(false)
    val isOnline: State<Boolean> = _isOnline

    private val _availableUsers = mutableStateOf<List<UserProfile>>(emptyList())
    val availableUsers: State<List<UserProfile>> = _availableUsers

    private val _searchResults = mutableStateOf<List<UserProfile>>(emptyList())
    val searchResults: State<List<UserProfile>> = _searchResults

    private val _isSearching = mutableStateOf(false)
    val isSearching: State<Boolean> = _isSearching

    // ✅ Inbox state for the Provider Section
    private val _incomingReports = mutableStateOf<List<ProviderPatient>>(emptyList())
    val incomingReports: State<List<ProviderPatient>> = _incomingReports

    // ✅ Latest report for Patient Dashboard Action Card - Updated to HealthReport
    var latestReport = mutableStateOf<HealthReport?>(null)
        private set

    // ✅ Selected Doctor State for the "Handshake"
    private val _selectedDoctor = mutableStateOf<UserProfile?>(null)
    val selectedDoctor: State<UserProfile?> = _selectedDoctor

    private var searchJob: Job? = null

    // --- HELPERS ---
    fun clearError() {
        _errorMessage.value = null
        _fieldErrors.value = emptyMap()
        _isLoading.value = false
    }

    // ✅ UPDATED: Fetch logic using HealthReport to capture doctor's notes
    fun fetchLatestReport() {
        val userId = currentUser?.uid ?: return
        Log.d("MediFetch_Debug", "Fetching latest report for: $userId")

        viewModelScope.launch {
            try {
                val response = SupabaseManager.client.from("health_reports")
                    .select {
                        filter { eq("patient_id", userId) }
                        order(column = "created_at", order = Order.DESCENDING)
                        limit(count = 1)
                    }

                // Decode as HealthReport to ensure doctors_notes are captured
                val reportsList = response.decodeList<HealthReport>()

                if (reportsList.isNotEmpty()) {
                    latestReport.value = reportsList.first()
                    Log.d("MediFetch_Debug", "Success! Found report for dashboard. Status: ${latestReport.value?.status}")
                } else {
                    Log.d("MediFetch_Debug", "No reports found for this user.")
                    latestReport.value = null
                }
            } catch (e: Exception) {
                Log.e("MediFetch_Debug", "Fetch Error: ${e.localizedMessage}")
                latestReport.value = null
            }
        }
    }

    // ✅ EMBEDDED: Match 'saveProfile' from the UI Screen with specialty logic
    fun saveProfile(name: String, phone: String, specialty: String?, onResult: (Boolean) -> Unit) {
        val uid = currentUser?.uid ?: return
        _isLoading.value = true

        viewModelScope.launch {
            try {
                val finalSpecialty = if (specialty.isNullOrBlank()) {
                    _userProfile.value?.specialty
                } else {
                    specialty
                }

                val result = repository.updateProfile(uid, name, phone, finalSpecialty)

                if (result.isSuccess) {
                    fetchUserProfile()
                    onResult(true)
                } else {
                    onResult(false)
                }
            } catch (e: Exception) {
                onResult(false)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun setSelectedDoctor(doctor: UserProfile?) {
        _selectedDoctor.value = doctor
    }

    fun clearFieldError(field: String) {
        val current = _fieldErrors.value.toMutableMap()
        current.remove(field)
        _fieldErrors.value = current
    }

    private fun validateInputs(
        email: String? = null,
        pass: String? = null,
        name: String? = null,
        phone: String? = null,
        specialty: String? = null,
        isProvider: Boolean = false
    ): Boolean {
        val errors = mutableMapOf<String, String>()

        email?.let {
            if (it.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(it).matches()) {
                errors["email"] = "Please enter a valid email address"
            }
        }
        pass?.let {
            if (it.length < 6) {
                errors["password"] = "Password must be at least 6 characters"
            }
        }
        name?.let {
            if (it.trim().length < 3) {
                errors["name"] = "Name must be at least 3 characters"
            }
        }
        phone?.let {
            if (it.length < 10) {
                errors["phone"] = "Enter a valid 10-digit phone number"
            }
        }

        if (isProvider && specialty.isNullOrBlank()) {
            errors["specialty"] = "Please select or enter your specialty"
        }

        _fieldErrors.value = errors
        return errors.isEmpty()
    }

    // --- AVAILABILITY & SEARCH LOGIC ---

    fun performPatientSearch(query: String) {
        searchJob?.cancel()
        if (query.isBlank()) {
            _searchResults.value = emptyList()
            _isSearching.value = false
            return
        }
        searchJob = viewModelScope.launch {
            _isSearching.value = true
            delay(500)
            try {
                val results = repository.searchPatients(query)
                _searchResults.value = results
            } catch (e: Exception) {
                Log.e("MediFetch", "Search failed: ${e.message}")
                _searchResults.value = emptyList()
            } finally {
                _isSearching.value = false
            }
        }
    }

    fun updateAvailability(status: Boolean) {
        val uid = currentUser?.uid ?: return
        viewModelScope.launch {
            try {
                val result = repository.updateOnlineStatus(uid, status)
                if (result.isSuccess) {
                    _isOnline.value = status
                    _userProfile.value = _userProfile.value?.copy(is_online = status)
                }
            } catch (e: Exception) {
                _errorMessage.value = "Unable to update online status."
            }
        }
    }

    fun fetchProviderInbox() {
        val pId = currentUser?.uid ?: return

        viewModelScope.launch {
            _isSearching.value = true
            try {
                val reports = repository.getReportsForProvider(pId)

                if (reports.isEmpty()) {
                    _incomingReports.value = emptyList()
                } else {
                    _incomingReports.value = reports.map { item ->
                        ProviderPatient(
                            reportId = item.id,
                            patientId = item.patientId,
                            name = item.profile.full_name ?: "Unknown",
                            phone = item.profile.phone ?: "No Phone",
                            lastUpdate = item.createdAt.take(10),
                            status = item.status,
                            isUrgent = item.status.lowercase().contains("urgent") || item.status.lowercase() == "high",
                            reportContent = item.symptoms
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e("MediFetch_DIAG", "Crash during fetch: ${e.message}")
                _incomingReports.value = emptyList()
            } finally {
                _isSearching.value = false
            }
        }
    }

    fun submitDoctorAssessment(
        reportId: String,
        notes: String,
        isLabOrder: Boolean,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val status = if (isLabOrder) "lab_ordered" else "completed"
            _isLoading.value = true
            try {
                val result = repository.submitDoctorAssessment(reportId, notes, status)
                if (result.isSuccess) {
                    fetchProviderInbox()
                    onResult(true)
                } else {
                    onResult(false)
                }
            } catch (e: Exception) {
                Log.e("MediFetch", "Assessment submission failed: ${e.message}")
                onResult(false)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun fetchAllMedicalPersonnel() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val list = SupabaseManager.client.from("profiles")
                    .select {
                        filter { neq("role", "patient") }
                    }
                    .decodeList<UserProfile>()
                _availableUsers.value = list
            } catch (e: Exception) {
                Log.e("MediFetch", "Fetch failed: ${e.message}")
                _availableUsers.value = emptyList()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun fetchActiveUsers(targetRole: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val list = SupabaseManager.client.from("profiles")
                    .select {
                        filter { eq("role", targetRole) }
                    }
                    .decodeList<UserProfile>()
                _availableUsers.value = list
            } catch (e: Exception) {
                _availableUsers.value = emptyList()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun fetchUserProfile() {
        val uid = currentUser?.uid ?: return
        viewModelScope.launch {
            try {
                val profile = repository.getProfile(uid)
                _userProfile.value = profile
                if (profile != null) {
                    _currentUserRole.value = profile.user_type ?: profile.role
                    _isOnline.value = profile.is_online
                }
            } catch (e: Exception) {
                _errorMessage.value = "Unable to sync profile data."
            }
        }
    }

    suspend fun getPatientProfile(uid: String) = repository.getProfile(uid)
    suspend fun getLatestReport(uid: String) = repository.getLatestReportForPatient(uid)

    fun submitHealthReport(providerId: String, symptoms: String, onComplete: (Boolean) -> Unit) {
        val patientId = currentUser?.uid ?: return onComplete(false)

        viewModelScope.launch {
            _isLoading.value = true
            try {
                val reportData = mapOf(
                    "patient_id" to patientId,
                    "Provider_id" to providerId,
                    "symptoms" to symptoms,
                    "status" to "pending"
                )
                SupabaseManager.client.from("health_reports").insert(reportData)
                _isLoading.value = false
                onComplete(true)
            } catch (e: Exception) {
                _isLoading.value = false
                onComplete(false)
            }
        }
    }

    fun login(email: String, pass: String, expectedRole: String, onRoleFound: (String) -> Unit) {
        if (!validateInputs(email = email, pass = pass)) return
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.signInUser(email, pass)
            result.onSuccess {
                val role = repository.getUserRole()
                if (role != null && role.lowercase() == expectedRole.lowercase()) {
                    _currentUserRole.value = role
                    fetchUserProfile()
                    _isLoading.value = false
                    onRoleFound(role)
                } else {
                    repository.signOut()
                    _isLoading.value = false
                    _fieldErrors.value = mapOf("email" to "Role mismatch.")
                }
            }
            result.onFailure { _isLoading.value = false }
        }
    }

    fun signUp(email: String, pass: String, name: String, phone: String, role: String, specialty: String = "", onSuccess: () -> Unit) {
        val isProvider = role.equals("Doctor", ignoreCase = true) || role.equals("LabTech", ignoreCase = true)
        if (!validateInputs(email, pass, name, phone, specialty, isProvider = isProvider)) return
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.signUpUser(email, pass, name, phone, role, specialty)
            result.onSuccess {
                _currentUserRole.value = role
                fetchUserProfile()
                _isLoading.value = false
                onSuccess()
            }
            result.onFailure { _isLoading.value = false }
        }
    }

    fun sendPasswordReset(email: String, onResult: (Boolean, String?) -> Unit) {
        if (email.isBlank()) {
            onResult(false, "Please enter your email address")
            return
        }
        viewModelScope.launch {
            try {
                FirebaseAuth.getInstance().sendPasswordResetEmail(email)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            onResult(true, null)
                        } else {
                            onResult(false, task.exception?.localizedMessage ?: "Failed to send reset email")
                        }
                    }
            } catch (e: Exception) {
                onResult(false, e.localizedMessage)
            }
        }
    }

    fun logout(onLogoutComplete: () -> Unit = {}) {
        repository.signOut()
        _currentUserRole.value = null
        _userProfile.value = null
        _isLoading.value = false
        onLogoutComplete()
    }

    fun checkUserSession(onSessionFound: (String) -> Unit, onNoSession: () -> Unit) {
        val firebaseUser = currentUser
        if (firebaseUser != null) {
            viewModelScope.launch {
                _isLoading.value = true
                try {
                    val profile = repository.getProfile(firebaseUser.uid)
                    _userProfile.value = profile

                    if (profile != null) {
                        val role = profile.user_type ?: profile.role ?: "unknown"
                        _currentUserRole.value = role
                        onSessionFound(role)
                    } else {
                        onNoSession()
                    }
                } catch (e: Exception) {
                    onNoSession()
                } finally {
                    _isLoading.value = false
                }
            }
        } else {
            onNoSession()
        }
    }
}