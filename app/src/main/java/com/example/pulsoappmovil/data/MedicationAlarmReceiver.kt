package com.example.pulsoappmovil.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.pulsoappmovil.R
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

class MedicationAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val rawName = intent.getStringExtra("MED_NAME") ?: "Medicamento"
        val medName = NotificationHelper.cleanEmojis(rawName)
        val medDose = NotificationHelper.cleanEmojis(intent.getStringExtra("MED_DOSE") ?: "")
        val medNote = NotificationHelper.cleanEmojis(intent.getStringExtra("MED_NOTE") ?: "")
        val patientName = NotificationHelper.cleanEmojis(intent.getStringExtra("PATIENT_NAME") ?: "Paciente")
        val medTime = intent.getStringExtra("MED_TIME") ?: "08:00"

        try {
            val prefs = context.getSharedPreferences("pulso_prefs", Context.MODE_PRIVATE)
            val history = prefs.getStringSet("notified_keys_history", mutableSetOf())?.toMutableSet() ?: mutableSetOf()

            val cleanTime = medTime.trim()
            val timePart = cleanTime.split(" ").getOrNull(0) ?: "08:30"
            val isPm = cleanTime.uppercase().contains("PM")
            val parts = timePart.split(":")
            var h = parts.getOrNull(0)?.toIntOrNull() ?: 8
            val m = parts.getOrNull(1)?.toIntOrNull() ?: 30
            if (isPm && h < 12) h += 12
            if (!isPm && h == 12) h = 0
            val hora24h = String.format(Locale.getDefault(), "%02d:%02d", h, m)
            val fechaHoy = LocalDate.now().toString()

            val notifKey = "med_fired_${medName.lowercase().trim()}_${fechaHoy}_$hora24h"
            history.add(notifKey)
            prefs.edit().putStringSet("notified_keys_history", history).apply()
        } catch (_: Exception) {}

        val channelId = "pulso_medications_channel"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Recordatorios de Medicamentos - Pulso",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificaciones locales para la toma oportuna de fármacos"
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val pendingIntent = NotificationHelper.crearPendingIntentDestino(context, "medicamentos", medName)

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setColor(0xFF0D9488.toInt())
            .setContentTitle("Hora de medicamento: $medName")
            .setContentText("Paciente: $patientName · Dosis: $medDose ($medNote)")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Se llegó la hora programada para la toma de $medName ($medDose) para $patientName. Nota: $medNote")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        notificationManager.notify(medName.hashCode(), notification)
    }
}
