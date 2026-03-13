package com.example.mymedifetchproject.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserProfile(
    val id: String,
    val full_name: String? = null,
    val email: String? = null,
    @SerialName("phone_number")
    val phone: String? = null,
    val role: String? = null,
    val user_type: String? = null,
    @SerialName("specialty")
    val specialty: String? = null,
    val is_online: Boolean = false
)

@Serializable
data class HealthReport(
    val id: String? = null,
    val patient_id: String,
    @SerialName("Provider_id")
    val doctor_id: String? = null,
    val symptoms: String,
    val status: String = "pending",
    val doctors_notes: String? = null,
    val created_at: String? = null
)

@Serializable
data class HealthReportWithProfile(
    @SerialName("id") val id: String,
    @SerialName("patient_id") val patientId: String,
    @SerialName("symptoms") val symptoms: String,
    @SerialName("status") val status: String,
    @SerialName("doctors_notes") val doctorsNotes: String? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("profiles") val profile: UserProfile
)

class AuthRepository(
    private val firebaseAuth: FirebaseAuth,
    private val supabase: SupabaseClient
) {

    suspend fun updateReportAssessment(reportId: String, notes: String, newStatus: String): Result<Unit> {
        return try {
            supabase.from("health_reports").update(
                update = {
                    set("doctors_notes", notes)
                    set("status", newStatus)
                }
            ) {
                filter { eq("id", reportId) }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitDoctorAssessment(
        reportId: String,
        notes: String,
        newStatus: String
    ): Result<Unit> {
        return try {
            supabase.from("health_reports").update(
                update = {
                    set("doctors_notes", notes)
                    set("status", newStatus)
                }
            ) {
                filter { eq("id", reportId) }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("MediFetch_DIAG", "Update Error: ${e.localizedMessage}")
            Result.failure(e)
        }
    }

    suspend fun getReportsForProvider(providerId: String): List<HealthReportWithProfile> {
        return try {
            Log.d("MediFetch_DIAG", "🚀 Fetching for Provider: $providerId")

            val response = supabase.from("health_reports").select(
                columns = Columns.raw("*, profiles(id, full_name, phone_number)")
            ) {
                filter {
                    eq("Provider_id", providerId)
                }
            }
            val reportsWithProfiles = response.decodeList<HealthReportWithProfile>()
            reportsWithProfiles
        } catch (e: Exception) {
            Log.e("MediFetch_DIAG", "❌ FETCH ERROR: ${e.localizedMessage}")
            emptyList()
        }
    }

    // ✅ FIXED: Using decodeList().firstOrNull() to bypass unresolved reference
    suspend fun getReportById(reportId: String): HealthReport? {
        return try {
            val result = supabase.from("health_reports").select {
                filter { eq("id", reportId) }
            }
            result.decodeList<HealthReport>().firstOrNull()
        } catch (e: Exception) {
            Log.e("MediFetch_DIAG", "Error fetching specific report: ${e.localizedMessage}")
            null
        }
    }

    suspend fun submitHealthReport(report: HealthReport): Result<Unit> {
        return try {
            supabase.from("health_reports").insert(report)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ✅ FIXED: Using decodeList().firstOrNull() to bypass unresolved reference
    suspend fun getLatestReportForPatient(patientId: String): HealthReport? {
        return try {
            val result = supabase.from("health_reports").select {
                filter { eq("patient_id", patientId) }
                order("created_at", order = Order.DESCENDING)
                limit(1)
            }
            result.decodeList<HealthReport>().firstOrNull()
        } catch (e: Exception) {
            null
        }
    }

    // ✅ FIXED: Using decodeList().firstOrNull() to bypass unresolved reference
    suspend fun getProfile(uid: String): UserProfile? {
        return try {
            val result = supabase.from("profiles").select {
                filter { eq("id", uid) }
            }
            result.decodeList<UserProfile>().firstOrNull()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getUserRole(): String? {
        val uid = firebaseAuth.currentUser?.uid ?: return null
        val profile = getProfile(uid)
        return profile?.user_type ?: profile?.role
    }

    suspend fun searchPatients(query: String): List<UserProfile> {
        return try {
            supabase.from("profiles").select {
                filter {
                    eq("user_type", "patient")
                    ilike("full_name", "%$query%")
                }
            }.decodeList<UserProfile>()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun updateProfile(
        uid: String,
        name: String,
        phone: String,
        specialty: String? = null
    ): Result<Unit> {
        return try {
            supabase.from("profiles").update(
                update = {
                    set("full_name", name)
                    set("phone_number", phone)
                    if (specialty != null) {
                        set("specialty", specialty)
                    }
                }
            ) {
                filter { eq("id", uid) }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateOnlineStatus(uid: String, status: Boolean): Result<Unit> {
        return try {
            supabase.from("profiles").update(
                update = {
                    set("is_online", status)
                }
            ) {
                filter { eq("id", uid) }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signInUser(email: String, pass: String): Result<Unit> {
        return try {
            firebaseAuth.signInWithEmailAndPassword(email, pass).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signUpUser(
        email: String,
        pass: String,
        name: String,
        phone: String,
        role: String,
        specialty: String = ""
    ): Result<Unit> {
        return try {
            val authResult = firebaseAuth.createUserWithEmailAndPassword(email, pass).await()
            val uid = authResult.user?.uid ?: throw Exception("Firebase UID not found")

            val profile = UserProfile(
                id = uid,
                full_name = name,
                email = email,
                phone = phone,
                role = role,
                user_type = role,
                specialty = specialty,
                is_online = false
            )

            supabase.from("profiles").upsert(profile)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun signOut() {
        firebaseAuth.signOut()
    }
}