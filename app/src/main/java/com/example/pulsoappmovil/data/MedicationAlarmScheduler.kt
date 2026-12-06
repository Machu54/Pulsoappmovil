package com.example.pulsoappmovil.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.pulsoappmovil.ui.screens.MedicationItemData
import java.util.Calendar

object MedicationAlarmScheduler {

    fun scheduleAlarm(context: Context, med: MedicationItemData, patientName: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val intent = Intent(context, MedicationAlarmReceiver::class.java).apply {
            putExtra("MED_ID", med.id)
            putExtra("MED_NAME", med.name)
            putExtra("MED_DOSE", med.dose)
            putExtra("MED_NOTE", med.note)
            putExtra("PATIENT_NAME", patientName)
            putExtra("MED_TIME", med.time)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            med.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val timeParts = med.time.split(" ")
        val clockStr = timeParts.getOrNull(0) ?: "08:00"
        val amPm = timeParts.getOrNull(1) ?: "AM"

        var hour = clockStr.substringBefore(":").toIntOrNull() ?: 8
        val minute = clockStr.substringAfter(":").toIntOrNull() ?: 0

        if (amPm.equals("PM", ignoreCase = true) && hour < 12) {
            hour += 12
        } else if (amPm.equals("AM", ignoreCase = true) && hour == 12) {
            hour = 0
        }

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)

            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            }
        } catch (_: Exception) {
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        }
    }

    fun cancelAlarm(context: Context, medId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, MedicationAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            medId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}
