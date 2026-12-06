package com.example.pulsoappmovil.data

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import com.example.pulsoappmovil.ui.screens.ContactData
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices

class LocationSmsManager(private val context: Context) {

    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    fun sendEmergencySms(
        targetPhone: String,
        patientName: String = "Don Carlos",
        fallbackAddress: String = "Sin notas adicionales",
        onComplete: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val cleanPhone = targetPhone.filter { it.isDigit() || it == '+' }

        val hasFineLoc = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarseLoc = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

        if (hasFineLoc || hasCoarseLoc) {
            try {
                fusedLocationClient.lastLocation
                    .addOnSuccessListener { location ->
                        val locationUrl = if (location != null) {
                            "https://maps.google.com/?q=${location.latitude},${location.longitude}"
                        } else null
                        dispatchSms(cleanPhone, patientName, locationUrl, fallbackAddress, onComplete)
                    }
                    .addOnFailureListener {
                        dispatchSms(cleanPhone, patientName, null, fallbackAddress, onComplete)
                    }
            } catch (_: Exception) {
                dispatchSms(cleanPhone, patientName, null, fallbackAddress, onComplete)
            }
        } else {
            dispatchSms(cleanPhone, patientName, null, fallbackAddress, onComplete)
        }
    }

    fun sendEmergencySmsToAll(
        patientName: String = "Don Carlos",
        fallbackAddress: String = "Sin notas adicionales",
        contacts: List<ContactData> = emptyList()
    ) {
        val hasFineLoc = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarseLoc = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

        if (hasFineLoc || hasCoarseLoc) {
            try {
                fusedLocationClient.lastLocation
                    .addOnSuccessListener { location ->
                        val locationUrl = if (location != null) {
                            "https://maps.google.com/?q=${location.latitude},${location.longitude}"
                        } else null
                        dispatchSmsToAll(patientName, locationUrl, fallbackAddress, contacts)
                    }
                    .addOnFailureListener {
                        dispatchSmsToAll(patientName, null, fallbackAddress, contacts)
                    }
            } catch (_: Exception) {
                dispatchSmsToAll(patientName, null, fallbackAddress, contacts)
            }
        } else {
            dispatchSmsToAll(patientName, null, fallbackAddress, contacts)
        }
    }

    private fun dispatchSmsToAll(
        patientName: String,
        locationUrl: String?,
        fallbackAddress: String,
        contacts: List<ContactData>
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

        val hasSmsPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED
        if (!hasSmsPerm) return

        val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(SmsManager::class.java)
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        }

        contacts.forEach { contact ->
            val phone = contact.phone.filter { it.isDigit() || it == '+' }
            if (phone.isNotBlank() && phone != "911") {
                try {
                    smsManager.sendTextMessage(phone, null, message, null, null)
                } catch (_: Exception) {}
            }
        }
    }

    private fun dispatchSms(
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

        val hasSmsPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED

        if (hasSmsPerm) {
            try {
                val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.getSystemService(SmsManager::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    SmsManager.getDefault()
                }
                smsManager.sendTextMessage(phone, null, message, null, null)
                onComplete(true, "SMS enviado directamente a $phone")
                return
            } catch (e: Exception) {
                // Fallback a app de SMS
            }
        }

        // Fallback: Lanzar app predeterminada de mensajes
        try {
            val uri = Uri.parse("smsto:$phone")
            val smsIntent = Intent(Intent.ACTION_SENDTO, uri).apply {
                putExtra("sms_body", message)
                putExtra(Intent.EXTRA_TEXT, message)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(smsIntent)
            onComplete(true, "Abriendo app de mensajes para enviar SMS a $phone")
        } catch (e: Exception) {
            try {
                val uri = Uri.parse("sms:$phone?body=${Uri.encode(message)}")
                val smsIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(smsIntent)
                onComplete(true, "Abriendo app de mensajes para $phone")
            } catch (ex: Exception) {
                onComplete(false, "No se pudo abrir la app de SMS")
            }
        }
    }
}
