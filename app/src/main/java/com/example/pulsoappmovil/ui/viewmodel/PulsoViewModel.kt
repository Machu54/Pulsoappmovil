package com.example.pulsoappmovil.ui.viewmodel

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.pulsoappmovil.R
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.pulsoappmovil.data.AlertEvaluator
import com.example.pulsoappmovil.data.AlertLogRecord
import com.example.pulsoappmovil.data.AlertSettings
import com.example.pulsoappmovil.data.HealthConnectRepository
import com.example.pulsoappmovil.data.HealthDataState
import com.example.pulsoappmovil.data.HealthRange
import com.example.pulsoappmovil.data.HealthSyncWorker
import com.example.pulsoappmovil.data.HeartRatePoint
import com.example.pulsoappmovil.data.SpO2Reading
import com.example.pulsoappmovil.data.remote.ApiClient
import com.example.pulsoappmovil.data.remote.ApiConfig
import com.example.pulsoappmovil.data.remote.BackendContactDto
import com.example.pulsoappmovil.data.remote.BackendMedicationDto
import com.example.pulsoappmovil.data.remote.BackendNotificacionDto
import com.example.pulsoappmovil.data.remote.BackendUserDto
import com.example.pulsoappmovil.data.remote.LoginRequestDto
import com.example.pulsoappmovil.data.remote.MeasurementDto
import com.example.pulsoappmovil.data.room.AlertEntity
import com.example.pulsoappmovil.data.room.PulsoDatabase
import com.example.pulsoappmovil.data.MedicationAlarmScheduler
import com.example.pulsoappmovil.data.NotificationHelper
import com.example.pulsoappmovil.data.PatientProfile
import com.example.pulsoappmovil.data.WatchSyncHelper
import com.example.pulsoappmovil.data.remote.RegisterRequestDto
import com.example.pulsoappmovil.ui.screens.ContactData
import com.example.pulsoappmovil.ui.screens.MedicationItemData
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.time.Instant
import java.time.LocalDate
import java.util.Locale
import java.util.concurrent.TimeUnit

fun normalizeDayToApp(rawDay: String): String {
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

fun normalizeDayToBackend(rawDay: String): String {
    val clean = rawDay.lowercase().trim()
    return when {
        clean.contains("lun") -> "lunes"
        clean.contains("mar") -> "martes"
        clean.contains("mié") || clean.contains("mier") -> "miércoles"
        clean.contains("jue") -> "jueves"
        clean.contains("vie") -> "viernes"
        clean.contains("sáb") || clean.contains("sab") -> "sábado"
        clean.contains("dom") -> "domingo"
        else -> clean
    }
}

fun formatTimeDisplay(rawTime: String): String {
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

fun extractTime24h(displayTime: String): String {
    try {
        val clean = displayTime.trim()
        val timePart = clean.split(" ").getOrNull(0) ?: "08:30"
        val isPm = clean.uppercase().contains("PM")
        val parts = timePart.split(":")
        var h = parts.getOrNull(0)?.toIntOrNull() ?: 8
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 30
        if (isPm && h < 12) h += 12
        if (!isPm && h == 12) h = 0
        return String.format(Locale.getDefault(), "%02d:%02d", h, m)
    } catch (_: Exception) {
        return "08:30"
    }
}

class PulsoViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = HealthConnectRepository(application)
    private val alertEvaluator = AlertEvaluator(application)
    private val prefs = application.getSharedPreferences("pulso_prefs", Context.MODE_PRIVATE)

    // BACKEND: Instancia de servicio API cuando USE_BACKEND es true
    private val apiService by lazy {
        ApiClient.createService(application)
    }
    
    private val alertDao by lazy {
        try {
            PulsoDatabase.getDatabase(application).alertDao()
        } catch (e: Exception) {
            null
        }
    }

    private val _healthDataState = MutableStateFlow(HealthDataState(isLoading = true))
    val healthDataState: StateFlow<HealthDataState> = _healthDataState.asStateFlow()

    // Alert Settings state
    private val _alertSettingsState = MutableStateFlow(AlertSettings())
    val alertSettingsState: StateFlow<AlertSettings> = _alertSettingsState.asStateFlow()

    // Login Authentication state persisted via SharedPreferences
    private val isLoggedInStored = prefs.getBoolean("is_logged_in", false)
    private val userEmailStored = prefs.getString("user_email", "")?.trim() ?: ""
    private val _isLoggedIn = MutableStateFlow(isLoggedInStored && userEmailStored.isNotBlank())
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    // Dark Mode state
    private val _isDarkMode = MutableStateFlow(prefs.getBoolean("dark_mode", false))
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    // Alert History log state backed by Room Database Flow
    private val _alertHistoryState = MutableStateFlow<List<AlertLogRecord>>(emptyList())
    val alertHistoryState: StateFlow<List<AlertLogRecord>> = _alertHistoryState.asStateFlow()

    private val gson = Gson()

    private val _userNameState = MutableStateFlow(prefs.getString("user_name", "Paciente") ?: "Paciente")
    val userNameState: StateFlow<String> = _userNameState.asStateFlow()

    fun cargarUsuarioActual() {
        if (!ApiConfig.USE_BACKEND) return
        viewModelScope.launch {
            val emailUsuario = prefs.getString("user_email", "")?.trim()?.lowercase()
                ?.takeIf { it.isNotBlank() }
            try {
                val res = apiService.getUsuarioActual(emailUsuario)
                if (res.isSuccessful && res.body() != null) {
                    val user = res.body()!!
                    val nombreActualizado = user.nombre ?: user.name
                    if (!nombreActualizado.isNullOrBlank()) {
                        val currentName = prefs.getString("user_name", "") ?: ""
                        if (currentName != nombreActualizado) {
                            prefs.edit().putString("user_name", nombreActualizado).apply()
                            _userNameState.value = nombreActualizado
                            Log.d("PULSO_SYNC", "Nombre de usuario actualizado desde servidor: $nombreActualizado")
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("PULSO_SYNC", "Error cargando usuario actual: ${e.message}")
            }
        }
    }

    // 1. Perfil del Paciente (Persistencia local en SharedPreferences)
    private fun loadPatientProfile(): PatientProfile {
        val json = prefs.getString("patient_profile_json", "") ?: ""
        return try {
            if (json.isNotBlank()) gson.fromJson(json, PatientProfile::class.java) else PatientProfile()
        } catch (_: Exception) {
            PatientProfile()
        }
    }

    private val _patientProfileState = MutableStateFlow(loadPatientProfile())
    val patientProfileState: StateFlow<PatientProfile> = _patientProfileState.asStateFlow()

    fun savePatientProfile(profile: PatientProfile) {
        _patientProfileState.value = profile
        prefs.edit().putString("patient_profile_json", gson.toJson(profile)).apply()
    }

    fun getBaseUrl(): String {
        return prefs.getString("base_url", ApiConfig.BASE_URL) ?: ApiConfig.BASE_URL
    }

    fun saveBaseUrl(url: String) {
        val cleanUrl = if (url.isNotBlank()) url.trim() else ApiConfig.BASE_URL
        prefs.edit().putString("base_url", cleanUrl).apply()
        ApiConfig.BASE_URL = cleanUrl
    }

    fun testConnection(url: String, onResult: (Boolean, String) -> Unit) {
        saveBaseUrl(url)
        viewModelScope.launch {
            try {
                val response = apiService.getUsuarios()
                if (response.isSuccessful) {
                    onResult(true, "¡Conexión exitosa con el servidor local!")
                } else {
                    onResult(false, "Conectado, pero el servidor respondió con error: ${response.code()}")
                }
            } catch (e: Exception) {
                onResult(false, "Error de conexión: ${e.localizedMessage ?: "No se pudo alcanzar el servidor"}")
            }
        }
    }

    // 2. Contactos de Emergencia (Persistencia local en SharedPreferences)
    private var isUpdatingPrimaryContact = false

    private fun normalizarListaContactos(list: List<ContactData>): List<ContactData> {
        val primaryPhoneNorm = prefs.getString("primary_contact_phone", "")?.trim()?.replace(Regex("\\D"), "") ?: ""
        val distinct = list.distinctBy { it.phone.replace(Regex("\\D"), "") }

        var foundPrimary = false
        val processed = distinct.map { c ->
            val normPhone = c.phone.replace(Regex("\\D"), "")
            val isEmergencyService = c.isDefault || c.name.contains("Emergencia", ignoreCase = true) || normPhone == "911"

            val isTargetPrimary = when {
                isEmergencyService -> false
                primaryPhoneNorm.isNotBlank() && normPhone == primaryPhoneNorm -> true
                !foundPrimary && c.isPrimary -> true
                else -> false
            }

            if (isTargetPrimary) {
                foundPrimary = true
                c.copy(isPrimary = true)
            } else {
                c.copy(isPrimary = false)
            }
        }

        return if (!foundPrimary && processed.isNotEmpty()) {
            var assigned = false
            processed.map { c ->
                val isEmergencyService = c.isDefault || c.name.contains("Emergencia", ignoreCase = true) || c.phone.replace(Regex("\\D"), "") == "911"
                if (!assigned && !isEmergencyService) {
                    assigned = true
                    c.copy(isPrimary = true)
                } else {
                    c.copy(isPrimary = false)
                }
            }
        } else {
            processed
        }
    }

    private fun loadContacts(): List<ContactData> {
        val json = prefs.getString("contacts_json", "") ?: ""
        val rawList = try {
            if (json.isNotBlank()) {
                val type = object : TypeToken<List<ContactData>>() {}.type
                gson.fromJson(json, type)
            } else {
                listOf(ContactData("1", "Servicios de Emergencia", "Emergencias", "911", isPrimary = false, isDefault = true))
            }
        } catch (_: Exception) {
            listOf(ContactData("1", "Servicios de Emergencia", "Emergencias", "911", isPrimary = false, isDefault = true))
        }
        return normalizarListaContactos(rawList)
    }

    private val _contactsState = MutableStateFlow(loadContacts())
    val contactsState: StateFlow<List<ContactData>> = _contactsState.asStateFlow()

    private fun persistContacts(list: List<ContactData>) {
        val sanitized = normalizarListaContactos(list)
        _contactsState.value = sanitized
        prefs.edit().putString("contacts_json", gson.toJson(sanitized)).apply()
    }

    // 3. Lista de Medicamentos (Persistencia local en SharedPreferences + Alarma exacta)
    private fun loadMedications(): List<MedicationItemData> {
        val json = prefs.getString("medications_json", "") ?: ""
        return try {
            if (json.isNotBlank()) {
                val type = object : TypeToken<List<MedicationItemData>>() {}.type
                val list: List<MedicationItemData> = gson.fromJson(json, type)
                list.map { med ->
                    val takenToday = WatchSyncHelper.isMedicationTakenToday(getApplication(), med.id, extractTime24h(med.time)) || med.isTaken
                    med.copy(isTaken = takenToday)
                }
            } else emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private val _medicationsState = MutableStateFlow(loadMedications())
    val medicationsState: StateFlow<List<MedicationItemData>> = _medicationsState.asStateFlow()

    // Notificaciones Backend
    private fun loadNotifications(): List<BackendNotificacionDto> {
        val json = prefs.getString("notifications_json", "") ?: ""
        return try {
            if (json.isNotBlank()) {
                val type = object : TypeToken<List<BackendNotificacionDto>>() {}.type
                gson.fromJson(json, type)
            } else emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private val _notificationsState = MutableStateFlow(loadNotifications())
    val notificationsState: StateFlow<List<BackendNotificacionDto>> = _notificationsState.asStateFlow()

    private fun getNotifiedKeys(): MutableSet<String> {
        return prefs.getStringSet("notified_keys_history", mutableSetOf())?.toMutableSet() ?: mutableSetOf()
    }

    private fun saveNotifiedKeys(keys: Set<String>) {
        prefs.edit().putStringSet("notified_keys_history", keys).apply()
    }

    private fun getDeletedNotificationIds(): MutableSet<String> {
        return prefs.getStringSet("deleted_notification_ids", mutableSetOf())?.toMutableSet() ?: mutableSetOf()
    }

    private fun saveDeletedNotificationIds(ids: Set<String>) {
        prefs.edit().putStringSet("deleted_notification_ids", ids).apply()
    }

    fun cargarNotificaciones() {
        if (!ApiConfig.USE_BACKEND) return
        viewModelScope.launch {
            val emailUsuario = prefs.getString("user_email", "")?.trim()?.lowercase()
                ?.takeIf { it.isNotBlank() }
            try {
                var res = apiService.getNotificaciones(emailUsuario)
                var backendList = res.body().orEmpty()

                if (backendList.isEmpty() && emailUsuario != null) {
                    res = apiService.getNotificaciones(null)
                    backendList = res.body().orEmpty()
                }

                val localJson = prefs.getString("local_notifications_cache", "") ?: ""
                val localType = object : TypeToken<List<BackendNotificacionDto>>() {}.type
                val localList: List<BackendNotificacionDto> = try {
                    if (localJson.isNotBlank()) gson.fromJson(localJson, localType) else emptyList()
                } catch (_: Exception) {
                    emptyList()
                }

                val deletedIds = getDeletedNotificationIds()

                val combinedMap = LinkedHashMap<String, BackendNotificacionDto>()
                backendList.forEach { notif ->
                    val key = notif.id ?: notif.recordatorio_key ?: ""
                    if (key.isNotBlank() && !deletedIds.contains(key) && !deletedIds.contains(notif.id)) {
                        combinedMap[key] = notif
                    }
                }
                localList.forEach { notif ->
                    val key = notif.id ?: notif.recordatorio_key ?: ""
                    if (key.isNotBlank() && !deletedIds.contains(key) && !deletedIds.contains(notif.id) && !combinedMap.containsKey(key)) {
                        combinedMap[key] = notif
                    }
                }

                val finalLista = combinedMap.values.sortedByDescending { it.fecha ?: "" }

                if (res.isSuccessful || localList.isNotEmpty()) {
                    val notifiedKeys = getNotifiedKeys()
                    val newNotifiedKeys = notifiedKeys.toMutableSet()

                    finalLista.forEach { newNotif ->
                        val uniqueKey = newNotif.id ?: newNotif.recordatorio_key
                        val cleanTitle = NotificationHelper.cleanEmojis(newNotif.titulo)
                        val cleanMsg = NotificationHelper.cleanEmojis(newNotif.mensaje)

                        var skipNotify = false
                        val titleLower = cleanTitle.lowercase()
                        val msgLower = cleanMsg.lowercase()
                        if (titleLower.contains("es hora de tomar") || titleLower.contains("hora de medicamento") || titleLower.contains("toma") || msgLower.contains("toma")) {
                            val fechaHoy = LocalDate.now().toString()
                            val notifiedKeysHistory = getNotifiedKeys()
                            val duplicate = notifiedKeysHistory.any { it.startsWith("med_fired_") && it.contains(fechaHoy) }
                            if (duplicate) {
                                skipNotify = true
                            }
                        }

                        if (!newNotif.leida && uniqueKey != null && !notifiedKeys.contains(uniqueKey) && newNotif.id?.startsWith("local_") != true && !skipNotify) {
                            try {
                                val notificationManager = getApplication<Application>().getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                                val channelId = "pulso_backend_notif_channel"
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    val channel = NotificationChannel(channelId, "Notificaciones Pulso", NotificationManager.IMPORTANCE_HIGH).apply {
                                        description = "Alertas y recordatorios de la plataforma web Pulso"
                                        enableVibration(true)
                                    }
                                    notificationManager.createNotificationChannel(channel)
                                }
                                val pendingIntent = NotificationHelper.crearPendingIntentDestino(getApplication(), newNotif.modulo, cleanTitle)
                                val notification = NotificationCompat.Builder(getApplication(), channelId)
                                    .setSmallIcon(R.drawable.ic_launcher_foreground)
                                    .setColor(0xFF0D9488.toInt())
                                    .setContentTitle(cleanTitle)
                                    .setContentText(cleanMsg.ifBlank { "Nueva notificación" })
                                    .setStyle(NotificationCompat.BigTextStyle().bigText(cleanMsg))
                                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                                    .setAutoCancel(true)
                                    .setContentIntent(pendingIntent)
                                    .setDefaults(NotificationCompat.DEFAULT_ALL)
                                    .build()
                                notificationManager.notify(uniqueKey.hashCode(), notification)
                                newNotifiedKeys.add(uniqueKey)
                            } catch (_: Exception) {}
                        }
                        if (newNotif.id != null) newNotifiedKeys.add(newNotif.id)
                        if (newNotif.recordatorio_key != null) newNotifiedKeys.add(newNotif.recordatorio_key)
                    }

                    if (newNotifiedKeys.size != notifiedKeys.size) {
                        saveNotifiedKeys(newNotifiedKeys)
                    }

                    val firmaActual = _notificationsState.value.map { "${it.id}|${it.leida}|${it.titulo}" }
                    val firmaNueva = finalLista.map { "${it.id}|${it.leida}|${it.titulo}" }

                    if (firmaActual != firmaNueva) {
                        _notificationsState.value = finalLista
                        prefs.edit().putString("notifications_json", gson.toJson(finalLista)).apply()
                    }
                }
            } catch (e: Exception) {
                Log.e("PULSO_SYNC", "Error cargando notificaciones: ${e.message}")
            }
        }
    }

    fun marcarNotificacionLeida(id: String) {
        viewModelScope.launch {
            try {
                apiService.marcarNotificacionLeida(id)
                val updated = _notificationsState.value.map {
                    if (it.id == id) it.copy(leida = true) else it
                }
                _notificationsState.value = updated
                prefs.edit().putString("notifications_json", gson.toJson(updated)).apply()

                // Also update local_notifications_cache
                val localJson = prefs.getString("local_notifications_cache", "") ?: ""
                val localType = object : TypeToken<MutableList<BackendNotificacionDto>>() {}.type
                val localList: MutableList<BackendNotificacionDto> = try {
                    if (localJson.isNotBlank()) gson.fromJson(localJson, localType) else mutableListOf()
                } catch (_: Exception) {
                    mutableListOf()
                }
                localList.replaceAll { if (it.id == id) it.copy(leida = true) else it }
                prefs.edit().putString("local_notifications_cache", gson.toJson(localList)).apply()
            } catch (e: Exception) {
                Log.e("PULSO_SYNC", "Error marcando leida: ${e.message}")
            }
        }
    }

    fun eliminarNotificacion(id: String) {
        viewModelScope.launch {
            try {
                val notifToDelete = _notificationsState.value.find { it.id == id }
                val updated = _notificationsState.value.filter { it.id != id }
                _notificationsState.value = updated
                prefs.edit().putString("notifications_json", gson.toJson(updated)).apply()

                val localJson = prefs.getString("local_notifications_cache", "") ?: ""
                val localType = object : TypeToken<MutableList<BackendNotificacionDto>>() {}.type
                val localList: MutableList<BackendNotificacionDto> = try {
                    if (localJson.isNotBlank()) gson.fromJson(localJson, localType) else mutableListOf()
                } catch (_: Exception) {
                    mutableListOf()
                }
                localList.removeAll { it.id == id || (notifToDelete?.recordatorio_key != null && it.recordatorio_key == notifToDelete.recordatorio_key) }
                prefs.edit().putString("local_notifications_cache", gson.toJson(localList)).apply()

                val deletedIds = getDeletedNotificationIds()
                deletedIds.add(id)
                if (notifToDelete?.id != null) deletedIds.add(notifToDelete.id)
                if (notifToDelete?.recordatorio_key != null) deletedIds.add(notifToDelete.recordatorio_key)
                saveDeletedNotificationIds(deletedIds)

                val notifiedKeys = getNotifiedKeys()
                notifiedKeys.add(id)
                if (notifToDelete?.recordatorio_key != null) notifiedKeys.add(notifToDelete.recordatorio_key)
                saveNotifiedKeys(notifiedKeys)

                if (!id.startsWith("local_")) {
                    apiService.eliminarNotificacion(id)
                }
            } catch (e: Exception) {
                Log.e("PULSO_SYNC", "Error eliminando notificacion: ${e.message}")
            }
        }
    }

    fun enviarNotificacionBackend(titulo: String, mensaje: String, tipo: String, modulo: String, recordatorioKey: String? = null) {
        if (!ApiConfig.USE_BACKEND) return
        viewModelScope.launch {
            try {
                val emailUsuario = prefs.getString("user_email", "ivan@pulso.com")?.trim()?.lowercase() ?: "ivan@pulso.com"
                val dto = BackendNotificacionDto(
                    id = null,
                    recordatorio_key = recordatorioKey ?: "key_${System.currentTimeMillis()}",
                    modulo = modulo,
                    titulo = titulo,
                    mensaje = mensaje,
                    ubicacion = "App Móvil",
                    tipo = tipo,
                    leida = false,
                    fecha = Instant.now().toString()
                )
                apiService.crearNotificacion(dto, emailUsuario)
                cargarNotificaciones()
            } catch (e: Exception) {
                Log.e("PULSO_SYNC", "Error enviando notificación al backend: ${e.message}")
            }
        }
    }

    fun addMedication(medication: MedicationItemData) {
        val updated = _medicationsState.value + medication
        _medicationsState.value = updated
        prefs.edit().putString("medications_json", gson.toJson(updated)).apply()
        MedicationAlarmScheduler.scheduleAlarm(getApplication(), medication, _patientProfileState.value.name)
        sendMedicamentosToWatch(getApplication(), updated)
        viewModelScope.launch {
            try {
                WatchSyncHelper.syncMedicationsToWatch(getApplication(), updated)
            } catch (_: Exception) {}
        }

        val backendDays = medication.dias.map { normalizeDayToBackend(it) }
        val backendHours = listOf(extractTime24h(medication.time))
        val activeEmail = prefs.getString("user_email", "admin@pulso.com")?.ifBlank { "admin@pulso.com" } ?: "admin@pulso.com"

        if (ApiConfig.USE_BACKEND) {
            viewModelScope.launch {
                try {
                    val res = apiService.createMedicamento(
                        BackendMedicationDto(
                            id = null,
                            userEmail = activeEmail,
                            nombre = medication.name,
                            dosis = medication.dose.filter { it.isDigit() }.ifEmpty { "1" },
                            unidad = "mg",
                            instrucciones = medication.note,
                            frecuencia = medication.period,
                            dias = backendDays,
                            horas = backendHours,
                            horasTomadasHoy = null,
                            tomadoHoy = null,
                            fechaInicio = medication.fechaInicio ?: LocalDate.now().toString(),
                            fechaFin = medication.fechaFin,
                            createdAt = medication.createdAt ?: LocalDate.now().toString()
                        )
                    )
                    // Actualiza el ID local con el ID real generado por MongoDB
                    val serverId = res.body()?.data?.id
                    if (!serverId.isNullOrBlank()) {
                        val syncedList = _medicationsState.value.map {
                            if (it.id == medication.id) it.copy(id = "$serverId-${backendHours.first()}") else it
                        }
                        _medicationsState.value = syncedList
                        prefs.edit().putString("medications_json", gson.toJson(syncedList)).apply()
                    }
                } catch (e: Exception) {
                    Log.e("PULSO_MEDS", "Error al crear en servidor: ${e.message}")
                }
            }
        }
    }

    fun toggleMedicationTaken(medicationId: String, selectedDate: LocalDate = LocalDate.now()) {
        val targetMed = _medicationsState.value.find { it.id == medicationId } ?: return
        val time24h = extractTime24h(targetMed.time)
        val fechaKey = selectedDate.toString()

        val currentlyTaken = WatchSyncHelper.isMedicationTakenToday(getApplication(), targetMed.id, time24h) || targetMed.isTaken
        val newTaken = !currentlyTaken

        WatchSyncHelper.saveTakenMedicationToday(getApplication(), targetMed.id, time24h, newTaken)

        val newHistorial = targetMed.tomasHistorial.toMutableMap()
        val dayList = (newHistorial[fechaKey] ?: emptyList()).toMutableList()
        if (newTaken) {
            if (!dayList.contains(time24h)) dayList.add(time24h)
        } else {
            dayList.removeAll { it.startsWith(time24h.take(5)) }
        }
        newHistorial[fechaKey] = dayList

        val newHorasTomadasHoy = if (selectedDate == LocalDate.now()) {
            val hList = targetMed.horasTomadasHoy.toMutableList()
            if (newTaken) {
                if (!hList.contains(time24h)) hList.add(time24h)
            } else {
                hList.removeAll { it.startsWith(time24h.take(5)) }
            }
            hList
        } else {
            targetMed.horasTomadasHoy
        }

        val updated = _medicationsState.value.map {
            if (it.id == medicationId) {
                it.copy(
                    tomasHistorial = newHistorial,
                    horasTomadasHoy = newHorasTomadasHoy,
                    isTaken = if (selectedDate == LocalDate.now()) newTaken else it.isTaken
                )
            } else {
                it
            }
        }
        _medicationsState.value = updated
        prefs.edit().putString("medications_json", gson.toJson(updated)).apply()
        viewModelScope.launch {
            try {
                WatchSyncHelper.syncMedicationsToWatch(getApplication(), updated)
            } catch (_: Exception) {}
        }

        if (ApiConfig.USE_BACKEND) {
            viewModelScope.launch {
                try {
                    val mongoId = medicationId.substringBeforeLast("-")
                    apiService.marcarTomaMedicamento(
                        mongoId,
                        mapOf(
                            "hora" to time24h,
                            "tomado" to newTaken,
                            "fecha" to fechaKey,
                            "origen" to "App Móvil"
                        )
                    )
                    cargarMedicamentos()
                    cargarNotificaciones()
                } catch (e: Exception) {
                    Log.e("PULSO_MEDS", "Error al marcar toma en servidor: ${e.message}")
                }
            }
        }
    }

    fun removeMedication(medicationId: String) {
        // Extrae el ID real de MongoDB quitando el sufijo "-HH:mm" si existe
        val realMongoId = medicationId.substringBefore("-")

        // Elimina localmente todas las tomas que pertenecen a ese medicamento
        val updated = _medicationsState.value.filter {
            it.id != medicationId && it.id.substringBefore("-") != realMongoId
        }
        _medicationsState.value = updated
        prefs.edit().putString("medications_json", gson.toJson(updated)).apply()
        MedicationAlarmScheduler.cancelAlarm(getApplication(), medicationId)
        sendMedicamentosToWatch(getApplication(), updated)
        viewModelScope.launch {
            try {
                WatchSyncHelper.syncMedicationsToWatch(getApplication(), updated)
            } catch (_: Exception) {}
        }

        if (ApiConfig.USE_BACKEND) {
            viewModelScope.launch {
                try {
                    apiService.deleteMedicamento(realMongoId)
                } catch (e: Exception) {
                    Log.e("PULSO_MEDS", "Error al eliminar en servidor: ${e.message}")
                }
            }
        }
    }

    val primaryContact: StateFlow<ContactData?> = _contactsState.map { list ->
        list.firstOrNull { it.isPrimary } ?: list.firstOrNull { !it.isDefault }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        try {
            checkSdkAndPermissions()
            schedulePeriodicSync()
            observeRoomAlerts()
            if (ApiConfig.USE_BACKEND && _isLoggedIn.value) {
                syncWithBackend()
            }
            viewModelScope.launch {
                WatchSyncHelper.watchTelemetryFlow.collect { _ ->
                    _healthDataState.value = mergeWatchWithHealthState(_healthDataState.value)
                    evaluateAlerts()
                }
            }
            viewModelScope.launch {
                WatchSyncHelper.medicationTakenFlow.collect { (medId, _) ->
                    markMedicationTakenLocally(medId, LocalDate.now().toString())
                    cargarMedicamentos()
                }
            }
        } catch (e: Exception) {
            _healthDataState.value = HealthDataState(isLoading = false, isSdkAvailable = false)
        }
    }

    fun markMedicationTakenLocally(medicationId: String, fechaStr: String) {
        val targetMed = _medicationsState.value.find { it.id == medicationId } ?: return
        val time24h = extractTime24h(targetMed.time)

        val newHistorial = targetMed.tomasHistorial.toMutableMap()
        val dayList = (newHistorial[fechaStr] ?: emptyList()).toMutableList()
        if (!dayList.contains(time24h)) dayList.add(time24h)
        newHistorial[fechaStr] = dayList

        val newHorasTomadasHoy = if (fechaStr == LocalDate.now().toString()) {
            val hList = targetMed.horasTomadasHoy.toMutableList()
            if (!hList.contains(time24h)) hList.add(time24h)
            hList
        } else {
            targetMed.horasTomadasHoy
        }

        val updated = _medicationsState.value.map {
            if (it.id == medicationId) {
                it.copy(
                    tomasHistorial = newHistorial,
                    horasTomadasHoy = newHorasTomadasHoy,
                    isTaken = if (fechaStr == LocalDate.now().toString()) true else it.isTaken
                )
            } else {
                it
            }
        }
        _medicationsState.value = updated
        prefs.edit().putString("medications_json", gson.toJson(updated)).apply()
    }

    fun fetchMedicamentos() {
        cargarMedicamentos()
    }

    fun cargarMedicamentos() {
        if (!ApiConfig.USE_BACKEND) return
        viewModelScope.launch {
            val emailUsuario = prefs.getString("user_email", "")?.trim()?.lowercase()
                ?.takeIf { it.isNotBlank() }
            try {
                Log.d("PULSO_SYNC", "Consultando medicamentos para email: $emailUsuario")
                var medsRes = apiService.getMedicamentos(emailUsuario)
                var rawList = medsRes.body()?.data.orEmpty()

                // Si con ese correo no hay nada, trae todos los de MongoDB para sincronizar web <-> móvil
                if (rawList.isEmpty() && emailUsuario != null) {
                    medsRes = apiService.getMedicamentos(null)
                    rawList = medsRes.body()?.data.orEmpty()
                }

                Log.d("PULSO_SYNC", "HTTP ${medsRes.code()} -> Recibidos de Render: ${rawList.size}")

                if (medsRes.isSuccessful) {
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

                        val realId = bm.id ?: bm.mongoId ?: System.currentTimeMillis().toString()
                        val takenList = bm.horasTomadasHoy.orEmpty()

                        rawHours.forEach { rawTime ->
                            val timeFormatted = formatTimeDisplay(rawTime)
                            val hInt = rawTime.split(":").getOrNull(0)?.toIntOrNull() ?: 8
                            val period = when (hInt) {
                                in 5..11 -> "MAÑANA"
                                in 12..17 -> "TARDE"
                                else -> "NOCHE"
                            }

                            val medId = "$realId-$rawTime"
                            val time24h = extractTime24h(rawTime)
                            val persistedTaken = WatchSyncHelper.isMedicationTakenToday(getApplication(), medId, time24h)
                            val yaTomado = rawTime in takenList || bm.tomadoHoy == true || persistedTaken

                            expandedList.add(
                                MedicationItemData(
                                    id = medId,
                                    name = bm.nombre ?: "Medicamento",
                                    dose = "${bm.dosis ?: ""} ${bm.unidad ?: "tableta(s)"}".trim(),
                                    time = timeFormatted,
                                    note = bm.instrucciones ?: "Sin notas",
                                    period = period,
                                    dayLabel = normalizedDays.firstOrNull() ?: "Lun",
                                    dias = normalizedDays,
                                    fechaInicio = bm.fechaInicio,
                                    fechaFin = bm.fechaFin,
                                    createdAt = bm.createdAt,
                                    isTaken = yaTomado
                                )
                            )
                        }
                    }

                    val firmaActual = _medicationsState.value.map { "${it.id}|${it.name}|${it.dose}|${it.time}|${it.dias}|${it.isTaken}" }
                    val firmaNueva = expandedList.map { "${it.id}|${it.name}|${it.dose}|${it.time}|${it.dias}|${it.isTaken}" }

                    if (firmaActual != firmaNueva) {
                        Log.d("PULSO_SYNC", "¡Cambio detectado! Actualizando UI con ${expandedList.size} tomas")
                        _medicationsState.value = expandedList
                        prefs.edit().putString("medications_json", gson.toJson(expandedList)).apply()
                        expandedList.forEach { med ->
                            if (!med.isTaken) {
                                MedicationAlarmScheduler.scheduleAlarm(getApplication(), med, _patientProfileState.value.name)
                            } else {
                                MedicationAlarmScheduler.cancelAlarm(getApplication(), med.id)
                            }
                        }
                        sendMedicamentosToWatch(getApplication(), expandedList)
                        viewModelScope.launch {
                            try {
                                WatchSyncHelper.syncMedicationsToWatch(getApplication(), expandedList)
                            } catch (_: Exception) {}
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("PULSO_SYNC", "Error en polling de medicamentos: ${e.message}")
            }
        }
    }

    fun cargarPerfilPaciente() {
        if (!ApiConfig.USE_BACKEND) return
        viewModelScope.launch {
            val emailUsuario = prefs.getString("user_email", "")?.trim()?.lowercase()
                ?.takeIf { it.isNotBlank() }
            try {
                Log.d("PULSO_SYNC", "Consultando pacientes para email: $emailUsuario")
                var res = apiService.getPacientes(emailUsuario)
                var lista = res.body().orEmpty()

                if (lista.isEmpty() && emailUsuario != null) {
                    res = apiService.getPacientes(null)
                    lista = res.body().orEmpty()
                }

                Log.d("PULSO_SYNC", "HTTP ${res.code()} -> Recibidos pacientes de Render: ${lista.size}")

                if (res.isSuccessful && lista.isNotEmpty()) {
                    val p = lista.first()
                    val edadInt = when (val e = p.edad) {
                        is Number -> e.toInt()
                        is String -> e.toIntOrNull() ?: 72
                        else -> 72
                    }

                    val conditionsText = buildString {
                        if (!p.alergias.isNullOrBlank()) append("Alergias: ${p.alergias}")
                        if (!p.padecimientos.isNullOrBlank()) {
                            if (isNotEmpty()) append(" · ")
                            append("Padecimientos: ${p.padecimientos}")
                        }
                    }.trim().ifBlank { "Sin notas" }

                    val newProfile = PatientProfile(
                        name = p.nombre ?: "Paciente",
                        age = edadInt,
                        bloodType = p.tipo_sangre ?: "O+",
                        conditions = conditionsText
                    )

                    if (_patientProfileState.value != newProfile) {
                        Log.d("PULSO_SYNC", "¡Perfil de paciente actualizado! ${newProfile.name}")
                        savePatientProfile(newProfile)
                    }

                    val tel = p.contacto_emergencia_telefono?.trim()
                    if (!tel.isNullOrBlank() && !isUpdatingPrimaryContact) {
                        val contactName = p.contacto_emergencia_nombre?.trim()?.ifBlank { "Contacto Emergencia" } ?: "Contacto Emergencia"
                        val contactRole = p.contacto_emergencia_parentesco?.trim()?.ifBlank { "Familiar" } ?: "Familiar"
                        val telNorm = tel.replace("\\s+|-".toRegex(), "")

                        val currentContacts = _contactsState.value
                        val primaryPhone = prefs.getString("primary_contact_phone", "")?.trim()?.replace("\\s+|-".toRegex(), "") ?: ""

                        val existing = currentContacts.find { 
                            it.phone.replace("\\s+|-".toRegex(), "") == telNorm || 
                            it.name.equals(contactName, ignoreCase = true) 
                        }

                        val updatedContacts = if (existing != null) {
                            currentContacts.map { c ->
                                if (c.id == existing.id) {
                                    val isTargetPrimary = primaryPhone.isNotBlank() && c.phone.replace("\\s+|-".toRegex(), "") == primaryPhone
                                    c.copy(name = contactName, role = contactRole, phone = tel, isPrimary = isTargetPrimary || c.isPrimary)
                                } else {
                                    c
                                }
                            }
                        } else {
                            val isTargetPrimary = primaryPhone.isNotBlank() && telNorm == primaryPhone
                            currentContacts + ContactData(
                                id = System.currentTimeMillis().toString(),
                                name = contactName,
                                role = contactRole,
                                phone = tel,
                                isPrimary = isTargetPrimary,
                                isDefault = false
                            )
                        }
                        if (currentContacts != updatedContacts) {
                            persistContacts(updatedContacts)
                        }
                    }
                } else {
                    val emptyProfile = PatientProfile(
                        name = "Sin perfil de paciente registrado",
                        age = 0,
                        bloodType = "--",
                        conditions = "Sin notas"
                    )
                    if (_patientProfileState.value != emptyProfile) {
                        savePatientProfile(emptyProfile)
                    }
                }
            } catch (e: Exception) {
                Log.e("PULSO_SYNC", "Error cargando perfil paciente: ${e.message}")
            }
        }
    }

    fun syncWithBackend() {
        if (!ApiConfig.USE_BACKEND) return
        viewModelScope.launch {
            try {
                // 0. Usuario actual
                cargarUsuarioActual()
                val emailUsuario = prefs.getString("user_email", "")?.trim()?.lowercase()?.takeIf { it.isNotBlank() } ?: "ivan@pulso.com"
                WatchSyncHelper.verificarYReportarConexionWatch(getApplication(), emailUsuario)

                // 1. Perfil usuario / Paciente
                cargarPerfilPaciente()

                val userRes = apiService.getUsuarios()
                if (userRes.isSuccessful && userRes.body()?.data != null) {
                    val u = userRes.body()!!.data!!
                    val profile = PatientProfile(
                        name = u.name ?: "Paciente",
                        age = u.age ?: 72,
                        bloodType = u.bloodType ?: "O+",
                        conditions = u.conditions ?: "Sin notas"
                    )
                    savePatientProfile(profile)
                }

                // 2. Medicamentos
                cargarMedicamentos()

                // 3. Contactos
                if (!isUpdatingPrimaryContact) {
                    val contactsRes = apiService.getContactos()
                    if (contactsRes.isSuccessful && contactsRes.body()?.data != null) {
                        val primaryPhone = prefs.getString("primary_contact_phone", "")?.trim()?.replace("\\s+|-".toRegex(), "") ?: ""
                        val remoteContacts = contactsRes.body()!!.data!!.map { bc ->
                            val phone = bc.telefono ?: "5512345678"
                            val normPhone = phone.replace("\\s+|-".toRegex(), "")
                            val isPrimary = primaryPhone.isNotBlank() && normPhone == primaryPhone
                            ContactData(
                                id = bc.id ?: System.currentTimeMillis().toString(),
                                name = bc.nombre ?: "Contacto",
                                role = bc.relacion ?: "Familiar",
                                phone = phone,
                                isPrimary = isPrimary,
                                isDefault = false
                            )
                        }

                        val currentContacts = _contactsState.value
                        val merged = currentContacts.toMutableList()

                        remoteContacts.forEach { remote ->
                            val remoteNorm = remote.phone.replace("\\s+|-".toRegex(), "")
                            val existing = merged.find { 
                                it.phone.replace("\\s+|-".toRegex(), "") == remoteNorm || 
                                it.name.equals(remote.name, ignoreCase = true) 
                            }
                            if (existing != null) {
                                val index = merged.indexOf(existing)
                                merged[index] = existing.copy(
                                    name = remote.name,
                                    role = remote.role,
                                    phone = remote.phone
                                )
                            } else {
                                merged.add(remote)
                            }
                        }
                        persistContacts(merged)
                    }
                }

                // 4. Eventos / Citas Médicas
                val eventsRes = apiService.getEventos()
                if (eventsRes.isSuccessful && eventsRes.body()?.data != null) {
                    val events = eventsRes.body()!!.data!!
                    prefs.edit().putString("events_json", gson.toJson(events)).apply()
                }

                // 5. Historial Médico
                val historyRes = apiService.getHistorialMedico()
                if (historyRes.isSuccessful && historyRes.body()?.data != null) {
                    val history = historyRes.body()!!.data!!
                    prefs.edit().putString("medical_history_json", gson.toJson(history)).apply()
                }

                // 6. Mediciones y Notificaciones
                val measurementsRes = apiService.getMediciones()
                if (measurementsRes.isSuccessful && measurementsRes.body()?.data != null) {
                    val measurements = measurementsRes.body()!!.data!!
                    prefs.edit().putString("measurements_json", gson.toJson(measurements)).apply()
                }

                cargarNotificaciones()

            } catch (_: Exception) {}
        }
    }

    private fun sendMedicamentosToWatch(context: Context, medications: List<MedicationItemData>) {
        try {
            val json = gson.toJson(medications)
            val putDataReq = PutDataMapRequest.create("/agenda_medicamentos").apply {
                dataMap.putString("medications_json", json)
                dataMap.putLong("timestamp", System.currentTimeMillis())
            }.asPutDataRequest().setUrgent()

            Wearable.getDataClient(context).putDataItem(putDataReq)
        } catch (_: Exception) {}
    }

    fun login(email: String, pass: String, onResult: (Boolean, String?) -> Unit) {
        if (email.isBlank() || pass.isBlank()) {
            onResult(false, "Por favor ingresa correo y contraseña válidos")
            return
        }
        viewModelScope.launch {
            var success = false
            var errorMessage: String? = null

            for (attempt in 1..3) {
                try {
                    val response = apiService.iniciarSesion(LoginRequestDto(email = email, correo = email, password = pass))
                    if (response.isSuccessful && response.body() != null) {
                        val body = response.body()!!
                        val token = body.token_acceso ?: body.token
                        val user = body.usuario ?: body.user
                        if (!token.isNullOrBlank()) {
                            val cleanEmail = (user?.email ?: user?.correo ?: email).lowercase().trim()
                            val userName = user?.nombre ?: user?.name ?: email
                            val userRole = user?.rol ?: user?.role ?: ""
                            val darkModeVal = prefs.getBoolean("dark_mode", false)

                            prefs.edit()
                                .clear()
                                .putBoolean("dark_mode", darkModeVal)
                                .putBoolean("is_logged_in", true)
                                .putString("auth_token", token)
                                .putString("user_email", cleanEmail)
                                .putString("user_name", userName)
                                .putString("user_role", userRole)
                                .commit()
                            _isLoggedIn.value = true
                            syncWithBackend()
                            success = true
                            break
                        } else {
                            errorMessage = body.mensaje ?: body.message ?: "Token no recibido del servidor."
                            break
                        }
                    } else {
                        val errorBodyStr = response.errorBody()?.string()
                        val parsedMsg = parseErrorBody(errorBodyStr) ?: when (response.code()) {
                            401, 422 -> "La contraseña o correo ingresado es incorrecto."
                            else -> "Error HTTP ${response.code()}: ${response.message()}"
                        }
                        errorMessage = parsedMsg
                        break
                    }
                } catch (e: SocketTimeoutException) {
                    if (attempt < 3) {
                        delay(4000L)
                        continue
                    } else {
                        errorMessage = "No se pudo conectar al servidor (backendpulso.onrender.com). El servidor en Render puede estar despertando tras inactividad, por favor intenta nuevamente en unos segundos."
                    }
                } catch (e: ConnectException) {
                    if (attempt < 3) {
                        delay(4000L)
                        continue
                    } else {
                        errorMessage = "No se pudo conectar al servidor (backendpulso.onrender.com). El servidor en Render puede estar despertando tras inactividad, por favor intenta nuevamente en unos segundos."
                    }
                } catch (e: UnknownHostException) {
                    if (attempt < 3) {
                        delay(4000L)
                        continue
                    } else {
                        errorMessage = "No se pudo conectar al servidor (backendpulso.onrender.com). El servidor en Render puede estar despertando tras inactividad, por favor intenta nuevamente en unos segundos."
                    }
                } catch (e: IOException) {
                    if (attempt < 3) {
                        delay(4000L)
                        continue
                    } else {
                        errorMessage = "No se pudo conectar al servidor (backendpulso.onrender.com). El servidor en Render puede estar despertando tras inactividad, por favor intenta nuevamente en unos segundos."
                    }
                } catch (e: Exception) {
                    errorMessage = "Error inesperado: ${e.localizedMessage ?: "Desconocido"}"
                    break
                }
            }

            onResult(success, errorMessage)
        }
    }

    private fun parseErrorBody(errorJson: String?): String? {
        if (errorJson.isNullOrBlank()) return null
        return try {
            val jsonObject = JsonParser.parseString(errorJson).asJsonObject
            if (jsonObject.has("message")) {
                jsonObject.get("message").asString
            } else if (jsonObject.has("mensaje")) {
                jsonObject.get("mensaje").asString
            } else if (jsonObject.has("error")) {
                jsonObject.get("error").asString
            } else if (jsonObject.has("errors")) {
                val errorsObj = jsonObject.get("errors").asJsonObject
                val firstKey = errorsObj.keySet().firstOrNull()
                if (firstKey != null) {
                    val arr = errorsObj.getAsJsonArray(firstKey)
                    if (arr.size() > 0) arr.get(0).asString else null
                } else null
            } else null
        } catch (_: Exception) {
            errorJson
        }
    }

    fun register(name: String, email: String, pass: String): Boolean {
        register(name, email, pass, "") { _, _ -> }
        return true
    }

    fun register(name: String, email: String, pass: String, phone: String = "", onResult: (Boolean, String?) -> Unit = { _, _ -> }) {
        if (name.isBlank() || email.isBlank() || pass.isBlank()) {
            onResult(false, "Por favor completa todos los campos de registro")
            return
        }
        viewModelScope.launch {
            try {
                val response = apiService.registrarUsuario(
                    RegisterRequestDto(
                        nombre = name,
                        name = name,
                        email = email,
                        correo = email,
                        password = pass,
                        telefono = phone,
                        rol = "paciente"
                    )
                )
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val token = body.token_acceso ?: body.token
                    val user = body.usuario ?: body.user
                    if (!token.isNullOrBlank()) {
                        val activeEmail = (user?.email ?: user?.correo ?: email).lowercase().trim()
                        val userName = user?.nombre ?: user?.name ?: name
                        val userRole = user?.rol ?: user?.role ?: "paciente"
                        val darkModeVal = prefs.getBoolean("dark_mode", false)

                        prefs.edit()
                            .clear()
                            .putBoolean("dark_mode", darkModeVal)
                            .putBoolean("is_logged_in", true)
                            .putString("auth_token", token)
                            .putString("user_email", activeEmail)
                            .putString("user_name", userName)
                            .putString("user_role", userRole)
                            .commit()
                        _isLoggedIn.value = true
                        syncWithBackend()
                        onResult(true, null)
                    } else {
                        login(email, pass, onResult)
                    }
                } else {
                    val errorBodyStr = response.errorBody()?.string()
                    val parsedMsg = parseErrorBody(errorBodyStr) ?: when (response.code()) {
                        422 -> "El correo electrónico ya está registrado o los datos son inválidos."
                        else -> "Error en el registro (${response.code()})"
                    }
                    onResult(false, parsedMsg)
                }
            } catch (e: SocketTimeoutException) {
                onResult(false, "No se pudo conectar al servidor (backendpulso.onrender.com). Servidor despertando, intenta nuevamente.")
            } catch (e: ConnectException) {
                onResult(false, "No se pudo conectar al servidor (backendpulso.onrender.com). Servidor despertando, intenta nuevamente.")
            } catch (e: UnknownHostException) {
                onResult(false, "No se pudo conectar al servidor (backendpulso.onrender.com). Sin conexión a internet.")
            } catch (e: Exception) {
                onResult(false, "Error de registro: ${e.localizedMessage ?: "Desconocido"}")
            }
        }
    }

    fun logout() {
        try {
            prefs.edit()
                .putBoolean("is_logged_in", false)
                .remove("auth_token")
                .remove("user_email")
                .remove("user_name")
                .remove("user_role")
                .commit()
        } catch (_: Exception) {}

        _isLoggedIn.value = false
        _medicationsState.value = emptyList()
        _notificationsState.value = emptyList()
        try {
            prefs.edit().remove("medications_json").remove("notifications_json").apply()
        } catch (_: Exception) {}

        if (ApiConfig.USE_BACKEND) {
            viewModelScope.launch {
                try {
                    apiService.cerrarSesion()
                } catch (_: Exception) {}
            }
        }
    }

    fun toggleDarkMode(enabled: Boolean) {
        setDarkMode(enabled)
    }

    fun setDarkMode(enabled: Boolean) {
        _isDarkMode.value = enabled
        prefs.edit().putBoolean("dark_mode", enabled).apply()
    }

    private fun observeRoomAlerts() {
        viewModelScope.launch {
            try {
                alertDao?.getAllAlerts()?.collect { entities ->
                    _alertHistoryState.value = entities.map { it.toRecord() }
                }
            } catch (e: Exception) {
                // Ignore if DB read fails
            }
        }
    }

    fun updateAlertSettings(newSettings: AlertSettings) {
        _alertSettingsState.value = newSettings
        evaluateAlerts()
    }

    fun setPrimaryContact(contactId: String) {
        isUpdatingPrimaryContact = true
        val updated = _contactsState.value.map { c ->
            val isEmergencyService = c.isDefault || c.name.contains("Emergencia", ignoreCase = true) || c.phone.replace(Regex("\\D"), "") == "911"
            c.copy(isPrimary = !isEmergencyService && c.id == contactId)
        }
        persistContacts(updated)

        val primary = updated.find { it.isPrimary }
        if (primary != null) {
            val normPhone = primary.phone.replace(Regex("\\D"), "")
            prefs.edit().putString("primary_contact_phone", normPhone).apply()

            val emailUsuario = prefs.getString("user_email", "ivan@pulso.com")?.trim()?.lowercase() ?: "ivan@pulso.com"
            if (ApiConfig.USE_BACKEND) {
                viewModelScope.launch {
                    try {
                        apiService.actualizarContactoPrincipal(
                            email = emailUsuario,
                            body = mapOf(
                                "nombre" to primary.name,
                                "parentesco" to primary.role,
                                "telefono" to primary.phone
                            )
                        )
                    } catch (e: Exception) {
                        Log.e("PULSO_SYNC", "Error actualizando contacto principal: ${e.message}")
                    } finally {
                        delay(3000L)
                        isUpdatingPrimaryContact = false
                    }
                }
            } else {
                viewModelScope.launch {
                    delay(3000L)
                    isUpdatingPrimaryContact = false
                }
            }
        } else {
            isUpdatingPrimaryContact = false
        }
    }

    fun addContact(contact: ContactData) {
        val updated = if (contact.isPrimary) {
            _contactsState.value.map { it.copy(isPrimary = false) } + contact
        } else {
            _contactsState.value + contact
        }
        persistContacts(updated)

        if (ApiConfig.USE_BACKEND) {
            viewModelScope.launch {
                try {
                    apiService.createContacto(
                        BackendContactDto(
                            id = contact.id,
                            nombre = contact.name,
                            relacion = contact.role,
                            telefono = contact.phone
                        )
                    )
                } catch (_: Exception) {}
            }
        }
    }

    fun removeContact(contactId: String) {
        val updated = _contactsState.value.filter { it.id != contactId }
        persistContacts(updated)

        if (ApiConfig.USE_BACKEND) {
            viewModelScope.launch {
                try {
                    apiService.deleteContacto(contactId)
                } catch (_: Exception) {}
            }
        }
    }

    private fun mergeWatchWithHealthState(baseState: HealthDataState): HealthDataState {
        val watchData = WatchSyncHelper.watchTelemetryFlow.value ?: WatchSyncHelper.loadCachedTelemetry(getApplication())
        val prefs = getApplication<Application>().getSharedPreferences("pulso_watch_cache", Context.MODE_PRIVATE)
        val savedBpm = prefs.getInt("bpm", -1)
        val savedBat = prefs.getInt("bateria", -1)

        val hasWatchData = watchData != null && (watchData.bpm != null || watchData.spo2 != null || watchData.bateria != null || watchData.pasos != null || watchData.timestamp > 0)
        val hasLocalCache = savedBpm > 0 || savedBat >= 0

        if (hasWatchData || hasLocalCache) {
            val syncTime = if ((watchData?.timestamp ?: 0L) > 0L) Instant.ofEpochMilli(watchData!!.timestamp) else (baseState.lastSyncTime ?: Instant.now())
            val bpmVal = watchData?.bpm?.toLong() ?: savedBpm.takeIf { it > 0 }?.toLong() ?: baseState.latestHeartRate
            val batVal = watchData?.bateria ?: savedBat.takeIf { it >= 0 } ?: baseState.latestBatteryPercent
            val spo2Val = watchData?.spo2?.toDouble() ?: baseState.latestSpO2
            val stepsVal = maxOf(baseState.totalStepsPeriod, watchData?.pasos?.toLong() ?: 0L)

            val hrPoints = if (baseState.heartRatePoints.isEmpty() && bpmVal != null) {
                listOf(HeartRatePoint(syncTime, bpmVal))
            } else {
                baseState.heartRatePoints
            }

            val spo2Readings = if (baseState.spo2Readings.isEmpty() && spo2Val != null) {
                listOf(SpO2Reading(syncTime, spo2Val))
            } else {
                baseState.spo2Readings
            }

            return baseState.copy(
                isSdkAvailable = true,
                hasAllPermissions = true,
                isLoading = false,
                lastSyncTime = syncTime,
                connectedDeviceName = watchData?.modeloReloj?.takeIf { it.isNotBlank() } ?: "Galaxy Watch 6",
                latestHeartRate = bpmVal,
                heartRatePoints = hrPoints,
                latestBatteryPercent = batVal,
                latestSpO2 = spo2Val,
                spo2Readings = spo2Readings,
                totalStepsPeriod = stepsVal
            )
        }
        return baseState
    }

    fun checkSdkAndPermissions() {
        viewModelScope.launch {
            try {
                _healthDataState.value = _healthDataState.value.copy(isLoading = true)
                val state = repository.readHealthData(_healthDataState.value.selectedRange)
                val mergedState = mergeWatchWithHealthState(state)
                _healthDataState.value = mergedState
                evaluateAlerts()

                if (ApiConfig.USE_BACKEND && mergedState.latestHeartRate != null) {
                    try {
                        apiService.createMedicion(
                            MeasurementDto(
                                id = null,
                                tipo_medicion = "frecuencia_cardiaca",
                                valor = mergedState.latestHeartRate.toDouble(),
                                unidad = "BPM",
                                notas = "Lectura automática Health Connect",
                                fecha_hora = Instant.now().toString()
                            )
                        )
                    } catch (_: Exception) {}
                }
            } catch (e: Exception) {
                _healthDataState.value = HealthDataState(isLoading = false, errorMessage = e.localizedMessage)
            }
        }
    }

    fun selectHealthRange(range: HealthRange) {
        viewModelScope.launch {
            try {
                _healthDataState.value = _healthDataState.value.copy(selectedRange = range, isLoading = true)
                val state = repository.readHealthData(range)
                val mergedState = mergeWatchWithHealthState(state)
                _healthDataState.value = mergedState
                evaluateAlerts()
            } catch (e: Exception) {
                _healthDataState.value = HealthDataState(isLoading = false, errorMessage = e.localizedMessage)
            }
        }
    }

    private fun evaluateAlerts() {
        try {
            val currentList = _alertHistoryState.value
            val updatedHistory = alertEvaluator.evaluate(
                healthState = _healthDataState.value,
                settings = _alertSettingsState.value,
                primaryContactPhone = primaryContact.value?.phone,
                currentHistory = currentList
            )

            if (updatedHistory.size > currentList.size) {
                val newlyAdded = updatedHistory.filter { newRec -> currentList.none { it.id == newRec.id } }
                viewModelScope.launch {
                    try {
                        newlyAdded.forEach { record ->
                            alertDao?.insertAlert(AlertEntity.fromRecord(record))
                            enviarNotificacionBackend(
                                titulo = record.title,
                                mensaje = record.message,
                                tipo = "alerta",
                                modulo = "emergencia",
                                recordatorioKey = "alert_${record.id}"
                            )
                        }
                    } catch (e: Exception) {
                        // Ignore DB write error
                    }
                }
            }
        } catch (e: Exception) {
            // Ignore
        }
    }

    fun refreshHealthData() {
        checkSdkAndPermissions()
        syncWithBackend()
    }

    private fun schedulePeriodicSync() {
        // Stats/sync
    }

    val healthConnectPermissions get() = repository.PERMISSIONS

    private val _targetModule = MutableStateFlow<String?>(null)
    val targetModule: StateFlow<String?> = _targetModule.asStateFlow()

    fun navigateToModule(module: String?) {
        _targetModule.value = module
    }
}
