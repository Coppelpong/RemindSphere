package org.umn.group03_remindsphere.data

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build

class AlarmStopReceiver : BroadcastReceiver() {

    companion object {
        // Simpan referensi Ringtone yang sedang bunyi agar bisa di-stop
        var currentRingtone: Ringtone? = null
    }

    override fun onReceive(context: Context, intent: Intent) {
        val noteId = intent.getIntExtra("NOTE_ID", 0)

        // 1. Hentikan suara alarm
        currentRingtone?.let {
            if (it.isPlaying) it.stop()
            currentRingtone = null
        }

        // Fallback: hentikan ringtone default jika referensi hilang
        try {
            RingtoneManager.getRingtone(
                context,
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ).stop()
        } catch (_: Exception) { }

        // 2. Hilangkan notifikasi
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(noteId)
    }
}