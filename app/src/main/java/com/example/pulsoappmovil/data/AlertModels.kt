package com.example.pulsoappmovil.data

import java.time.Instant

enum class AlertType {
    HEART_RATE_HIGH,
    HEART_RATE_LOW,
    SPO2_LOW,
    LOW_BATTERY,
    FALL_DETECTED
}

enum class AlertSeverity {
    CRITICAL,
    WARNING,
    INFO
}

data class AlertSettings(
    val minHeartRate: Int = 50,
    val maxHeartRate: Int = 120,
    val minSpO2: Int = 94,
    val lowBatteryPercent: Int = 20,
    val hrAlertEnabled: Boolean = true,
    val fallDetectionEnabled: Boolean = true,
    val lowBatteryEnabled: Boolean = true,
    val lowSpO2AlertEnabled: Boolean = true,
    val medRemindersEnabled: Boolean = true,
    val quietModeEnabled: Boolean = false,
    val quietFromHour: Int = 22, // 10:00 p.m.
    val quietToHour: Int = 7     // 7:00 a.m.
)

data class AlertLogRecord(
    val id: String,
    val timestamp: Instant,
    val title: String,
    val message: String,
    val type: AlertType,
    val severity: AlertSeverity,
    val isResolved: Boolean = false
)
