package org.umn.group03_remindsphere.ui.screens.login

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.launch
import org.umn.group03_remindsphere.data.SessionManager
import org.umn.group03_remindsphere.data.SupabaseClient
import org.umn.group03_remindsphere.data.model.User
import org.umn.group03_remindsphere.ui.components.CustomTextField
import org.umn.group03_remindsphere.ui.components.PrimaryButton
import org.umn.group03_remindsphere.ui.theme.PrimaryPurple

@Composable
fun RegisterScreen(
    onRegisterSuccess: () -> Unit,
    onBackToLogin: () -> Unit
) {
    val context = LocalContext.current
    val sessionManager = remember { SessionManager(context) }
    val scope = rememberCoroutineScope()

    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("Create Account", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = PrimaryPurple)
        Text("Join RemindSphere today", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 24.dp))

        CustomTextField(
            value = username,
            onValueChange = { username = it },
            label = "Username"
        )
        Spacer(modifier = Modifier.height(12.dp))

        CustomTextField(
            value = email,
            onValueChange = { email = it },
            label = "Email",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
        )
        Spacer(modifier = Modifier.height(12.dp))

        CustomTextField(
            value = password,
            onValueChange = { password = it },
            label = "Password",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = PasswordVisualTransformation()
        )

        errorMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
        }

        Spacer(modifier = Modifier.height(24.dp))

        PrimaryButton(
            text = "Register",
            onClick = {
                if (username.isBlank() || email.isBlank() || password.isBlank()) {
                    errorMessage = "All fields are required!"
                } else {
                    scope.launch {
                        try {
                            val newUser = User(username = username, email = email, password = password)
                            val inserted = SupabaseClient.client.postgrest["users"]
                                .insert(newUser) {
                                    select()
                                }
                            val createdUser = inserted.decodeSingle<User>()

                            // Simpan ID hasil insert yang sebenarnya, bukan hardcode 1L
                            sessionManager.saveUser(
                                userId = createdUser.id,
                                username = createdUser.username,
                                email = createdUser.email
                            )

                            onRegisterSuccess()
                        } catch (e: Exception) {
                            errorMessage = "Registration failed: ${e.message}"
                        }
                    }
                }
            }
        )

        TextButton(onClick = onBackToLogin, modifier = Modifier.fillMaxWidth()) {
            Text("Already have an account? Login here", color = PrimaryPurple)
        }
    }
}