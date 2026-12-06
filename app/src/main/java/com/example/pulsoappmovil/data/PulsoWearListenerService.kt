package com.example.pulsoappmovil.data

import android.R
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.pulsoappmovil.data.remote.ApiClient
import com.example.pulsoappmovil.data.remote.EventDto
import com.example.pulsoappmovil.data.remote.MeasurementDto
import com.example.pulsoappmovil.ui.screens.ContactData
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Instant

class PulsoWearListenerService : WearableListenerService() {

    override fun onMessageReceived(messageEvent: MessageEvent) {
        super.onMessageReceived(messageEvent)

        val apiService by lazy { ApiClient.createService(this) }

        if (messageEvent.path == "/medicamento_tomado") {
            val medName = String(messageEvent.data, Charsets.UTF_8)
            Log.d("PulsoWearService", "Medicamento tomado confirmado desde reloj: $medName")
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    apiService.createEvento(
                        EventDto(
                            id = null,
                            titulo = "Toma de medicamento: $medName",
                            descripcion = "Medicamento marcado como tomado desde el smartwatch",
                            tipo = "toma_medicamento",
                            estado = "completado",
                            fecha = Instant.now().toString()
                        )
                    )
                } catch (_: Exception) {}
            }
        } else if (messageEvent.path == "/signos_vitales" || messageEvent.path == "/mediciones") {
            val dataStr = String(messageEvent.data, Charsets.UTF_8)
            Log.d("PulsoWearService", "Signos vitales recibidos desde reloj: $dataStr")
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    apiService.createMedicion(
                        MeasurementDto(
                            id = null,
                            tipo_medicion = "signos_vitales",
                            valor = 0.0,
                            unidad = "bpm/spo2",
                            notas = dataStr,
                            fecha_hora = Instant.now().toString()
                        )
                    )
                } catch (_: Exception) {}
            }
        } else if (messageEvent.path == "/emergencia") {
            Log.d("PulsoWearService", "¡Alerta SOS recibida desde Smartwatch!")

            val prefs = getSharedPreferences("pulso_prefs", MODE_PRIVATE)

            val patientJson = prefs.getString("patient_profile_json", "") ?: ""
            val patientProfile = try {
                if (patientJson.isNotBlank()) {
                    Gson().fromJson(patientJson, PatientProfile::class.java)
                } else PatientProfile()
            } catch (_: Exception) {
                PatientProfile()
            }

            val contactsJson = prefs.getString("contacts_json", "") ?: ""
            val contactsList: List<ContactData> = try {
                if (contactsJson.isNotBlank()) {
                    val type = object : TypeToken<List<ContactData>>() {}.type
                    Gson().fromJson(contactsJson, type)
                } else {
                    listOf(ContactData("1", "Servicios de Emergencia", "Emergencias", "911", isPrimary = false, isDefault = true))
                }
            } catch (_: Exception) {
                listOf(ContactData("1", "Servicios de Emergencia", "Emergencias", "911", isPrimary = false, isDefault = true))
            }

            // 1. Registrar alerta en el servidor con @POST("eventos") (tipo: "emergencia")
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    apiService.createEvento(
                        EventDto(
                            id = null,
                            titulo = "Alerta de Emergencia SOS",
                            descripcion = "Emergencia activada desde smartwatch para ${patientProfile.name}",
                            tipo = "emergencia",
                            estado = "activo",
                            fecha = Instant.now().toString()
                        )
                    )
                } catch (_: Exception) {}
            }

            // 2. Preparar intent de WhatsApp para el contacto principal con enlace de Google Maps
            val primaryContact = contactsList.firstOrNull { it.isPrimary } ?: contactsList.firstOrNull { !it.isDefault }
            val targetPhone = primaryContact?.phone ?: "5512345678"
            val rawDigits = targetPhone.filter { it.isDigit() }
            val formattedPhone = when {
                rawDigits.length == 10 -> "52$rawDigits"
                rawDigits.length == 12 && rawDigits.startsWith("52") -> rawDigits
                else -> rawDigits
            }

            val message = buildString {
                append("¡ALERTA DE EMERGENCIA PULSO! ${patientProfile.name} necesita asistencia médica inmediata. ")
                if (patientProfile.conditions.isNotBlank()) {
                    append("(Notas: ${patientProfile.conditions}).")
                }
            }

            val waUri = Uri.parse("https://wa.me/$formattedPhone?text=${Uri.encode(message)}")
            val waIntent = Intent(Intent.ACTION_VIEW, waUri).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }

            val pendingIntent = PendingIntent.getActivity(
                this,
                0,
                waIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // 3. Notificación interactiva urgente con botón de acción "Abrir WhatsApp"
            val channelId = "pulso_emergency_channel"
            val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

            val notification = NotificationCompat.Builder(this, channelId)
                .setSmallIcon(R.drawable.ic_dialog_alert)
                .setContentTitle("🚨 ¡EMERGENCIA SOS DESDE RELOJ!")
                .setContentText("${patientProfile.name} necesita ayuda urgente. Toca para abrir WhatsApp.")
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText("Se ha activado una alerta SOS desde el Smartwatch para ${patientProfile.name}. Toca para abrir WhatsApp y enviar la ubicación.")
                )
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .addAction(R.drawable.ic_menu_send, "Abrir WhatsApp", pendingIntent)
                .build()

            notificationManager.notify(911, notification)
        }
    }
}
