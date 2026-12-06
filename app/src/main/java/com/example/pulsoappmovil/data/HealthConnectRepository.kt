package com.example.pulsoappmovil.data

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

class HealthConnectRepository(private val context: Context) {

    val PERMISSIONS = setOf(
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(OxygenSaturationRecord::class),
        HealthPermission.getReadPermission(StepsRecord::class)
    )

    fun getSdkStatus(): Int {
        return try {
            HealthConnectClient.getSdkStatus(context)
        } catch (e: Exception) {
            HealthConnectClient.SDK_UNAVAILABLE
        }
    }

    private fun getClient(): HealthConnectClient? {
        return try {
            if (getSdkStatus() == HealthConnectClient.SDK_AVAILABLE) {
                HealthConnectClient.getOrCreate(context)
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    suspend fun hasAllPermissions(): Boolean {
        return try {
            val client = getClient() ?: return false
            val granted = client.permissionController.getGrantedPermissions()
            granted.containsAll(PERMISSIONS)
        } catch (e: Exception) {
            false
        }
    }

    suspend fun readHealthData(range: HealthRange = HealthRange.WEEK): HealthDataState {
        val sdkStatus = getSdkStatus()
        val isAvailable = sdkStatus == HealthConnectClient.SDK_AVAILABLE
        val isUpdateRequired = sdkStatus == HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED

        if (!isAvailable) {
            return HealthDataState(
                isSdkAvailable = false,
                isProviderUpdateRequired = isUpdateRequired,
                hasAllPermissions = false,
                selectedRange = range,
                errorMessage = if (isUpdateRequired) "Se requiere instalar o actualizar Health Connect" else "Health Connect no está disponible en este dispositivo"
            )
        }

        val client = getClient() ?: return HealthDataState(
            isSdkAvailable = false,
            isProviderUpdateRequired = isUpdateRequired,
            hasAllPermissions = false,
            selectedRange = range
        )

        val hasPerms = hasAllPermissions()
        if (!hasPerms) {
            return HealthDataState(
                isSdkAvailable = true,
                isProviderUpdateRequired = false,
                hasAllPermissions = false,
                selectedRange = range
            )
        }

        val now = Instant.now()
        val startTime = when (range) {
            HealthRange.DAY -> now.minus(24, ChronoUnit.HOURS)
            HealthRange.WEEK -> now.minus(7, ChronoUnit.DAYS)
            HealthRange.MONTH -> now.minus(30, ChronoUnit.DAYS)
        }

        return try {
            val timeFilter = TimeRangeFilter.between(startTime, now)

            // 1. Heart Rate
            val hrResponse = client.readRecords(
                ReadRecordsRequest(
                    recordType = HeartRateRecord::class,
                    timeRangeFilter = timeFilter
                )
            )

            val hrPoints = mutableListOf<HeartRatePoint>()
            hrResponse.records.forEach { record ->
                record.samples.forEach { sample ->
                    hrPoints.add(HeartRatePoint(sample.time, sample.beatsPerMinute))
                }
            }

            // 2. Oxygen Saturation (SpO2)
            val spo2Response = client.readRecords(
                ReadRecordsRequest(
                    recordType = OxygenSaturationRecord::class,
                    timeRangeFilter = timeFilter
                )
            )

            val spo2Readings = spo2Response.records.map { record ->
                SpO2Reading(record.time, record.percentage.value)
            }

            val latestHr = hrPoints.lastOrNull()?.bpm
            val latestSpO2 = spo2Readings.lastOrNull()?.percentage

            // 3. Steps
            val stepsResponse = client.readRecords(
                ReadRecordsRequest(
                    recordType = StepsRecord::class,
                    timeRangeFilter = timeFilter
                )
            )

            val totalSteps = stepsResponse.records.sumOf { it.count }
            val stepsByDayMap = mutableMapOf<String, Long>()

            val zoneId = ZoneId.systemDefault()
            stepsResponse.records.forEach { record ->
                val dayLabel = record.startTime.atZone(zoneId).dayOfWeek
                    .getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("es"))
                    .replaceFirstChar { it.uppercase() }
                stepsByDayMap[dayLabel] = (stepsByDayMap[dayLabel] ?: 0L) + record.count
            }

            val stepsByDayList = stepsByDayMap.map { (day, count) ->
                StepDayData(day, count)
            }

            HealthDataState(
                isSdkAvailable = true,
                isProviderUpdateRequired = false,
                hasAllPermissions = true,
                isLoading = false,
                lastSyncTime = now,
                connectedDeviceName = if (hrPoints.isNotEmpty() || spo2Readings.isNotEmpty()) "Galaxy Watch 6" else null,
                latestHeartRate = latestHr,
                heartRatePoints = hrPoints,
                latestBatteryPercent = null,
                latestSpO2 = latestSpO2,
                spo2Readings = spo2Readings,
                totalStepsPeriod = totalSteps,
                stepsByDay = stepsByDayList,
                sleepData = null,
                selectedRange = range
            )
        } catch (e: Exception) {
            HealthDataState(
                isSdkAvailable = true,
                hasAllPermissions = true,
                selectedRange = range,
                errorMessage = "Error al leer datos de Health Connect: ${e.localizedMessage}"
            )
        }
    }
}
