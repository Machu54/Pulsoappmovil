package com.example.pulsoappmovil.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.pulsoappmovil.MainActivity

object NotificationHelper {
    fun cleanEmojis(text: String?): String {
        if (text.isNullOrBlank()) return ""
        return text
            .replace("💊", "")
            .replace("📅", "")
            .replace("🚨", "")
            .replace("⏰", "")
            .replace("✅", "")
            .replace("⚠️", "")
            .replace("💊", "")
            .trim()
    }

    fun crearPendingIntentDestino(context: Context?, modulo: String?, titulo: String): PendingIntent {
        val ctx = context ?: throw IllegalArgumentException("Context cannot be null")
        val cleanTitle = cleanEmojis(titulo).lowercase()
        val m = (modulo ?: "").lowercase()
        val destino = when {
            m == "citas" || cleanTitle.contains("cita") || cleanTitle.contains("consulta") || cleanTitle.contains("recordatorio") || cleanTitle.contains("evento") -> "inicio"
            m == "medicamentos" || cleanTitle.contains("medicamento") || cleanTitle.contains("tomar") || cleanTitle.contains("dosis") || cleanTitle.contains("toma") -> "medicamentos"
            m == "emergencia" || cleanTitle.contains("sos") || cleanTitle.contains("emergencia") || cleanTitle.contains("alerta") -> "emergencia"
            m == "mediciones" || cleanTitle.contains("presión") || cleanTitle.contains("glucosa") || cleanTitle.contains("frecuencia") || cleanTitle.contains("oxígeno") || cleanTitle.contains("latidos") -> "salud"
            else -> "inicio"
        }

        val intent = Intent(ctx, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("destino_modulo", destino)
        }
        return PendingIntent.getActivity(
            ctx,
            destino.hashCode() + System.currentTimeMillis().toInt() + (0..1000).random(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun deduceModulo(moduloField: String?, titulo: String?, mensaje: String? = null): String {
        val cleanTitle = cleanEmojis(titulo).lowercase()
        val m = (moduloField ?: "").lowercase()
        return when {
            m == "citas" || cleanTitle.contains("cita") || cleanTitle.contains("consulta") || cleanTitle.contains("recordatorio") || cleanTitle.contains("evento") -> "inicio"
            m == "medicamentos" || cleanTitle.contains("medicamento") || cleanTitle.contains("tomar") || cleanTitle.contains("dosis") || cleanTitle.contains("toma") -> "medicamentos"
            m == "emergencia" || cleanTitle.contains("sos") || cleanTitle.contains("emergencia") || cleanTitle.contains("alerta") -> "emergencia"
            m == "mediciones" || cleanTitle.contains("presión") || cleanTitle.contains("glucosa") || cleanTitle.contains("frecuencia") || cleanTitle.contains("oxígeno") || cleanTitle.contains("latidos") -> "salud"
            else -> "inicio"
        }
    }

    fun createNotificationPendingIntent(context: Context, modulo: String): PendingIntent {
        return crearPendingIntentDestino(context, modulo, "")
    }
}
