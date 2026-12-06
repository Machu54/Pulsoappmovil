package com.example.pulsoappmovil.data.room

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.pulsoappmovil.data.AlertLogRecord
import com.example.pulsoappmovil.data.AlertSeverity
import com.example.pulsoappmovil.data.AlertType
import java.time.Instant

@Entity(tableName = "alert_history")
data class AlertEntity(
    @PrimaryKey
    val id: String,
    val timestampEpoch: Long,
    val title: String,
    val message: String,
    val type: String,
    val severity: String,
    val isResolved: Boolean
) {
    fun toRecord(): AlertLogRecord {
        return AlertLogRecord(
            id = id,
            timestamp = Instant.ofEpochMilli(timestampEpoch),
            title = title,
            message = message,
            type = try { AlertType.valueOf(type) } catch (e: Exception) { AlertType.HEART_RATE_HIGH },
            severity = try { AlertSeverity.valueOf(severity) } catch (e: Exception) { AlertSeverity.WARNING },
            isResolved = isResolved
        )
    }

    companion object {
        fun fromRecord(record: AlertLogRecord): AlertEntity {
            return AlertEntity(
                id = record.id,
                timestampEpoch = record.timestamp.toEpochMilli(),
                title = record.title,
                message = record.message,
                type = record.type.name,
                severity = record.severity.name,
                isResolved = record.isResolved
            )
        }
    }
}
