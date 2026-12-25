package org.umn.group03_remindsphere.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import org.umn.group03_remindsphere.R

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val noteTitle = intent.getStringExtra("NOTE_TITLE") ?: "Pengingat"
        val noteId = intent.getIntExtra("NOTE_ID", 0)

        // 1. Ambil suara dari SharedPreferences
        val prefs = context.getSharedPreferences("remindsphere_prefs", Context.MODE_PRIVATE)
        val soundUriString = prefs.getString("alarm_sound_uri", null)
        val soundUri: Uri = soundUriString?.let { Uri.parse(it) }
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)

        // 2. Cek izin notifikasi (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                playRingtone(context, soundUri)
                return
            }
        }

        // 3. Buat channel dengan suara kustom
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "remindsphere_alarm_channel"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notificationManager.deleteNotificationChannel(channelId)
            val channel = NotificationChannel(
                channelId,
                "RemindSphere Alarm",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                setSound(
                    soundUri,
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }
            notificationManager.createNotificationChannel(channel)
        }

        // 4. Mainkan suara alarm (simpan referensi Ringtone agar bisa di-stop)
        playRingtone(context, soundUri)

        // 5. PendingIntent untuk tombol "Matikan Alarm"
        val stopIntent = Intent(context, AlarmStopReceiver::class.java).apply {
            putExtra("NOTE_ID", noteId)
        }
        val stopPendingIntent = PendingIntent.getBroadcast(
            context,
            noteId + 1000, // requestCode unik, beda dari PendingIntent alarm
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // 6. Bangun notifikasi dengan tombol aksi
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Alarm: $noteTitle")
            .setContentText("Waktunya untuk: $noteTitle")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setSound(soundUri)
            .setOngoing(true) // tetap tampil sampai user menekan tombol
            .addAction(
                R.drawable.ic_launcher_foreground, // bisa ganti dengan ikon stop
                "Matikan Alarm",
                stopPendingIntent
            )
            .build()

        if (NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            NotificationManagerCompat.from(context).notify(noteId, notification)
        }
    }

    private fun playRingtone(context: Context, uri: Uri) {
        try {
            val ringtone = RingtoneManager.getRingtone(context, uri)
            AlarmStopReceiver.currentRingtone = ringtone
            ringtone.play()
        } catch (_: Exception) { }
    }
}