package com.example.pulsoappmovil.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.pulsoappmovil.data.AlertLogRecord
import com.example.pulsoappmovil.data.AlertSeverity
import com.example.pulsoappmovil.data.LocationSmsManager
import com.example.pulsoappmovil.data.PatientProfile
import com.example.pulsoappmovil.data.WatchSyncHelper
import com.example.pulsoappmovil.data.WhatsAppManager
import com.example.pulsoappmovil.ui.theme.*
import java.text.SimpleDateFormat
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

@Composable
fun EmergencyScreen(
    primaryContact: ContactData? = null,
    patientProfile: PatientProfile = PatientProfile(),
    contactsList: List<ContactData> = emptyList(),
    alertHistoryList: List<AlertLogRecord> = emptyList(),
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    var showDetailDialog by remember { mutableStateOf(false) }

    val contactName = primaryContact?.name ?: "Familiar Principal"
    val contactRole = primaryContact?.role ?: "Contacto de emergencia"
    val contactPhone = primaryContact?.phone ?: "5512345678"

    val locationSmsManager = remember { LocationSmsManager(context) }
    val whatsappManager = remember { WhatsAppManager(context) }
    var smsStatusMessage by remember { mutableStateOf<String?>(null) }

    val timeFormatter = remember {
        DateTimeFormatter.ofPattern("hh:mm a").withZone(ZoneId.systemDefault())
    }

    val activeCriticalAlert = alertHistoryList.lastOrNull { it.severity == AlertSeverity.CRITICAL }
    val activeEmergency by WatchSyncHelper.activeEmergencyFlow.collectAsState()

    fun executeSms() {
        whatsappManager.sendEmergencyWhatsApp(
            targetPhone = contactPhone,
            patientName = patientProfile.name,
            fallbackAddress = patientProfile.conditions
        ) { _, msg ->
            smsStatusMessage = msg
        }

        locationSmsManager.sendEmergencySmsToAll(
            patientName = patientProfile.name,
            fallbackAddress = patientProfile.conditions,
            contacts = contactsList
        )
        Toast.makeText(context, "WhatsApp abierto y SMS de respaldo enviado en segundo plano", Toast.LENGTH_SHORT).show()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        executeSms()
    }

    fun handleSendEmergencySms() {
        val hasSmsPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED
        val hasFineLoc = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarseLoc = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

        if (hasSmsPerm && (hasFineLoc || hasCoarseLoc)) {
            executeSms()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.SEND_SMS,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }



    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
    ) {
        // Header (Sin botón de volver al dashboard)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (activeCriticalAlert != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                .padding(top = 22.dp, bottom = 20.dp, start = 16.dp, end = 16.dp)
        ) {
            Column {
                Text(
                    text = if (activeCriticalAlert != null) "¡ALERTA DE EMERGENCIA ACTIVA!" else "Centro de Emergencia SOS",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (activeCriticalAlert != null) activeCriticalAlert.title else "Acciones rápidas y ubicación GPS en tiempo real",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.95f)
                )
            }
        }

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (smsStatusMessage != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.okContainer,
                    shape = Tailwind.roundedMd,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.okColor)
                ) {
                    Text(
                        text = "✓ $smsStatusMessage",
                        modifier = Modifier.padding(14.dp),
                        color = MaterialTheme.colorScheme.okColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            val emergency = activeEmergency
            if (emergency != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = Tailwind.rounded2Xl,
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFDECEC)),
                    border = BorderStroke(2.dp, Color(0xFFD92D20)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFFDCDC)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Alerta Crítica",
                                tint = Color(0xFFD92D20),
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        Text(
                            text = emergency.titulo,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFD92D20),
                            textAlign = TextAlign.Center
                        )

                        val timeFormatted = remember(emergency.timestamp) {
                            val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
                            sdf.format(Date(emergency.timestamp))
                        }

                        Text(
                            text = "${emergency.descripcion}\nHora: $timeFormatted" + if (emergency.bpm != null) " • Pulso: ${emergency.bpm} LPM" else "",
                            fontSize = 13.sp,
                            color = Color(0xFF5C2B2B),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { handleSendEmergencySms() },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD92D20)),
                                modifier = Modifier.weight(1f).height(44.dp),
                                shape = Tailwind.roundedMd
                            ) {
                                Text("Enviar WhatsApp", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                            OutlinedButton(
                                onClick = { WatchSyncHelper.clearActiveEmergency(context) },
                                modifier = Modifier.weight(1f).height(44.dp),
                                shape = Tailwind.roundedMd,
                                border = BorderStroke(1.dp, Color(0xFFD92D20))
                            ) {
                                Text("Marcar atendida", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD92D20))
                            }
                        }
                    }
                }
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = Tailwind.rounded2Xl,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(2.dp, if (activeCriticalAlert != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(if (activeCriticalAlert != null) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.okContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (activeCriticalAlert != null) Icons.Default.Warning else Icons.Default.CheckCircle,
                                contentDescription = "Estado",
                                tint = if (activeCriticalAlert != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.okColor,
                                modifier = Modifier.size(34.dp)
                            )
                        }

                        Text(
                            text = if (activeCriticalAlert != null) "¡Emergencia Detectada!" else "Sistema en Monitoreo Normal",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (activeCriticalAlert != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = if (activeCriticalAlert != null) activeCriticalAlert.message else "Sin emergencias activas. El sistema está listo para auxiliar ante cualquier anomalía del smartwatch.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Botón: Información del Paciente
            Button(
                onClick = { showDetailDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = Tailwind.roundedXl
            ) {
                Text(
                    text = "Información Médica del Paciente",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Text(
                text = "Acciones de Auxilio Inmediato (1 Toque)",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.align(Alignment.Start)
            )

            // Card WhatsApp de Emergencia con GPS
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { handleSendEmergencySms() },
                shape = Tailwind.rounded2Xl,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "WhatsApp Alerta",
                            tint = Color.White
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Enviar Alerta por WhatsApp",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Envía mensaje con ubicación GPS en tiempo real a $contactName",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "GPS",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Card Llamada al 911
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:911"))
                        context.startActivity(intent)
                    },
                shape = Tailwind.rounded2Xl,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.error),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = "911",
                            tint = Color.White
                        )
                    }
                    Column {
                        Text(
                            text = "Llamada al 911",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "Servicios de emergencia médica inmediata",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Card Llamar al Contacto Principal
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val cleanPhone = contactPhone.replace(" ", "").replace("-", "")
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanPhone"))
                        context.startActivity(intent)
                    },
                shape = Tailwind.rounded2Xl,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhoneInTalk,
                            contentDescription = "Familiar Principal",
                            tint = Color.White
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Llamar a $contactName",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Principal",
                                tint = MaterialTheme.colorScheme.warningColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = "Contacto Principal ($contactRole • $contactPhone)",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Historial de Alertas
            if (alertHistoryList.isNotEmpty()) {
                Text(
                    text = "Historial de Alertas Automáticas",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.align(Alignment.Start)
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = Tailwind.rounded2Xl,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = Tailwind.cardBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        alertHistoryList.takeLast(5).reversed().forEachIndexed { index, record ->
                            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            val badgeColor = when (record.severity) {
                                AlertSeverity.CRITICAL -> MaterialTheme.colorScheme.error
                                AlertSeverity.WARNING -> MaterialTheme.colorScheme.warningColor
                                AlertSeverity.INFO -> MaterialTheme.colorScheme.primary
                            }
                            val badgeBg = when (record.severity) {
                                AlertSeverity.CRITICAL -> MaterialTheme.colorScheme.errorContainer
                                AlertSeverity.WARNING -> MaterialTheme.colorScheme.warningContainer
                                AlertSeverity.INFO -> MaterialTheme.colorScheme.primaryContainer
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = record.title,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = record.message,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(color = badgeBg, shape = Tailwind.roundedSm) {
                                    Text(
                                        text = timeFormatter.format(record.timestamp),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal de Detalle de Emergencia
    if (showDetailDialog) {
        AlertDialog(
            onDismissRequest = { showDetailDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = Tailwind.rounded2Xl,
            title = {
                Text(
                    text = "Información Médica del Paciente",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "• Paciente: ${patientProfile.name} (${patientProfile.age} años)", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                    Text(text = "• Tipo de sangre: ${patientProfile.bloodType}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                    Text(text = "• Condiciones: ${patientProfile.conditions}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                    Text(text = "• Contacto principal: $contactName ($contactRole - $contactPhone)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            },
            confirmButton = {
                Button(
                    onClick = { showDetailDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = Tailwind.roundedXl
                ) {
                    Text("Cerrar", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
