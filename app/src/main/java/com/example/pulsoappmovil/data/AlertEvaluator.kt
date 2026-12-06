package com.example.pulsoappmovil.data

import android.content.Context
import java.time.Instant
import java.time.LocalTime
import java.util.concurrent.ConcurrentHashMap

class AlertEvaluator(private val context: Context) {

    private val notificationManager = AlertNotificationManager(context)
    private val lastAlertTimeMap = ConcurrentHashMap<AlertType, Instant>()
    private val cooldownMinutes = 15L // 15 minutos de enfriamiento entre avisos del mismo tipo

    fun evaluate(
        healthState: HealthDataState,
        settings: AlertSettings,
        primaryContactPhone: String?,
        currentHistory: List<AlertLogRecord>
    ): List<AlertLogRecord> {
        val newHistory = currentHistory.toMutableList()
        val now = Instant.now()
        val localTime = LocalTime.now()
        val currentHour = localTime.hour

        // Quiet mode check
        val isQuietHours = if (settings.quietModeEnabled) {
            if (settings.quietFromHour > settings.quietToHour) {
                currentHour >= settings.quietFromHour || currentHour < settings.quietToHour
            } else {
                currentHour in settings.quietFromHour until settings.quietToHour
            }
        } else false

        // 1. High Heart Rate
        val latestHr = healthState.latestHeartRate
        if (settings.hrAlertEnabled && latestHr != null && latestHr > settings.maxHeartRate) {
            val isCritical = latestHr >= (settings.maxHeartRate + 20)
            if (!isQuietHours || isCritical) {
                if (shouldTrigger(AlertType.HEART_RATE_HIGH, now)) {
                    val title = "⚠️ ¡Frecuencia Cardíaca Elevada!"
                    val message = "Frecuencia registrada: $latestHr BPM (Máximo permitido: ${settings.maxHeartRate} BPM)."
                    notificationManager.sendAlertNotification(1001, title, message, primaryContactPhone)
                    lastAlertTimeMap[AlertType.HEART_RATE_HIGH] = now

                    newHistory.add(
                        AlertLogRecord(
                            id = System.currentTimeMillis().toString(),
                            timestamp = now,
                            title = title,
                            message = message,
                            type = AlertType.HEART_RATE_HIGH,
                            severity = if (isCritical) AlertSeverity.CRITICAL else AlertSeverity.WARNING
                        )
                    )
                }
            }
        }

        // 2. Low Heart Rate
        if (settings.hrAlertEnabled && latestHr != null && latestHr < settings.minHeartRate) {
            val isCritical = latestHr <= (settings.minHeartRate - 10)
            if (!isQuietHours || isCritical) {
                if (shouldTrigger(AlertType.HEART_RATE_LOW, now)) {
                    val title = "⚠️ Frecuencia Cardíaca Baja"
                    val message = "Frecuencia registrada: $latestHr BPM (Mínimo permitido: ${settings.minHeartRate} BPM)."
                    notificationManager.sendAlertNotification(1002, title, message, primaryContactPhone)
                    lastAlertTimeMap[AlertType.HEART_RATE_LOW] = now

                    newHistory.add(
                        AlertLogRecord(
                            id = System.currentTimeMillis().toString(),
                            timestamp = now,
                            title = title,
                            message = message,
                            type = AlertType.HEART_RATE_LOW,
                            severity = if (isCritical) AlertSeverity.CRITICAL else AlertSeverity.WARNING
                        )
                    )
                }
            }
        }

        // 3. Low SpO2
        val latestSpO2 = healthState.latestSpO2
        if (settings.lowSpO2AlertEnabled && latestSpO2 != null && latestSpO2 < settings.minSpO2) {
            val isCritical = latestSpO2 < 90.0
            if (!isQuietHours || isCritical) {
                if (shouldTrigger(AlertType.SPO2_LOW, now)) {
                    val title = "🚨 Oxígeno en Sangre Bajo (SpO₂)"
                    val message = "Nivel de SpO₂ registrado: %.1f%% (Mínimo configurado: %d%%).".format(latestSpO2, settings.minSpO2)
                    notificationManager.sendAlertNotification(1003, title, message, primaryContactPhone)
                    lastAlertTimeMap[AlertType.SPO2_LOW] = now

                    newHistory.add(
                        AlertLogRecord(
                            id = System.currentTimeMillis().toString(),
                            timestamp = now,
                            title = title,
                            message = message,
                            type = AlertType.SPO2_LOW,
                            severity = if (isCritical) AlertSeverity.CRITICAL else AlertSeverity.WARNING
                        )
                    )
                }
            }
        }

        // 4. Low Battery
        val battery = healthState.latestBatteryPercent
        if (settings.lowBatteryEnabled && battery != null && battery < settings.lowBatteryPercent) {
            if (!isQuietHours) {
                if (shouldTrigger(AlertType.LOW_BATTERY, now)) {
                    val title = "🔋 Batería Baja del Smartwatch"
                    val message = "Nivel de batería del reloj: $battery% (Conecta el cargador)."
                    notificationManager.sendAlertNotification(1004, title, message, primaryContactPhone)
                    lastAlertTimeMap[AlertType.LOW_BATTERY] = now

                    newHistory.add(
                        AlertLogRecord(
                            id = System.currentTimeMillis().toString(),
                            timestamp = now,
                            title = title,
                            message = message,
                            type = AlertType.LOW_BATTERY,
                            severity = AlertSeverity.INFO
                        )
                    )
                }
            }
        }

        return newHistory
    }

    private fun shouldTrigger(type: AlertType, now: Instant): Boolean {
        val lastTime = lastAlertTimeMap[type] ?: return true
        return lastTime.plusSeconds(cooldownMinutes * 60).isBefore(now)
    }
}
