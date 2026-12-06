package com.example.pulsoappmovil.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.pulsoappmovil.R
import com.example.pulsoappmovil.data.remote.ApiClient
import com.example.pulsoappmovil.data.remote.BackendNotificacionDto
import com.example.pulsoappmovil.ui.screens.MedicationItemData
import com.google.gson.Gson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

class PulsoSyncService : Service() {

    private val serviceJob = Job()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundNotification()
        startSyncLoop()
        return START_STICKY
    }

    private fun startForegroundNotification() {
        val channelId = "pulso_sync_channel"
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Sincronización en segundo plano - Pulso",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Manteniendo la app sincronizada con la web Pulso"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val pendingIntent = NotificationHelper.createNotificationPendingIntent(this, "citas")

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setColor(0xFF0D9488.toInt())
            .setContentTitle("Pulso activo — Sincronizando recordatorios")
            .setContentText("Conectado con el servidor web en tiempo real")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(false)
            .setContentIntent(pendingIntent)
            .build()

        startForeground(9999, notification)
    }

    private fun startSyncLoop() {
        serviceScope.launch {
            while (isActive) {
                try {
                    syncWithServer()
                } catch (_: Exception) {}
                delay(25000L) // cada 25 segundos
            }
        }
    }

    private suspend fun syncWithServer() {
        val prefs = getSharedPreferences("pulso_prefs", MODE_PRIVATE)
        val email = prefs.getString("user_email", "")?.trim()?.lowercase()
            ?.takeIf { it.isNotBlank() } ?: "ivan@pulso.com"

        val apiService = ApiClient.createService(this)

        // 1. Medicamentos
        val medsRes = apiService.getMedicamentos(email)
        if (medsRes.isSuccessful && medsRes.body()?.data != null) {
            val rawList = medsRes.body()!!.data!!
            val gson = Gson()
            val expandedList = mutableListOf<MedicationItemData>()
            rawList.forEach { bm ->
                val rawDays = bm.dias ?: emptyList()
                val normalizedDays = if (rawDays.isEmpty()) {
                    listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom")
                } else {
                    rawDays.map { normalizeDayToApp(it) }
                }
                val rawHours = when (val h = bm.horas) {
                    is List<*> -> h.mapNotNull { it?.toString() }
                    is String -> listOf(h)
                    else -> listOf("08:00")
                }.ifEmpty { listOf("08:00") }

                rawHours.forEach { rawTime ->
                    val timeFormatted = formatTimeDisplay(rawTime)
                    val hInt = rawTime.split(":").getOrNull(0)?.toIntOrNull() ?: 8
                    val period = when (hInt) {
                        in 5..11 -> "MAÑANA"
                        in 12..17 -> "TARDE"
                        else -> "NOCHE"
                    }
                    expandedList.add(
                        MedicationItemData(
                            id = "${bm.id ?: System.currentTimeMillis()}-$rawTime",
                            name = bm.nombre ?: "Medicamento",
                            dose = "${bm.dosis ?: ""} ${bm.unidad ?: "tableta(s)"}".trim(),
                            time = timeFormatted,
                            note = bm.instrucciones ?: "Sin notas",
                            period = period,
                            dayLabel = normalizedDays.firstOrNull() ?: "Lun",
                            dias = normalizedDays,
                            fechaInicio = null,
                            fechaFin = null,
                            isTaken = false
                        )
                    )
                }
            }
            prefs.edit().putString("medications_json", gson.toJson(expandedList)).apply()

            val patientName = prefs.getString("user_name", "Paciente") ?: "Paciente"
            expandedList.forEach { med ->
                MedicationAlarmScheduler.scheduleAlarm(this, med, patientName)
            }
        }

        // 2. Eventos / Citas
        val eventsRes = apiService.getEventos()
        if (eventsRes.isSuccessful && eventsRes.body()?.data != null) {
            val events = eventsRes.body()!!.data!!
            val gson = Gson()
            prefs.edit().putString("events_json", gson.toJson(events)).apply()
        }

        // 3. Notificaciones
        val notifRes = apiService.getNotificaciones(email)
        if (notifRes.isSuccessful) {
            val notifList = notifRes.body().orEmpty()
            val shownBgKey = "shown_bg_notifications"
            val deletedKey = "deleted_notification_ids"
            val shownSet = prefs.getStringSet(shownBgKey, mutableSetOf())?.toMutableSet() ?: mutableSetOf()
            val deletedSet = prefs.getStringSet(deletedKey, mutableSetOf()) ?: emptySet()

            notifList.forEach { notif ->
                val key = notif.id ?: notif.recordatorio_key ?: ""
                if (!notif.leida && key.isNotBlank() && !shownSet.contains(key) && !deletedSet.contains(key) && !deletedSet.contains(notif.id)) {
                    showHighPriorityNotification(this, notif)
                    shownSet.add(key)
                    if (notif.id != null) shownSet.add(notif.id)
                }
            }
            prefs.edit().putStringSet(shownBgKey, shownSet).apply()

            val gson = Gson()
            prefs.edit().putString("notifications_json", gson.toJson(notifList)).apply()
        }
    }

    private fun showHighPriorityNotification(context: Context, notif: BackendNotificacionDto) {
        val modulo = NotificationHelper.deduceModulo(notif.modulo, notif.titulo, notif.mensaje)
        val pendingIntent = NotificationHelper.createNotificationPendingIntent(context, modulo)

        val channelId = "pulso_backend_notif_channel"
        val notificationManager = context.getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Notificaciones Pulso",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alertas y recordatorios de la plataforma web Pulso"
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setColor(0xFF0D9488.toInt())
            .setContentTitle(notif.titulo)
            .setContentText(notif.mensaje ?: "Nueva notificación")
            .setStyle(NotificationCompat.BigTextStyle().bigText(notif.mensaje ?: ""))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        notificationManager.notify((notif.id ?: System.currentTimeMillis().toString()).hashCode(), notification)
    }

    private fun normalizeDayToApp(rawDay: String): String {
        val clean = rawDay.lowercase().trim()
            .replace("á", "a").replace("é", "e").replace("í", "i").replace("ó", "o").replace("ú", "u")
        return when {
            clean.contains("lunes") -> "Lun"
            clean.contains("martes") -> "Mar"
            clean.contains("miercoles") || clean.contains("miércoles") -> "Mié"
            clean.contains("jueves") -> "Jue"
            clean.contains("viernes") -> "Vie"
            clean.contains("sabado") || clean.contains("sábado") -> "Sáb"
            clean.contains("domingo") -> "Dom"
            else -> rawDay.take(3).replaceFirstChar { it.uppercase() }
        }
    }

    private fun formatTimeDisplay(rawTime: String): String {
        try {
            val clean = rawTime.trim()
            val parts = clean.split(":")
            val h = parts.getOrNull(0)?.toIntOrNull() ?: 8
            val m = parts.getOrNull(1)?.toIntOrNull() ?: 30
            val h12 = when {
                h == 0 -> 12
                h > 12 -> h - 12
                else -> h
            }
            val amPm = if (h >= 12) "PM" else "AM"
            return String.format(Locale.getDefault(), "%02d:%02d %s", h12, m, amPm)
        } catch (_: Exception) {
            return rawTime
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
    }
}
