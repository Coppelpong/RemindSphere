package org.umn.group03_remindsphere.viewmodel

import android.app.AlarmManager
import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.umn.group03_remindsphere.data.AlarmReceiver
import org.umn.group03_remindsphere.data.SessionManager
import org.umn.group03_remindsphere.data.SupabaseClient
import org.umn.group03_remindsphere.data.model.Reminder
import org.umn.group03_remindsphere.data.model.User

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionManager = SessionManager(application.applicationContext)
    private val prefs = application.getSharedPreferences("remindsphere_offline", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val reminders = mutableStateListOf<Reminder>()
    var isLoading by mutableStateOf(false)
        private set
    var isOffline by mutableStateOf(false)
        private set

    private val connectivityManager =
        application.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    init {
        loadLocalCache()
        observeNetworkChanges()
    }

    // ==================== OFFLINE STORAGE ====================

    private fun cacheKey(): String = "notes_cache_${sessionManager.getUserId() ?: 0L}"

    private fun loadLocalCache() {
        val cachedJson = prefs.getString(cacheKey(), null) ?: return
        try {
            val list = json.decodeFromString<List<Reminder>>(cachedJson)
            reminders.clear()
            reminders.addAll(list)
        } catch (_: Exception) { }
    }

    private fun saveLocalCache() {
        val encoded = json.encodeToString(reminders.toList())
        prefs.edit().putString(cacheKey(), encoded).apply()
    }

    // ==================== NETWORK MONITOR ====================

    private fun observeNetworkChanges() {
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        connectivityManager.registerNetworkCallback(request, object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                viewModelScope.launch {
                    isOffline = false
                    syncPendingAndRefresh()
                }
            }

            override fun onLost(network: Network) {
                isOffline = true
            }
        })

        val activeNetwork = connectivityManager.activeNetwork
        val caps = connectivityManager.getNetworkCapabilities(activeNetwork)
        isOffline = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) != true
    }

    // ==================== PENDING QUEUE ====================

    private fun enqueuePending(action: String, payload: String) {
        val existing = prefs.getStringSet("pending_ops", emptySet())?.toMutableSet() ?: mutableSetOf()
        existing.add("$action|$payload")
        prefs.edit().putStringSet("pending_ops", existing).apply()
    }

    private fun getPendingOps(): MutableSet<String> {
        return prefs.getStringSet("pending_ops", emptySet())?.toMutableSet() ?: mutableSetOf()
    }

    private fun clearPendingOps() {
        prefs.edit().remove("pending_ops").apply()
    }

    private fun syncPendingAndRefresh() {
        viewModelScope.launch {
            val ops = getPendingOps()
            if (ops.isNotEmpty()) {
                for (op in ops) {
                    val parts = op.split("|", limit = 2)
                    val action = parts.getOrNull(0) ?: continue
                    val payload = parts.getOrNull(1) ?: continue
                    try {
                        when (action) {
                            "INSERT" -> {
                                val note = json.decodeFromString<Reminder>(payload)
                                SupabaseClient.client.postgrest["notes"].insert(note)
                            }
                            "UPDATE_CONTENT" -> {
                                val arr = payload.split("::")
                                val id = arr[0].toLong()
                                val title = arr[1]
                                val desc = arr[2]
                                SupabaseClient.client.postgrest["notes"].update({
                                    set("title", title)
                                    set("description", desc)
                                }) { filter { eq("id", id) } }
                            }
                            "UPDATE_ALARM" -> {
                                val arr = payload.split("::")
                                val id = arr[0].toLong()
                                val alarmTime = arr[1]
                                SupabaseClient.client.postgrest["notes"].update({
                                    set("is_alarm_set", true)
                                    set("alarm_time", alarmTime)
                                }) { filter { eq("id", id) } }
                            }
                            "UPDATE_LOCATION" -> {
                                val arr = payload.split("::")
                                val id = arr[0].toLong()
                                val loc = arr[1]
                                val radius = arr[2].toInt()
                                SupabaseClient.client.postgrest["notes"].update({
                                    set("location_name", loc)
                                    set("radius_meters", radius)
                                }) { filter { eq("id", id) } }
                            }
                            "DELETE" -> {
                                val id = payload.toLong()
                                SupabaseClient.client.postgrest["notes"].delete {
                                    filter { eq("id", id) }
                                }
                            }
                        }
                    } catch (_: Exception) { }
                }
                clearPendingOps()
            }
            fetchNotes()
        }
    }

    // ==================== USER ID ====================

    private suspend fun getCurrentUserId(): Long? {
        val cachedId = sessionManager.getUserId()
        if (cachedId != null) return cachedId

        val currentEmail = sessionManager.getEmail() ?: return null
        val response = SupabaseClient.client.postgrest["users"]
            .select { filter { eq("email", currentEmail) } }
        val user = response.decodeList<User>().firstOrNull() ?: return null
        sessionManager.saveUser(user.id, user.username, user.email)
        return user.id
    }

    // ==================== FETCH NOTES ====================

    fun fetchNotes() {
        viewModelScope.launch {
            isLoading = true
            try {
                val userId = getCurrentUserId() ?: return@launch

                if (isOffline) {
                    loadLocalCache()
                    return@launch
                }

                val response = SupabaseClient.client.postgrest["notes"]
                    .select { filter { eq("user_id", userId) } }

                val notes = response.decodeList<Reminder>()
                reminders.clear()
                reminders.addAll(notes)
                saveLocalCache()
            } catch (e: Exception) {
                loadLocalCache()
            } finally {
                isLoading = false
            }
        }
    }

    // ==================== CRUD OPERATIONS ====================

    fun addNote(title: String, description: String) {
        viewModelScope.launch {
            val userId = getCurrentUserId() ?: return@launch
            val tempId = -System.currentTimeMillis()
            val newNote = Reminder(
                id = tempId,
                userId = userId,
                title = title,
                description = description
            )

            reminders.add(0, newNote)
            saveLocalCache()

            if (isOffline) {
                enqueuePending("INSERT", json.encodeToString(newNote))
            } else {
                try {
                    SupabaseClient.client.postgrest["notes"].insert(newNote)
                    fetchNotes()
                } catch (e: Exception) {
                    enqueuePending("INSERT", json.encodeToString(newNote))
                }
            }
        }
    }

    fun updateNoteContent(noteId: Long, newTitle: String, newDescription: String) {
        viewModelScope.launch {
            val idx = reminders.indexOfFirst { it.id == noteId }
            if (idx != -1) {
                reminders[idx] = reminders[idx].copy(
                    title = newTitle,
                    description = newDescription
                )
                saveLocalCache()
            }

            if (isOffline) {
                enqueuePending("UPDATE_CONTENT", "$noteId::$newTitle::$newDescription")
            } else {
                try {
                    val userId = getCurrentUserId() ?: return@launch
                    SupabaseClient.client.postgrest["notes"].update({
                        set("title", newTitle)
                        set("description", newDescription)
                    }) {
                        filter {
                            eq("id", noteId)
                            eq("user_id", userId)
                        }
                    }
                    fetchNotes()
                } catch (e: Exception) {
                    enqueuePending("UPDATE_CONTENT", "$noteId::$newTitle::$newDescription")
                }
            }
        }
    }

    fun updateNoteAlarm(noteId: Long, alarmTime: String) {
        viewModelScope.launch {
            val idx = reminders.indexOfFirst { it.id == noteId }
            if (idx != -1) {
                reminders[idx] = reminders[idx].copy(
                    isAlarmSet = true,
                    alarmTime = alarmTime
                )
                saveLocalCache()
            }

            if (isOffline) {
                enqueuePending("UPDATE_ALARM", "$noteId::$alarmTime")
            } else {
                try {
                    val userId = getCurrentUserId() ?: return@launch
                    SupabaseClient.client.postgrest["notes"].update({
                        set("is_alarm_set", true)
                        set("alarm_time", alarmTime)
                    }) {
                        filter {
                            eq("id", noteId)
                            eq("user_id", userId)
                        }
                    }
                    fetchNotes()
                } catch (e: Exception) {
                    enqueuePending("UPDATE_ALARM", "$noteId::$alarmTime")
                }
            }
        }
    }

    fun updateNoteLocation(noteId: Long, locationName: String, radius: Int) {
        viewModelScope.launch {
            val idx = reminders.indexOfFirst { it.id == noteId }
            if (idx != -1) {
                reminders[idx] = reminders[idx].copy(
                    locationName = locationName,
                    radiusMeters = radius
                )
                saveLocalCache()
            }

            if (isOffline) {
                enqueuePending("UPDATE_LOCATION", "$noteId::$locationName::$radius")
            } else {
                try {
                    val userId = getCurrentUserId() ?: return@launch
                    SupabaseClient.client.postgrest["notes"].update({
                        set("location_name", locationName)
                        set("radius_meters", radius)
                    }) {
                        filter {
                            eq("id", noteId)
                            eq("user_id", userId)
                        }
                    }
                    fetchNotes()
                } catch (e: Exception) {
                    enqueuePending("UPDATE_LOCATION", "$noteId::$locationName::$radius")
                }
            }
        }
    }

    fun deleteNote(noteId: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            val index = reminders.indexOfFirst { it.id == noteId }
            if (index != -1) {
                reminders.removeAt(index)
                saveLocalCache()
            }

            if (isOffline) {
                enqueuePending("DELETE", noteId.toString())
            } else {
                try {
                    val userId = getCurrentUserId() ?: return@launch
                    SupabaseClient.client.postgrest["notes"].delete {
                        filter {
                            eq("id", noteId)
                            eq("user_id", userId)
                        }
                    }
                    fetchNotes()
                } catch (e: Exception) {
                    enqueuePending("DELETE", noteId.toString())
                }
            }
            onDeleted()
        }
    }

    // ==================== ALARM SCHEDULING ====================

    fun setAlarm(context: Context, noteId: Long, noteTitle: String, timeInMillis: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("NOTE_TITLE", noteTitle)
            putExtra("NOTE_ID", noteId.toInt())
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            noteId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    timeInMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    timeInMillis,
                    pendingIntent
                )
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                timeInMillis,
                pendingIntent
            )
        }
    }

    // ==================== CLEAR DATA (LOGOUT) ====================

    fun clearData() {
        reminders.clear()
        val userId = sessionManager.getUserId() ?: 0L
        prefs.edit().remove("notes_cache_$userId").apply()
        prefs.edit().remove("pending_ops").apply()
    }
}