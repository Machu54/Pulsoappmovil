package com.example.pulsoappmovil.ui.screens

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pulsoappmovil.data.AlertLogRecord
import com.example.pulsoappmovil.data.HealthDataState
import com.example.pulsoappmovil.data.HealthRange
import com.example.pulsoappmovil.data.PatientProfile
import com.example.pulsoappmovil.data.WatchSyncHelper
import com.example.pulsoappmovil.ui.components.HealthConnectStatusBanner
import com.example.pulsoappmovil.ui.theme.*
import androidx.compose.ui.platform.LocalContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HealthHistoryScreen(
    healthState: HealthDataState = HealthDataState(),
    patientProfile: PatientProfile = PatientProfile(),
    alertHistoryList: List<AlertLogRecord> = emptyList(),
    onRequestHealthPermissions: () -> Unit = {},
    onSelectHealthRange: (HealthRange) -> Unit = {},
    onBack: () -> Unit = {}
) {
    val selectedTabIndex = when (healthState.selectedRange) {
        HealthRange.DAY -> 0
        HealthRange.WEEK -> 1
        HealthRange.MONTH -> 2
    }

    val context = LocalContext.current
    val watchData by WatchSyncHelper.watchTelemetryFlow.collectAsState()

    LaunchedEffect(Unit) {
        WatchSyncHelper.loadCachedTelemetry(context)
    }

    val lastSyncTimeStr = if (watchData != null && watchData!!.timestamp > 0) {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        sdf.format(Date(watchData!!.timestamp))
    } else {
        "--:--"
    }

    val effectiveBpm = watchData?.bpm?.takeIf { it > 0 } ?: 78

    val savedBat = context.getSharedPreferences("pulso_watch_cache", Context.MODE_PRIVATE).getInt("bateria", -1)
    val isWatchLinked = (watchData != null && (watchData!!.bpm != null || watchData!!.bateria != null || watchData!!.timestamp > 0)) || savedBat >= 0 || healthState.latestHeartRate != null

    val watchPasos = (watchData?.pasos ?: 0).toLong()
    val effectiveSteps: Long = if (watchPasos > 0L) watchPasos else healthState.totalStepsPeriod
    val hasSteps = effectiveSteps > 0L
    val stepsText = if (hasSteps) "%,d pasos".format(effectiveSteps) else "-- pasos"

    val watchSpo2 = watchData?.spo2 ?: 0
    val effectiveSpo2 = if (watchSpo2 > 0) watchSpo2 else healthState.latestSpO2?.toInt()
    val spo2Str = effectiveSpo2?.let { "$it%" } ?: "--"
    val hasSpo2 = effectiveSpo2 != null && effectiveSpo2 > 0
    val spo2BadgeColor = if (hasSpo2) MaterialTheme.colorScheme.okColor else MaterialTheme.colorScheme.onSurfaceVariant
    val spo2BadgeBg = if (hasSpo2) MaterialTheme.colorScheme.okContainer else MaterialTheme.colorScheme.surfaceVariant
    val spo2Val = effectiveSpo2 ?: 0
    val spo2BadgeText = if (hasSpo2) {
        when {
            spo2Val < 95 -> "<95% Bajo"
            spo2Val in 95..97 -> "95-97% Normal"
            else -> "≥98% Excelente"
        }
    } else {
        "Sin registro"
    }

    val okCol = MaterialTheme.colorScheme.okColor
    val primaryCol = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
    ) {
        // Header Azul (Sin botón de volver al inicio)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.primary)
                .padding(top = 22.dp, bottom = 20.dp, start = 16.dp, end = 16.dp)
        ) {
            Column {
                Text(
                    text = "Historial de Salud",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Seguimiento de actividad y bienestar con Galaxy Watch 6",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.95f)
                )

                Spacer(modifier = Modifier.height(16.dp))

                SecondaryTabRow(
                    selectedTabIndex = selectedTabIndex,
                    containerColor = Color.White.copy(alpha = 0.15f),
                    contentColor = Color.White,
                    modifier = Modifier.clip(Tailwind.roundedMd)
                ) {
                    Tab(
                        selected = selectedTabIndex == 0,
                        onClick = { onSelectHealthRange(HealthRange.DAY) },
                        text = {
                            Text(
                                text = "Día",
                                fontWeight = if (selectedTabIndex == 0) FontWeight.Bold else FontWeight.Normal,
                                color = Color.White,
                                fontSize = 13.sp
                            )
                        }
                    )
                    Tab(
                        selected = selectedTabIndex == 1,
                        onClick = { onSelectHealthRange(HealthRange.WEEK) },
                        text = {
                            Text(
                                text = "Semana",
                                fontWeight = if (selectedTabIndex == 1) FontWeight.Bold else FontWeight.Normal,
                                color = Color.White,
                                fontSize = 13.sp
                            )
                        }
                    )
                    Tab(
                        selected = selectedTabIndex == 2,
                        onClick = { onSelectHealthRange(HealthRange.MONTH) },
                        text = {
                            Text(
                                text = "Mes",
                                fontWeight = if (selectedTabIndex == 2) FontWeight.Bold else FontWeight.Normal,
                                color = Color.White,
                                fontSize = 13.sp
                            )
                        }
                    )
                }
            }
        }

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Card Notas Médicas del Paciente
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = Tailwind.rounded2Xl,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = Tailwind.cardBorder,
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Notas Médicas: ${patientProfile.name}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "• Edad: ${patientProfile.age} años · Tipo de sangre: ${patientProfile.bloodType}\n• Padecimientos y notas: ${patientProfile.conditions}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HealthConnectStatusBanner(
                healthState = healthState,
                onRequestPermissions = onRequestHealthPermissions
            )

            if (watchData != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = Tailwind.rounded2Xl,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = Tailwind.cardBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Galaxy Watch (${watchData!!.modeloReloj})",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.okContainer,
                                shape = Tailwind.roundedSm
                            ) {
                                Text(
                                    text = "Batería ${watchData!!.bateria}%",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.okColor
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Última lectura reloj: $lastSyncTimeStr",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = Tailwind.rounded2Xl,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = Tailwind.cardBorder,
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "Frecuencia Cardíaca", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "$effectiveBpm BPM", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }

            // Card PASOS
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = Tailwind.rounded2Xl,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = Tailwind.cardBorder,
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                                contentDescription = "Pasos",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "PASOS",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        val hasSteps = healthState.totalStepsPeriod > 0
                        Surface(
                            color = if (hasSteps) MaterialTheme.colorScheme.okContainer else MaterialTheme.colorScheme.surfaceVariant,
                            shape = Tailwind.roundedSm
                        ) {
                            Text(
                                text = if (hasSteps) "Meta alcanzada" else "Sin registro",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (hasSteps) MaterialTheme.colorScheme.okColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val stepsText = if (healthState.totalStepsPeriod > 0) "%,d pasos".format(healthState.totalStepsPeriod) else "-- pasos"
                    Text(
                        text = stepsText,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    val rangeSubtext = when (healthState.selectedRange) {
                        HealthRange.DAY -> "Meta diaria: 6,000 pasos"
                        HealthRange.WEEK -> "Meta semanal: 42,000 pasos"
                        HealthRange.MONTH -> "Meta mensual: 180,000 pasos"
                    }
                    Text(
                        text = rangeSubtext,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    if (healthState.stepsByDay.isNotEmpty()) {
                        val maxStepVal = healthState.stepsByDay.maxOf { it.steps }.toFloat().coerceAtLeast(1000f)

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                        ) {
                            val width = size.width
                            val height = size.height
                            val barWidth = width / (healthState.stepsByDay.size * 2)

                            healthState.stepsByDay.forEachIndexed { index, data ->
                                val normVal = (data.steps / maxStepVal).coerceIn(0.05f, 1.0f)
                                val x = index * (width / healthState.stepsByDay.size) + (width / healthState.stepsByDay.size - barWidth) / 2
                                val barHeight = height * normVal
                                val y = height - barHeight

                                val barColor = if (index == healthState.stepsByDay.lastIndex) okCol else primaryCol

                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(x, y),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            healthState.stepsByDay.forEach { data ->
                                Text(text = data.dayLabel, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = Tailwind.roundedMd
                        ) {
                            Text(
                                text = "No se encontraron registros de pasos para este período",
                                modifier = Modifier.padding(14.dp),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Card SpO₂
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = Tailwind.rounded2Xl,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = Tailwind.cardBorder,
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Opacity,
                                contentDescription = "SpO2",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "OXÍGENO EN SANGRE (SpO₂)",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        val spo2Str = healthState.latestSpO2?.let { "%.1f%%".format(it) } ?: "--"
                        val spo2BadgeColor = if (healthState.latestSpO2 != null) MaterialTheme.colorScheme.okColor else MaterialTheme.colorScheme.onSurfaceVariant
                        val spo2BadgeBg = if (healthState.latestSpO2 != null) MaterialTheme.colorScheme.okContainer else MaterialTheme.colorScheme.surfaceVariant

                        Surface(
                            color = spo2BadgeBg,
                            shape = Tailwind.roundedSm
                        ) {
                            Text(
                                text = spo2Str,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = spo2BadgeColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = "<95% Bajo", fontSize = 11.sp, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                        Text(text = "•", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(text = "95-97% Normal", fontSize = 11.sp, color = MaterialTheme.colorScheme.okColor, fontWeight = FontWeight.SemiBold)
                        Text(text = "•", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(text = "≥98% Excelente", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (healthState.spo2Readings.isNotEmpty()) {
                        val readings = healthState.spo2Readings.takeLast(7)
                        val minVal = readings.minOf { it.percentage }.toFloat().coerceAtLeast(80f)
                        val maxVal = readings.maxOf { it.percentage }.toFloat().coerceAtLeast(minVal + 5f)
                        val lineColor = MaterialTheme.colorScheme.primary

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(90.dp)
                        ) {
                            val width = size.width
                            val height = size.height
                            val stepX = if (readings.size > 1) width / (readings.size - 1) else width

                            val path = Path()
                            readings.forEachIndexed { index, r ->
                                val normY = 1f - ((r.percentage.toFloat() - minVal) / (maxVal - minVal))
                                val x = index * stepX
                                val y = (height * normY).coerceIn(4f, height - 4f)
                                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }

                            drawPath(
                                path = path,
                                color = lineColor,
                                style = Stroke(width = 3.dp.toPx())
                            )

                            readings.forEachIndexed { index, r ->
                                val normY = 1f - ((r.percentage.toFloat() - minVal) / (maxVal - minVal))
                                val x = index * stepX
                                val y = (height * normY).coerceIn(4f, height - 4f)
                                drawCircle(
                                    color = lineColor,
                                    radius = 4.dp.toPx(),
                                    center = Offset(x, y)
                                )
                            }
                        }
                    } else {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = Tailwind.roundedMd
                        ) {
                            Text(
                                text = "Sin lecturas de SpO₂ registradas en el período",
                                modifier = Modifier.padding(14.dp),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
