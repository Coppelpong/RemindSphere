package org.umn.group03_remindsphere.data

import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.serializer.KotlinXSerializer // <-- Import ini
import kotlinx.serialization.json.Json

object SupabaseClient {
    val client = createSupabaseClient(
        supabaseUrl = "https://ezhqodqbfglqrugnlzej.supabase.co",
        supabaseKey = "sb_publishable_5E4drt2E-EM5So0GPV7AnA_hDMq_au_"
    ) {
        install(Postgrest)

        // Bungkus Json dengan KotlinXSerializer
        defaultSerializer = KotlinXSerializer(Json {
            ignoreUnknownKeys = true
        })
    }
}