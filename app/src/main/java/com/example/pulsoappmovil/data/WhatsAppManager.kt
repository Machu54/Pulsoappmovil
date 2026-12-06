package com.example.pulsoappmovil.data

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices

class WhatsAppManager(private val context: Context) {

    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    fun sendEmergencyWhatsApp(
        targetPhone: String,
        patientName: String = "Don Carlos",
        fallbackAddress: String = "Sin notas adicionales",
        onComplete: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val rawDigits = targetPhone.filter { it.isDigit() }
        val formattedPhone = when {
            rawDigits.length == 10 -> "52$rawDigits"
            rawDigits.length == 12 && rawDigits.startsWith("52") -> rawDigits
            else -> rawDigits
        }

        val hasFineLoc = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarseLoc = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

        if (hasFineLoc || hasCoarseLoc) {
            try {
                fusedLocationClient.lastLocation
                    .addOnSuccessListener { location ->
                        val locationUrl = if (location != null) {
                            "https://maps.google.com/?q=${location.latitude},${location.longitude}"
                        } else null
                        dispatchWhatsApp(formattedPhone, patientName, locationUrl, fallbackAddress, onComplete)
                    }
                    .addOnFailureListener {
                        dispatchWhatsApp(formattedPhone, patientName, null, fallbackAddress, onComplete)
                    }
            } catch (e: Exception) {
                dispatchWhatsApp(formattedPhone, patientName, null, fallbackAddress, onComplete)
            }
        } else {
            dispatchWhatsApp(formattedPhone, patientName, null, fallbackAddress, onComplete)
        }
    }

    private fun dispatchWhatsApp(
        phone: String,
        patientName: String,
        locationUrl: String?,
        fallbackAddress: String,
        onComplete: (Boolean, String) -> Unit
    ) {
        val message = buildString {
            append("¡ALERTA DE EMERGENCIA PULSO! $patientName necesita asistencia médica inmediata. ")
            if (locationUrl != null) {
                append("Ubicación GPS en tiempo real: $locationUrl ")
            }
            if (fallbackAddress.isNotBlank()) {
                append("(Notas: $fallbackAddress).")
            }
        }

        try {
            val url = "https://wa.me/$phone?text=${Uri.encode(message)}"
            val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }

            val pm = context.packageManager
            val isWhatsappInstalled = try {
                pm.getPackageInfo("com.whatsapp", 0)
                true
            } catch (_: Exception) {
                try {
                    pm.getPackageInfo("com.whatsapp.w4b", 0)
                    true
                } catch (_: Exception) {
                    false
                }
            }

            if (isWhatsappInstalled) {
                try {
                    waIntent.setPackage("com.whatsapp")
                    context.startActivity(waIntent)
                } catch (_: Exception) {
                    waIntent.setPackage("com.whatsapp.w4b")
                    context.startActivity(waIntent)
                }
            } else {
                context.startActivity(waIntent)
            }

            onComplete(true, "Abriendo WhatsApp para enviar alerta a +$phone")
        } catch (e: Exception) {
            Toast.makeText(context, "No se pudo abrir WhatsApp. Verifica que la aplicación esté instalada.", Toast.LENGTH_LONG).show()
            onComplete(false, "WhatsApp no está instalado")
        }
    }
}
