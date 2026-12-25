package org.umn.group03_remindsphere.viewmodel

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import org.umn.group03_remindsphere.data.AlarmReceiver
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class SchedulerViewModel : ViewModel() {

    // State for the selected reminder mode
    var selectedMode by mutableStateOf("Hybrid Alert")
        private set

    // State for the selected date (format dd/MM/yyyy)
    var selectedDate by mutableStateOf("12/09/2024")
        private set

    // State untuk jam alarm (format HH:mm)
    var selectedTime by mutableStateOf("08:00")
        private set

    fun onModeSelected(mode: String) {
        selectedMode = mode
    }

    fun onDateSelected(date: String) {
        selectedDate = date
    }

    fun onTimeSelected(time: String) {
        selectedTime = time
    }

    /**
     * Menjadwalkan alarm ke sistem.
     * @param context konteks Activity/Composable
     * @param noteId ID unik untuk alarm (digunakan sebagai requestCode)
     * @param noteTitle judul pengingat
     */
    fun scheduleAlarm(
        context: Context,
        noteId: Int,
        noteTitle: String
    ) {
        val triggerTimeMillis = parseDateTimeToMillis(selectedDate, selectedTime)
        if (triggerTimeMillis <= System.currentTimeMillis()) {
            // Waktu sudah lewat, jangan jadwalkan
            return
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("NOTE_TITLE", noteTitle)
            putExtra("NOTE_ID", noteId)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            noteId, // requestCode unik per alarm
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Android 12+: cek izin exact alarm
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTimeMillis,
                    pendingIntent
                )
            } else {
                // Fallback: tetap dijadwalkan tapi tidak eksak
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTimeMillis,
                    pendingIntent
                )
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerTimeMillis,
                pendingIntent
            )
        }
    }

    /**
     * Membatalkan alarm berdasarkan noteId.
     */
    fun cancelAlarm(context: Context, noteId: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            noteId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    private fun parseDateTimeToMillis(date: String, time: String): Long {
        return try {
            val formatter = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
            val parsed = formatter.parse("$date $time")
            parsed?.time ?: System.currentTimeMillis()
        } catch (e: Exception) {
            // Fallback: sekarang + 1 menit
            Calendar.getInstance().apply {
                add(Calendar.MINUTE, 1)
            }.timeInMillis
        }
    }

    fun saveSchedule(
        context: Context,
        noteId: Int,
        noteTitle: String,
        onSuccess: () -> Unit
    ) {
        scheduleAlarm(context, noteId, noteTitle)
        onSuccess()
    }
}