package com.example.pulsoappmovil.data

import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import com.example.pulsoappmovil.MainActivity
import com.example.pulsoappmovil.data.remote.ApiClient
import com.example.pulsoappmovil.data.remote.MeasurementDto
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDate

class WearableDataListenerService : WearableListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    companion object {
        @Volatile
        private var lastBackendUploadMs: Long = 0L

        @Volatile
        private var lastUploadedBpm: Int? = null
    }

    private fun getActiveUserEmail(): String {
        for (prefName in listOf("pulso_prefs", "PulsoPrefs", "user_prefs")) {
            val prefs = getSharedPreferences(prefName, MODE_PRIVATE)
            val found = prefs.getString("user_email", null)
                ?: prefs.getString("email", null)
                ?: prefs.getString("correo", null)
            if (!found.isNullOrBlank()) return found.lowercase().trim()
        }
        return "admin@pulso.com"
    }

    override fun onMessageReceived(messageEvent: MessageEvent) {
        super.onMessageReceived(messageEvent)
        handlePayload(messageEvent.path, String(messageEvent.data, Charsets.UTF_8))
    }

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        super.onDataChanged(dataEvents)
        for (event in dataEvents) {
            if (event.type == DataEvent.TYPE_CHANGED) {
                try {
                    val dataItem = event.dataItem
                    val path = dataItem.uri.path ?: ""
                    val dataMap = DataMapItem.fromDataItem(dataItem).dataMap
                    val payloadStr = dataMap.getString("payload") ?: ""
                    if (payloadStr.isNotBlank()) {
                        handlePayload(path, payloadStr)
                    } else if (path.contains("ultimo_medicamento_tomado")) {
                        val medId = dataMap.getString("medicamento_id") ?: dataMap.getString("id") ?: ""
                        val hora = dataMap.getString("hora") ?: "08:00"
                        if (medId.isNotBlank()) {
                            val jsonObj = JSONObject().apply {
                                put("medicamento_id", medId)
                                put("hora", hora)
                                put("fecha", LocalDate.now().toString())
                            }
                            handlePayload(path, jsonObj.toString())
                        }
                    }
                } catch (_: Exception) {}
            }
        }
    }

    private fun handlePayload(path: String, payloadStr: String) {
        val email = getActiveUserEmail()
        val baseUrl = "https://backendpulso.onrender.com/api"

        scope.launch {
            try {
                when {
                    path.contains("telemetria") -> {
                        WatchSyncHelper.updateTelemetry(applicationContext, payloadStr)
                        sendBroadcast(Intent("com.example.pulso.WATCH_TELEMETRY_UPDATED").apply {
                            setPackage(packageName)
                        })

                        val json = JSONObject(payloadStr)
                        val bpm = json.optInt("bpm", -1).takeIf { it > 0 }
                        val spo2 = json.optInt("spo2", -1).takeIf { it > 0 }
                        val pasos = json.optInt("pasos", -1).takeIf { it > 0 }

                        val now = System.currentTimeMillis()
                        val bpmDiff = if (bpm != null && lastUploadedBpm != null) kotlin.math.abs(bpm - lastUploadedBpm!!) else 999
                        val isCritical = (bpm != null && (bpm > 120 || bpm < 45)) || (spo2 != null && spo2 < 92)

                        if ((now - lastBackendUploadMs >= 15_000L) || bpmDiff >= 8 || isCritical) {
                            lastBackendUploadMs = now
                            if (bpm != null) lastUploadedBpm = bpm

                            sendHttpJson("POST", "$baseUrl/smartwatch/telemetria", payloadStr, email, "telemetria")

                            try {
                                val apiService = ApiClient.createService(applicationContext)
                                val nowStr = Instant.now().toString()

                                if (bpm != null) {
                                    apiService.createMedicion(
                                        MeasurementDto(
                                            id = null,
                                            tipo_medicion = "frecuencia_cardiaca",
                                            valor = bpm.toDouble(),
                                            unidad = "BPM",
                                            notas = "Lectura automática Galaxy Watch",
                                            fecha_hora = nowStr
                                        )
                                    )
                                }

                                if (spo2 != null) {
                                    apiService.createMedicion(
                                        MeasurementDto(
                                            id = null,
                                            tipo_medicion = "oxigeno_sangre",
                                            valor = spo2.toDouble(),
                                            unidad = "%",
                                            notas = "Lectura automática Galaxy Watch",
                                            fecha_hora = nowStr
                                        )
                                    )
                                }

                                if (pasos != null) {
                                    apiService.createMedicion(
                                        MeasurementDto(
                                            id = null,
                                            tipo_medicion = "pasos",
                                            valor = pasos.toDouble(),
                                            unidad = "pasos",
                                            notas = "Lectura automática Galaxy Watch",
                                            fecha_hora = nowStr
                                        )
                                    )
                                }
                            } catch (_: Exception) {}
                        }
                    }

                    path.contains("emergencia") -> {
                        try {
                            val json = JSONObject(payloadStr)
                            val tipoEvento = json.optString("tipo_evento", "SOS_MANUAL")
                            val bpm = json.optInt("bpm", 0).takeIf { it > 0 }
                            val titulo = if (tipoEvento.contains("CAIDA", ignoreCase = true)) "¡CAÍDA DETECTADA!" else "¡ALERTA SOS DEL SMARTWATCH!"
                            val descripcion = "Evento crítico reportado por el Galaxy Watch (BPM: ${bpm ?: "--"})"

                            WatchSyncHelper.triggerEmergency(applicationContext, tipoEvento, titulo, descripcion, bpm)
                        } catch (_: Exception) {
                            WatchSyncHelper.triggerEmergency(applicationContext, "SOS_MANUAL", "¡ALERTA SOS DEL SMARTWATCH!", "Evento crítico reportado por el Galaxy Watch", null)
                        }

                        sendHttpJson("POST", "$baseUrl/smartwatch/emergencia", payloadStr, email, "emergencia")

                        Handler(Looper.getMainLooper()).post {
                            Toast.makeText(applicationContext, "¡Alerta SOS recibida del Smartwatch!", Toast.LENGTH_LONG).show()
                        }

                        val intent = Intent(applicationContext, MainActivity::class.java).apply {
                            action = Intent.ACTION_VIEW
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                            putExtra("destino_modulo", "emergencia")
                        }
                        startActivity(intent)
                    }

                    path.contains("medicamento_tomado") || path.contains("ultimo_medicamento_tomado") -> {
                        val json = JSONObject(payloadStr)
                        val rawMedId = json.optString("medicamento_id", json.optString("medId", json.optString("id", ""))).trim()
                        val hora = json.optString("hora", "08:00").trim()
                        val fecha = json.optString("fecha", LocalDate.now().toString()).trim()

                        if (rawMedId.isNotBlank()) {
                            // Persistir inmediatamente en caché local diaria de tomas
                            WatchSyncHelper.saveTakenMedicationToday(applicationContext, rawMedId, hora, true)

                            // 1. Notificar al ViewModel y UI móvil al instante
                            WatchSyncHelper.emitMedicationTakenFromWatch(applicationContext, rawMedId, hora)
                            sendBroadcast(Intent("com.example.pulso.MEDICATION_TAKEN_FROM_WATCH").apply {
                                setPackage(packageName)
                                putExtra("medicamento_id", rawMedId)
                                putExtra("hora", hora)
                            })

                            Handler(Looper.getMainLooper()).post {
                                Toast.makeText(applicationContext, "Medicamento tomado desde reloj ($hora)", Toast.LENGTH_SHORT).show()
                            }

                            // 2. Extraer ID limpio (si viene como "<mongoId>-HH:mm", quitar solo el sufijo de hora)
                            val mongoId = if (rawMedId.contains(":") && rawMedId.contains("-")) {
                                rawMedId.substringBeforeLast("-")
                            } else {
                                rawMedId
                            }

                            val takeBody = JSONObject().apply {
                                put("medicamento_id", mongoId)
                                put("id", mongoId)
                                put("hora", hora)
                                put("tomado", true)
                                put("fecha", fecha)
                                put("origen", "Smartwatch")
                            }.toString()

                            // 3. Intentar registrar la toma en las rutas compatibles del backend Express/Render
                            val okPostTomar = sendHttpJson("POST", "$baseUrl/medicamentos/$mongoId/tomar", takeBody, email, "")
                            if (!okPostTomar) {
                                val okPutTomar = sendHttpJson("PUT", "$baseUrl/medicamentos/$mongoId/tomar", takeBody, email, "")
                                if (!okPutTomar) {
                                    val okPostRoot = sendHttpJson("POST", "$baseUrl/medicamentos/tomar", takeBody, email, "")
                                    if (!okPostRoot) {
                                        sendHttpJson("PUT", "$baseUrl/medicamentos/$mongoId", takeBody, email, "medicamento")
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("PULSO_WEAR", "Error procesando wearable payload: ${e.message}")
            }
        }
    }

    private fun sendHttpJson(
        method: String,
        urlString: String,
        jsonBody: String,
        email: String,
        payloadType: String = ""
    ): Boolean {
        return try {
            val url = URL(urlString)
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = method
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("x-user-email", email)
            conn.connectTimeout = 30000
            conn.readTimeout = 30000
            conn.doOutput = true

            OutputStreamWriter(conn.outputStream).use { writer ->
                writer.write(jsonBody)
                writer.flush()
            }

            val responseCode = conn.responseCode
            Log.d("PULSO_WEAR", "$method $urlString -> Response: $responseCode")
            val success = responseCode in 200..299
            if (!success && payloadType.isNotBlank()) {
                savePendingSync(payloadType, jsonBody)
            } else if (success) {
                clearPendingSync()
            }
            conn.disconnect()
            success
        } catch (e: Exception) {
            Log.e("PULSO_WEAR", "HTTP $method error: ${e.message}")
            if (payloadType.isNotBlank()) {
                savePendingSync(payloadType, jsonBody)
            }
            false
        }
    }

    private fun savePendingSync(type: String, body: String) {
        try {
            val prefs = getSharedPreferences("pulso_pending_sync", MODE_PRIVATE)
            prefs.edit().putString("pending_type", type).putString("pending_payload", body).apply()
        } catch (_: Exception) {}
    }

    private fun clearPendingSync() {
        try {
            val prefs = getSharedPreferences("pulso_pending_sync", MODE_PRIVATE)
            prefs.edit().clear().apply()
        } catch (_: Exception) {}
    }
}