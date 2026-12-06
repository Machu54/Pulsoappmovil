package com.example.pulsoappmovil.ui.screens

import android.app.Activity
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pulsoappmovil.data.HealthDataState
import com.example.pulsoappmovil.data.HeartRatePoint
import com.example.pulsoappmovil.data.PatientProfile
import com.example.pulsoappmovil.data.WatchSyncHelper
import com.example.pulsoappmovil.data.remote.BackendNotificacionDto
import androidx.compose.ui.platform.LocalContext
import com.example.pulsoappmovil.ui.components.HealthConnectStatusBanner
import com.example.pulsoappmovil.ui.components.HeartbeatLine
import com.example.pulsoappmovil.ui.components.PulsoBrandHeader
import com.example.pulsoappmovil.ui.theme.*
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(
    healthState: HealthDataState = HealthDataState(),
    patientProfile: PatientProfile = PatientProfile(),
    medicationsList: List<MedicationItemData> = emptyList(),
    notificationsList: List<BackendNotificacionDto> = emptyList(),
    onRequestHealthPermissions: () -> Unit = {},
    onNavigateToEmergency: () -> Unit,
    onNavigateToHealthHistory: () -> Unit,
    onNavigateToMedications: () -> Unit,
    onNavigateToAlertConfig: () -> Unit,
    onMarkAsRead: (String) -> Unit = {},
    onDeleteNotification: (String) -> Unit = {}
) {
    var showNotificationsDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val watchData by WatchSyncHelper.watchTelemetryFlow.collectAsState()

    LaunchedEffect(Unit) {
        WatchSyncHelper.loadCachedTelemetry(context)
    }

    val savedBat = context.getSharedPreferences("pulso_watch_cache", Context.MODE_PRIVATE).getInt("bateria", -1)
    val effectiveBatteryPercent = when {
        watchData != null && watchData!!.bateria != null && watchData!!.bateria!! >= 0 -> watchData!!.bateria
        savedBat >= 0 -> savedBat
        else -> healthState.latestBatteryPercent
    }

    val savedBpm = context.getSharedPreferences("pulso_watch_cache", Context.MODE_PRIVATE).getInt("bpm", -1)
    val effectiveBpm = when {
        watchData?.bpm != null && watchData!!.bpm!! > 0 -> watchData!!.bpm
        savedBpm > 0 -> savedBpm
        else -> healthState.latestHeartRate
    }

    val isWatchConnected = (watchData != null && (watchData!!.bpm != null || watchData!!.bateria != null || watchData!!.timestamp > 0)) || effectiveBpm != null || savedBat >= 0
    val lastSyncTimeStr = if (watchData != null && watchData!!.timestamp > 0) {
        val formatterTime = DateTimeFormatter.ofPattern("hh:mm a").withZone(ZoneId.systemDefault())
        "Hoy, ${formatterTime.format(Instant.ofEpochMilli(watchData!!.timestamp))}"
    } else {
        "Hoy, " + LocalTime.now().format(DateTimeFormatter.ofPattern("hh:mm a"))
    }
    val displayLastSync = if (isWatchConnected) "Última lectura: $lastSyncTimeStr" else "Última lectura: Reloj no conectado"

    val formatter = remember {
        DateTimeFormatter.ofPattern("hh:mm a").withZone(ZoneId.systemDefault())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
    ) {
        val headerSubtitle = healthState.connectedDeviceName?.let { "$it Conectado" } ?: "Reloj no conectado"

        PulsoBrandHeader(
            title = "Pulso: Salud y Bienestar",
            subtitle = headerSubtitle,
            badgeText = "MONITOREO",
            showLogo = true,
            onNotificationClick = { showNotificationsDialog = true },
            notificationCount = notificationsList.count { !it.leida }
        )

        Column(
            modifier = Modifier.padding(Tailwind.space4),
            verticalArrangement = Arrangement.spacedBy(Tailwind.space4)
        ) {
            // Tarjeta de Perfil del Paciente (Adulto Mayor)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = Tailwind.rounded2Xl,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = Tailwind.cardBorder,
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Tailwind.space4),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Tailwind.space4)
                ) {
                    Surface(
                        modifier = Modifier.size(56.dp),
                        shape = Tailwind.roundedXl,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            val initials = patientProfile.name.split(" ").mapNotNull { it.firstOrNull()?.toString() }.take(2).joinToString("").ifBlank { "EM" }
                            Text(
                                text = initials,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = patientProfile.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${patientProfile.age} años · ${patientProfile.bloodType} · ${patientProfile.conditions}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = Tailwind.roundedFull,
                        color = if (healthState.connectedDeviceName != null) MaterialTheme.colorScheme.okContainer else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (healthState.connectedDeviceName != null) MaterialTheme.colorScheme.okColor else MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                            Text(
                                text = if (healthState.connectedDeviceName != null) "Conectado" else "Desconectado",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (healthState.connectedDeviceName != null) MaterialTheme.colorScheme.okColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Banner Health Connect
            HealthConnectStatusBanner(
                healthState = healthState,
                onRequestPermissions = onRequestHealthPermissions
            )

            // Banner SOS de Emergencia (Accesible, alto contraste, área táctil >= 56dp)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateToEmergency() },
                shape = Tailwind.rounded2Xl,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.emergencyColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Tailwind.space5),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Tailwind.space4)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Emergencia",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Alerta de Emergencia SOS",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Llamada directa y ubicación GPS por WhatsApp",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.95f)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Ir a emergencia",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            // Sección Módulos de Cuidado
            Text(
                text = "Módulos de Cuidado",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = Tailwind.space2, bottom = Tailwind.space1)
            )

            QuickAccessCard(
                title = "Historial de Salud",
                subtitle = "Pasos, sueño y SpO₂ en tiempo real",
                icon = Icons.Default.Favorite,
                iconBgColor = MaterialTheme.colorScheme.okContainer,
                iconTint = MaterialTheme.colorScheme.okColor,
                onClick = onNavigateToHealthHistory
            )

            QuickAccessCard(
                title = "Gestión de Medicamentos",
                subtitle = "Recordatorios y calendario de tomas",
                icon = Icons.Default.Medication,
                iconBgColor = MaterialTheme.colorScheme.primaryContainer,
                iconTint = MaterialTheme.colorScheme.primary,
                onClick = onNavigateToMedications
            )

            QuickAccessCard(
                title = "Configuración de Alertas",
                subtitle = "Umbrales, contactos y notificaciones",
                icon = Icons.Default.Notifications,
                iconBgColor = MaterialTheme.colorScheme.warningContainer,
                iconTint = MaterialTheme.colorScheme.warningColor,
                onClick = onNavigateToAlertConfig
            )

            // Tarjeta de Frecuencia Cardíaca en Tiempo Real (Métrica clave 40-48sp)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = Tailwind.rounded2Xl,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = Tailwind.cardBorder,
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Tailwind.space5)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Tailwind.space2),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = Tailwind.roundedFull,
                                color = MaterialTheme.colorScheme.emergencyContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Favorite,
                                        contentDescription = "Corazón",
                                        tint = MaterialTheme.colorScheme.emergencyColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Frecuencia Cardíaca",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        val isConnected = effectiveBpm != null
                        val isNormal = (effectiveBpm ?: 75) in 60..100
                        val statusBg = if (isConnected) {
                            if (isNormal) MaterialTheme.colorScheme.okContainer else MaterialTheme.colorScheme.warningContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                        val statusDotColor = if (isConnected) {
                            if (isNormal) MaterialTheme.colorScheme.okColor else MaterialTheme.colorScheme.warningColor
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        }
                        val statusText = if (isConnected) {
                            if (isNormal) "Ritmo Normal" else "Atención"
                        } else {
                            "Desconectado"
                        }

                        Surface(
                            color = statusBg,
                            shape = Tailwind.roundedFull
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(statusDotColor)
                                )
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = statusDotColor,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(Tailwind.space4))

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val hrValue = effectiveBpm?.toString() ?: "--"
                        Text(
                            text = hrValue,
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "LPM (latidos por minuto)",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }

                    Text(
                        text = displayLastSync,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )

                    Spacer(modifier = Modifier.height(Tailwind.space4))

                    if (healthState.heartRatePoints.isNotEmpty()) {
                        val pts = healthState.heartRatePoints.takeLast(10)
                        val minBpm = pts.minOf { it.bpm }.toFloat().coerceAtLeast(40f)
                        val maxBpm = pts.maxOf { it.bpm }.toFloat().coerceAtLeast(minBpm + 20f)
                        val lineColor = MaterialTheme.colorScheme.primary

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(95.dp)
                        ) {
                            val width = size.width
                            val height = size.height
                            val stepX = if (pts.size > 1) width / (pts.size - 1) else width

                            val path = Path()
                            pts.forEachIndexed { index, point ->
                                val normY = 1f - ((point.bpm - minBpm) / (maxBpm - minBpm))
                                val x = index * stepX
                                val y = (height * normY).coerceIn(6f, height - 6f)

                                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }

                            drawPath(
                                path = path,
                                color = lineColor,
                                style = Stroke(
                                    width = 3.5.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )

                            pts.forEachIndexed { index, point ->
                                val normY = 1f - ((point.bpm - minBpm) / (maxBpm - minBpm))
                                val x = index * stepX
                                val y = (height * normY).coerceIn(6f, height - 6f)
                                drawCircle(
                                    color = lineColor,
                                    radius = 5.dp.toPx(),
                                    center = Offset(x, y)
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = 2.5.dp.toPx(),
                                    center = Offset(x, y)
                                )
                            }
                        }
                    } else if (isWatchConnected) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = Tailwind.roundedXl
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(Tailwind.space4),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                HeartbeatLine(
                                    modifier = Modifier
                                        .width(140.dp)
                                        .height(30.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    strokeWidth = 2.5.dp
                                )
                                Spacer(modifier = Modifier.height(Tailwind.space2))
                                Text(
                                    text = "Galaxy Watch conectado por Bluetooth",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    } else {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = Tailwind.roundedXl
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(Tailwind.space4),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                HeartbeatLine(
                                    modifier = Modifier
                                        .width(140.dp)
                                        .height(30.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                                    strokeWidth = 2.5.dp
                                )
                                Spacer(modifier = Modifier.height(Tailwind.space2))
                                Text(
                                    text = "Reloj no conectado. Vincula tu Galaxy Watch.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Tarjeta de Batería del Reloj Inteligente (Con indicador de punto estilo badge limpio)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = Tailwind.rounded2Xl,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = Tailwind.cardBorder,
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = Tailwind.roundedXl,
                        color = if (effectiveBatteryPercent != null && effectiveBatteryPercent >= 0) MaterialTheme.colorScheme.okContainer else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.BatteryChargingFull,
                                contentDescription = "Batería",
                                tint = if (effectiveBatteryPercent != null && effectiveBatteryPercent >= 0) MaterialTheme.colorScheme.okColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Batería del Smartwatch",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 14.sp,
                                maxLines = 1
                            )

                            val isBattConnected = effectiveBatteryPercent != null && effectiveBatteryPercent >= 0
                            val batBg = if (isBattConnected) MaterialTheme.colorScheme.okContainer else MaterialTheme.colorScheme.surfaceVariant
                            val batDotColor = if (isBattConnected) MaterialTheme.colorScheme.okColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)

                            Surface(
                                color = batBg,
                                shape = Tailwind.roundedFull
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = if (isBattConnected) 8.dp else 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(batDotColor)
                                    )
                                    Text(
                                        text = if (isBattConnected) "$effectiveBatteryPercent%" else "-- %",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = batDotColor,
                                        maxLines = 1,
                                        softWrap = false,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        val progressVal = if (effectiveBatteryPercent != null && effectiveBatteryPercent >= 0) effectiveBatteryPercent / 100f else 0f
                        LinearProgressIndicator(
                            progress = { progressVal },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(Tailwind.roundedFull),
                            color = MaterialTheme.colorScheme.okColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            }

            // Tarjeta de Medicamentos Próximos
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = Tailwind.rounded2Xl,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = Tailwind.cardBorder,
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Tailwind.space5),
                    verticalArrangement = Arrangement.spacedBy(Tailwind.space3)
                ) {
                    Text(
                        text = "Próximos Medicamentos",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    val nextMeds = medicationsList.filter { !it.isTaken }.take(2)
                    if (nextMeds.isNotEmpty()) {
                        nextMeds.forEach { med ->
                            MedicationQuickItem(
                                name = "${med.name} (${med.dose})",
                                time = "${med.time} • ${med.dayLabel}",
                                isTaken = med.isTaken,
                                onToggle = onNavigateToMedications
                            )
                        }
                    } else {
                        Text(
                            text = if (medicationsList.isNotEmpty()) "¡Todas las tomas de hoy están completadas!" else "Aún no hay medicamentos programados. Agrega el primero.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(Tailwind.space2))

                    Button(
                        onClick = onNavigateToMedications,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Tailwind.buttonHeight),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = Tailwind.roundedXl
                    ) {
                        Text(
                            text = "Gestionar Medicamentos",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(Tailwind.space4))
        }
    }

    if (showNotificationsDialog) {
        NotificationsDialog(
            notificationsList = notificationsList,
            onMarkAsRead = onMarkAsRead,
            onDeleteNotification = onDeleteNotification,
            onDismiss = { showNotificationsDialog = false },
            onGoToEmergency = {
                showNotificationsDialog = false
                onNavigateToEmergency()
            },
            onGoToMedications = {
                showNotificationsDialog = false
                onNavigateToMedications()
            }
        )
    }
}

@Composable
fun NotificationsDialog(
    notificationsList: List<BackendNotificacionDto>,
    onMarkAsRead: (String) -> Unit,
    onDeleteNotification: (String) -> Unit,
    onDismiss: () -> Unit,
    onGoToEmergency: () -> Unit,
    onGoToMedications: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = Tailwind.rounded2Xl,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(bottom = 4.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = "Notificaciones y Alertas",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (notificationsList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No hay notificaciones ni alertas nuevas",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    notificationsList.forEach { notif ->
                        val isAlert = notif.tipo.equals("alerta", ignoreCase = true)
                        val cardBg = if (isAlert) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        val borderColor = if (isAlert) BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f)) else Tailwind.cardBorder

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = Tailwind.roundedXl,
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            border = borderColor
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = (notif.modulo ?: notif.tipo ?: "NOTIFICACIÓN").uppercase(),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isAlert) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                        letterSpacing = 0.5.sp
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (!notif.leida) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(8.dp)
                                            ) {}
                                        }
                                        Text(
                                            text = if (notif.leida) "Leída" else "Nueva",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (notif.leida) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Text(
                                    text = notif.titulo,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (!notif.mensaje.isNullOrBlank()) {
                                    Text(
                                        text = notif.mensaje,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (!notif.leida && notif.id != null) {
                                        TextButton(onClick = { onMarkAsRead(notif.id!!) }) {
                                            Text("Marcar leída", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    if (notif.id != null) {
                                        TextButton(onClick = { onDeleteNotification(notif.id!!) }) {
                                            Text("Eliminar", fontSize = 12.sp, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = Tailwind.roundedXl
            ) {
                Text("Cerrar", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun QuickAccessCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBgColor: Color,
    iconTint: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = Tailwind.rounded2Xl,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = Tailwind.cardBorder,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Tailwind.space4),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Tailwind.space4)
        ) {
            Surface(
                shape = Tailwind.roundedXl,
                color = iconBgColor,
                modifier = Modifier.size(50.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconTint,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Ir a $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun MedicationQuickItem(
    name: String,
    time: String,
    isTaken: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Tailwind.space1),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = time,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (isTaken) {
            Surface(
                color = MaterialTheme.colorScheme.okContainer,
                shape = Tailwind.roundedXl,
                modifier = Modifier
                    .clickable { onToggle() }
                    .heightIn(min = Tailwind.minTouchTarget)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Tomada",
                        tint = MaterialTheme.colorScheme.okColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Tomada",
                        color = MaterialTheme.colorScheme.okColor,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            Button(
                onClick = { onToggle() },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = Tailwind.roundedXl,
                modifier = Modifier.heightIn(min = Tailwind.minTouchTarget),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Marcar",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}
