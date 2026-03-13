package com.example.mymedifetchproject.data

import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime // ✅ Added to match your build.gradle
import io.github.jan.supabase.serializer.KotlinXSerializer
import kotlinx.serialization.json.Json

object SupabaseManager {
    val client = createSupabaseClient(
        supabaseUrl = "https://zlvuvekhrwzsheqmkevh.supabase.co",
        supabaseKey = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InpsdnV2ZWtocnd6c2hlcW1rZXZoIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjU0NDc3OTUsImV4cCI6MjA4MTAyMzc5NX0.tOeWsBrNHl9IKNhLqwAzzk2hmTQzvguIu78YBK9iLQU"
    ) {
        // ✅ Installs the modules required by your AuthRepository and ViewModel
        install(Auth)
        install(Postgrest)
        install(Realtime)

        // ✅ Recommended: Explicitly define the serializer to avoid JSON issues on your device
        defaultSerializer = KotlinXSerializer(Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        })
    }
}