package com.example.pulsoappmovil.data

import java.time.Instant

enum class HealthRange {
    DAY,    // Día
    WEEK,   // Semana
    MONTH   // Mes
}

data class PatientProfile(
    val name: String = "Don Carlos",
    val age: Int = 72,
    val bloodType: String = "O+",
    val conditions: String = "Diabetes tipo 2, Hipertensión"
)

data class HeartRatePoint(
    val time: Instant,
    val bpm: Long
)

data class SpO2Reading(
    val time: Instant,
    val percentage: Double
)

data class StepDayData(
    val dayLabel: String, // ej. "Lun", "Mar", "Mié", etc.
    val steps: Long
)

data class SleepData(
    val totalMinutes: Long,
    val scoreText: String, // ej. "78/100 Bueno"
    val deepMinutes: Long,
    val lightMinutes: Long,
    val remMinutes: Long
)

data class HealthDataState(
    val isSdkAvailable: Boolean = false,
    val isProviderUpdateRequired: Boolean = false,
    val hasAllPermissions: Boolean = false,
    val isLoading: Boolean = false,
    val lastSyncTime: Instant? = null,
    val connectedDeviceName: String? = null, // Nombre del smartwatch conectado (automático)
    val latestHeartRate: Long? = null,
    val heartRatePoints: List<HeartRatePoint> = emptyList(),
    val latestBatteryPercent: Int? = null,
    val latestSpO2: Double? = null,
    val spo2Readings: List<SpO2Reading> = emptyList(),
    val totalStepsPeriod: Long = 0,
    val stepsByDay: List<StepDayData> = emptyList(),
    val sleepData: SleepData? = null,
    val selectedRange: HealthRange = HealthRange.WEEK,
    val errorMessage: String? = null
)
