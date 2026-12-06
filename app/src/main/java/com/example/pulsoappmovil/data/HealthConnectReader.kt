package com.example.pulsoappmovil.data

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant
import java.time.temporal.ChronoUnit

class HealthConnectReader(private val context: Context) {

    private val healthConnectClient by lazy {
        try {
            HealthConnectClient.getOrCreate(context)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun readLatestMetrics(): WatchTelemetryData? {
        val client = healthConnectClient ?: return null
        try {
            val endTime = Instant.now()
            val startTime = endTime.minus(1, ChronoUnit.DAYS)
            val timeFilter = TimeRangeFilter.between(startTime, endTime)

            var latestBpm = 0
            var latestSpo2 = 0
            var totalSteps = 0

            try {
                val hrResponse = client.readRecords(
                    ReadRecordsRequest(HeartRateRecord::class, timeRangeFilter = timeFilter)
                )
                val sample = hrResponse.records.lastOrNull()?.samples?.lastOrNull()
                if (sample != null) {
                    latestBpm = sample.beatsPerMinute.toInt()
                }
            } catch (_: Exception) {}

            try {
                val spo2Response = client.readRecords(
                    ReadRecordsRequest(OxygenSaturationRecord::class, timeRangeFilter = timeFilter)
                )
                val record = spo2Response.records.lastOrNull()
                if (record != null) {
                    latestSpo2 = record.percentage.value.toInt()
                }
            } catch (_: Exception) {}

            try {
                val stepsResponse = client.readRecords(
                    ReadRecordsRequest(StepsRecord::class, timeRangeFilter = timeFilter)
                )
                totalSteps = stepsResponse.records.sumOf { it.count.toInt() }
            } catch (_: Exception) {}

            if (latestBpm > 0 || latestSpo2 > 0 || totalSteps > 0) {
                return WatchTelemetryData(
                    bpm = latestBpm,
                    spo2 = latestSpo2,
                    pasos = totalSteps,
                    bateria = 90,
                    modeloReloj = "Health Connect App",
                    timestamp = System.currentTimeMillis()
                )
            }
        } catch (_: Exception) {}
        return null
    }
}
