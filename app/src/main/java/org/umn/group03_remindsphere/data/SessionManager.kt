package org.umn.group03_remindsphere.data

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("RemindSpherePrefs", Context.MODE_PRIVATE)

    fun saveUser(userId: Long, username: String, email: String) {
        prefs.edit()
            .putLong("USER_ID", userId)
            .putString("USERNAME", username)
            .putString("EMAIL", email)
            .apply()
    }

    /**
     * Mengembalikan user ID yang login, atau null jika belum login.
     */
    fun getUserId(): Long? {
        val id = prefs.getLong("USER_ID", 0L)
        return if (id == 0L) null else id
    }

    fun getUsername(): String? = prefs.getString("USERNAME", null)
    fun getEmail(): String? = prefs.getString("EMAIL", null)

    fun isLoggedIn(): Boolean {
        return getUserId() != null && !getEmail().isNullOrBlank()
    }

    fun logout() {
        prefs.edit().clear().apply()
    }
}