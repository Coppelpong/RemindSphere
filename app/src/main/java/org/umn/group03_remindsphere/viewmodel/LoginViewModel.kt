package org.umn.group03_remindsphere.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.launch
import org.umn.group03_remindsphere.data.SessionManager
import org.umn.group03_remindsphere.data.SupabaseClient
import org.umn.group03_remindsphere.data.model.User

class LoginViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionManager = SessionManager(application.applicationContext)

    // Properti yang dibaca/ditulis oleh LoginScreen
    var email by mutableStateOf("")
    var password by mutableStateOf("")

    var isLoading by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set

    fun login(onSuccess: () -> Unit) {
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            try {
                val response = SupabaseClient.client.postgrest["users"]
                    .select { filter { eq("email", email) } }

                val user = response.decodeList<User>().firstOrNull()

                if (user == null || user.password != password) {
                    errorMessage = "Email atau password salah"
                    isLoading = false
                    return@launch
                }

                // Simpan ID user yang benar dari database
                sessionManager.saveUser(
                    userId = user.id,
                    username = user.username,
                    email = user.email
                )

                onSuccess()

            } catch (e: Exception) {
                errorMessage = "Login gagal: ${e.message}"
                e.printStackTrace()
            } finally {
                isLoading = false
            }
        }
    }
}