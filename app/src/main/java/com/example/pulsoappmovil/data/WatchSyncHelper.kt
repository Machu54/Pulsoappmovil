package com.example.pulsoappmovil.data

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.google.gson.Gson
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.util.Locale
import com.example.pulsoappmovil.ui.screens.MedicationItemData

object WatchBluetoothReporter {
    private val client = OkHttpClient()
    private const val BASE_URL = "https://backendpulso.onrender.com/api"

    suspend fun sincronizarEstadoDispositivo(
        context: Context,
        userEmail: String,
        bateriaPorcentaje: Int? = null
    ): Boolean {
        return try {
            val nodes = Wearable.getNodeClient(context).connectedNodes.await()
            // isNearby = true garantiza conexión física por Bluetooth (no nube/Wi-Fi)
            val nodoBluetooth = nodes.firstOrNull { it.isNearby } ?: nodes.firstOrNull()
            val conectado = nodoBluetooth != null
            val nombreDispositivo = nodoBluetooth?.displayName ?: "Galaxy Watch 6"

            val json = JSONObject().apply {
                put("user_email", userEmail.trim().lowercase())
                put("conectado", conectado)
                put("dispositivo", nombreDispositivo)
                if (bateriaPorcentaje != null && conectado) {
                    put("bateria", bateriaPorcentaje)
                }
            }

            val body = json.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder()
                .url("$BASE_URL/dispositivo/conexion")
                .addHeader("x-user-email", userEmail.trim().lowercase())
                .post(body)
                .build()

            client.newCall(request).execute().use { response ->
                response.isSuccessful && conectado
            }
        } catch (e: Exception) {
            false
        }
    }
}

data class WatchTelemetryData(
    val bpm: Int? = null,
    val spo2: Int? = null,
    val pasos: Int? = null,
    val bateria: Int? = null,
    val modeloReloj: String = "Galaxy Watch 6",
    val timestamp: Long = 0L
)

data class WatchEmergencyEvent(
    val id: String = System.currentTimeMillis().toString(),
    val tipoEvento: String,
    val titulo: String,
    val descripcion: String,
    val bpm: Int? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val atendida: Boolean = false
)

data class MedicationTakenEvent(
    val medicamentoId: String,
    val hora: String,
    val fecha: String,
    val timestamp: Long = System.currentTimeMillis()
)

object WatchSyncHelper {
    private val _watchTelemetryFlow = MutableStateFlow<WatchTelemetryData?>(null)
    val watchTelemetryFlow: StateFlow<WatchTelemetryData?> = _watchTelemetryFlow.asStateFlow()

    private val _activeEmergencyFlow = MutableStateFlow<WatchEmergencyEvent?>(null)
    val activeEmergencyFlow: StateFlow<WatchEmergencyEvent?> = _activeEmergencyFlow.asStateFlow()

    private val _medicationTakenEventFlow = MutableStateFlow<MedicationTakenEvent?>(null)
    val medicationTakenEventFlow: StateFlow<MedicationTakenEvent?> = _medicationTakenEventFlow.asStateFlow()

    private val _medicationTakenFlow = MutableSharedFlow<Pair<String, String>>(extraBufferCapacity = 5)
    val medicationTakenFlow: SharedFlow<Pair<String, String>> = _medicationTakenFlow.asSharedFlow()

    private val scope = CoroutineScope(Dispatchers.IO)
    private val gson = Gson()

    suspend fun sincronizarEstadoDispositivo(
        context: Context,
        userEmail: String,
        bateriaPorcentaje: Int? = null
    ): Boolean {
        return WatchBluetoothReporter.sincronizarEstadoDispositivo(context, userEmail, bateriaPorcentaje)
    }

    suspend fun verificarYReportarConexionWatch(context: Context, userEmail: String) {
        sincronizarEstadoDispositivo(context, userEmail)
    }

    fun saveTakenMedicationToday(context: Context, medId: String, hora: String, taken: Boolean = true) {
        try {
            val prefs = context.applicationContext.getSharedPreferences("pulso_taken_meds_cache", Context.MODE_PRIVATE)
            val todayStr = LocalDate.now().toString()
            val currentKey = "taken_$todayStr"

            val allEntries = prefs.all
            val editor = prefs.edit()
            allEntries.keys.forEach { k ->
                if (k.startsWith("taken_") && k != currentKey) {
                    editor.remove(k)
                }
            }

            val cleanId = normalizeMedicationId(medId)
            val cleanHora = extractTime24h(hora)
            val set = prefs.getStringSet(currentKey, mutableSetOf())?.toMutableSet() ?: mutableSetOf()

            val entries = listOf(
                "$cleanId|$cleanHora",
                "$cleanId|ANY",
                "${medId.trim()}|$cleanHora",
                "${medId.trim()}|ANY"
            )

            if (taken) {
                set.addAll(entries)
            } else {
                set.removeAll(entries.toSet())
            }
            editor.putStringSet(currentKey, set).apply()
        } catch (_: Exception) {}
    }

    fun isMedicationTakenToday(context: Context, medId: String, hora: String): Boolean {
        return try {
            val prefs = context.applicationContext.getSharedPreferences("pulso_taken_meds_cache", Context.MODE_PRIVATE)
            val todayStr = LocalDate.now().toString()
            val currentKey = "taken_$todayStr"
            val set = prefs.getStringSet(currentKey, emptySet()) ?: emptySet()

            val cleanId = normalizeMedicationId(medId)
            val cleanHora = extractTime24h(hora)

            val entrySpecific = "$cleanId|$cleanHora"
            val entryAny = "$cleanId|ANY"

            set.contains(entrySpecific) || set.contains(entryAny) || set.contains("${medId.trim()}|$cleanHora") || set.contains("${medId.trim()}|ANY")
        } catch (_: Exception) {
            false
        }
    }

    private fun normalizeMedicationId(rawId: String): String {
        val trimmed = rawId.trim()
        return if (trimmed.contains(":") && trimmed.contains("-")) {
            trimmed.substringBeforeLast("-")
        } else {
            trimmed
        }
    }

    fun emitMedicationTakenFromWatch(context: Context, medicamentoId: String, hora: String) {
        scope.launch {
            _medicationTakenFlow.emit(Pair(medicamentoId, hora))
        }
    }

    fun clearActiveEmergency(context: Context) {
        _activeEmergencyFlow.value = null
        try {
            val prefs = context.getSharedPreferences("pulso_watch_cache", Context.MODE_PRIVATE)
            prefs.edit().remove("active_emergency").apply()
        } catch (_: Exception) {}
    }

    fun triggerEmergency(context: Context, tipoEvento: String, titulo: String, descripcion: String, bpm: Int?) {
        val event = WatchEmergencyEvent(
            id = System.currentTimeMillis().toString(),
            tipoEvento = tipoEvento,
            titulo = titulo,
            descripcion = descripcion,
            bpm = bpm,
            timestamp = System.currentTimeMillis(),
            atendida = false
        )
        _activeEmergencyFlow.value = event

        try {
            val prefs = context.getSharedPreferences("pulso_watch_cache", Context.MODE_PRIVATE)
            prefs.edit().putString("active_emergency", gson.toJson(event)).apply()
        } catch (_: Exception) {}
    }

    fun loadCachedEmergency(context: Context) {
        try {
            val prefs = context.getSharedPreferences("pulso_watch_cache", Context.MODE_PRIVATE)
            val jsonStr = prefs.getString("active_emergency", null)
            if (jsonStr != null) {
                val event = gson.fromJson(jsonStr, WatchEmergencyEvent::class.java)
                if (event != null && !event.atendida) {
                    _activeEmergencyFlow.value = event
                }
            }
        } catch (_: Exception) {}
    }

    suspend fun readHealthConnectMetrics(context: Context): WatchTelemetryData? {
        return HealthConnectReader(context).readLatestMetrics()
    }

    suspend fun syncMedicationsToWatch(context: Context, medications: List<MedicationItemData>) {
        try {
            val jsonArray = JSONArray()
            val todayStr = LocalDate.now().toString()
            medications.forEach { med ->
                val obj = JSONObject().apply {
                    put("id", med.id)
                    put("nombre", med.name)
                    put("dosis", med.dose)
                    put("instrucciones", med.note)
                    put("hora", extractTime24h(med.time))
                    put("tomado", isMedicationTakenToday(context, med.id, extractTime24h(med.time)) || isMedicationTakenToday(med, todayStr))
                }
                jsonArray.put(obj)
            }
            val jsonStr = jsonArray.toString()
            val payload = jsonStr.toByteArray(Charsets.UTF_8)

            // 1. DataClient
            val request = PutDataMapRequest.create("/pulso/medicamentos_hoy").apply {
                dataMap.putString("payload", jsonStr)
                dataMap.putLong("timestamp", System.currentTimeMillis())
            }.asPutDataRequest().setUrgent()
            Wearable.getDataClient(context).putDataItem(request).await()

            // 2. MessageClient to all connected nodes
            val nodeClient = Wearable.getNodeClient(context)
            val messageClient = Wearable.getMessageClient(context)
            val nodes = nodeClient.connectedNodes.await()
            for (node in nodes) {
                messageClient.sendMessage(node.id, "/pulso/medicamentos_hoy", payload).await()
            }
        } catch (_: Exception) {}
    }

    private fun extractTime24h(timeDisplay: String): String {
        val clean = timeDisplay.trim()
        if (clean.length >= 5 && clean[2] == ':') {
            val parts = clean.split(" ")
            val timePart = parts.getOrNull(0) ?: "08:00"
            val isPm = clean.uppercase().contains("PM")
            val isAm = clean.uppercase().contains("AM")
            val tParts = timePart.split(":")
            var h = tParts.getOrNull(0)?.toIntOrNull() ?: 8
            val m = tParts.getOrNull(1)?.toIntOrNull() ?: 0
            if (isPm && h < 12) h += 12
            if (isAm && h == 12) h = 0
            return String.format(Locale.getDefault(), "%02d:%02d", h, m)
        }
        return clean.take(5).ifEmpty { "08:00" }
    }

    private fun isMedicationTakenToday(med: MedicationItemData, todayStr: String): Boolean {
        val tomadasEnFecha = med.tomasHistorial[todayStr] ?: med.horasTomadasHoy
        val time24h = extractTime24h(med.time)
        return tomadasEnFecha.any { it.startsWith(time24h.take(5)) }
    }

    fun updateTelemetry(context: Context, jsonStr: String) {
        try {
            val json = JSONObject(jsonStr)
            val bpmVal = json.optInt("bpm", -1).takeIf { it > 0 }
            val spo2Val = json.optInt("spo2", -1).takeIf { it > 0 }
            val pasosVal = json.optInt("pasos", -1).takeIf { it >= 0 }
            val batVal = json.optInt("bateria", json.optInt("battery", -1)).takeIf { it in 0..100 }

            val current = _watchTelemetryFlow.value
            val data = WatchTelemetryData(
                bpm = bpmVal ?: current?.bpm,
                spo2 = spo2Val ?: current?.spo2,
                pasos = pasosVal ?: current?.pasos,
                bateria = batVal ?: current?.bateria,
                modeloReloj = json.optString("modelo_reloj", current?.modeloReloj ?: "Galaxy Watch 6"),
                timestamp = json.optLong("timestamp", System.currentTimeMillis())
            )
            _watchTelemetryFlow.value = data

            val prefs = context.getSharedPreferences("pulso_watch_cache", Context.MODE_PRIVATE)
            val editor = prefs.edit().putString("latest_telemetry", gson.toJson(data)).putBoolean("is_watch_connected", true)
            if (batVal != null && batVal >= 0) editor.putInt("bateria", batVal)
            if (bpmVal != null && bpmVal > 0) editor.putInt("bpm", bpmVal)
            editor.apply()

            if (bpmVal != null || spo2Val != null) {
                evaluateThresholds(context, data)
            }
        } catch (_: Exception) {}
    }

    fun loadCachedTelemetry(context: Context): WatchTelemetryData? {
        loadCachedEmergency(context)
        val prefs = context.getSharedPreferences("pulso_watch_cache", Context.MODE_PRIVATE)
        val jsonStr = prefs.getString("latest_telemetry", null)
        val savedBat = prefs.getInt("bateria", -1)
        val savedBpm = prefs.getInt("bpm", -1)

        val cachedData = if (jsonStr != null) {
            try {
                val json = JSONObject(jsonStr)
                val bpmVal = json.optInt("bpm", savedBpm).takeIf { it > 0 }
                val spo2Val = json.optInt("spo2", -1).takeIf { it > 0 }
                val pasosVal = json.optInt("pasos", -1).takeIf { it >= 0 }
                val batVal = json.optInt("bateria", json.optInt("battery", savedBat)).takeIf { it in 0..100 }

                WatchTelemetryData(
                    bpm = bpmVal,
                    spo2 = spo2Val,
                    pasos = pasosVal,
                    bateria = batVal,
                    modeloReloj = json.optString("modelo_reloj", "Galaxy Watch"),
                    timestamp = json.optLong("timestamp", System.currentTimeMillis())
                )
            } catch (_: Exception) {
                null
            }
        } else if (savedBat >= 0 || savedBpm > 0) {
            WatchTelemetryData(
                bpm = savedBpm.takeIf { it > 0 },
                bateria = savedBat.takeIf { it >= 0 },
                timestamp = System.currentTimeMillis()
            )
        } else {
            null
        }

        if (cachedData != null) {
            _watchTelemetryFlow.value = cachedData
            return cachedData
        }
        return null
    }

    private fun evaluateThresholds(context: Context, data: WatchTelemetryData) {
        val bpm = data.bpm ?: return
        val spo2 = data.spo2 ?: 98

        val thresholdPrefs = context.getSharedPreferences("pulso_umbrales", Context.MODE_PRIVATE)
        val bpmMin = thresholdPrefs.getInt("bpm_min", 50)
        val bpmMax = thresholdPrefs.getInt("bpm_max", 120)
        val spo2Min = thresholdPrefs.getInt("spo2_min", 92)

        val lastAlertTime = thresholdPrefs.getLong("threshold_last_alert_time", 0L)
        val now = System.currentTimeMillis()
        val cooldownMs = 5 * 60 * 1000L

        var alertReason: String? = null
        if (bpm < bpmMin || bpm > bpmMax) {
            alertReason = if (bpm < bpmMin) "Alerta BPM bajo: $bpm bpm (mínimo $bpmMin)" else "Alerta BPM alto: $bpm bpm (máximo $bpmMax)"
        } else if (spo2 in 1..spo2Min) {
            alertReason = "Alerta SpO₂ bajo: $spo2% (mínimo $spo2Min%)"
        }

        if (alertReason != null && (now - lastAlertTime > cooldownMs)) {
            thresholdPrefs.edit().putLong("threshold_last_alert_time", now).apply()

            Handler(Looper.getMainLooper()).post {
                Toast.makeText(context, alertReason, Toast.LENGTH_LONG).show()
            }

            triggerEmergency(context, "UMBRAL_EXCEDIDO", "¡Umbral de Salud Excedido!", alertReason, bpm)

            scope.launch {
                try {
                    val prefs = context.getSharedPreferences("pulso_prefs", Context.MODE_PRIVATE)
                    val email = prefs.getString("user_email", "admin@pulso.com") ?: "admin@pulso.com"
                    val jsonBody = JSONObject().apply {
                        put("tipo_evento", "UMBRAL_EXCEDIDO")
                        put("bpm", bpm)
                        put("spo2", spo2)
                        put("motivo", alertReason)
                        put("timestamp", now)
                    }.toString()

                    val url = URL("https://backendpulso.onrender.com/api/smartwatch/emergencia")
                    val conn = url.openConnection() as HttpURLConnection
                    conn.requestMethod = "POST"
                    conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    conn.setRequestProperty("x-user-email", email)
                    conn.doOutput = true
                    OutputStreamWriter(conn.outputStream).use { it.write(jsonBody) }
                    conn.responseCode
                    conn.disconnect()
                } catch (_: Exception) {}
            }
        }
    }
}
