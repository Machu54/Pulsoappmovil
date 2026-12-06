package com.example.pulsoappmovil.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pulsoappmovil.ui.theme.*

@Composable
fun DashboardScreen(
    onNavigateToEmergency: () -> Unit,
    onNavigateToConfig: () -> Unit
) {
    var medicationTaken by remember { mutableStateOf(false) }
    var medicationTaken2 by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PulsoBackground)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Pulso: Salud y Bienestar",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = PulsoTextPrimary
                )
                Text(
                    text = "Cuidador: María Pérez (Paciente: Don Carlos)",
                    fontSize = 13.sp,
                    color = PulsoTextSecondary
                )
            }
            IconButton(onClick = onNavigateToConfig) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Configuración",
                    tint = PulsoPrimary
                )
            }
        }

        // RF01-AM / RF04-AM: Banner de estado de alerta con botón destacado "VER EMERGENCIA"
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = PulsoAlert.copy(alpha = 0.1f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Alerta",
                        tint = PulsoAlert,
                        modifier = Modifier.size(32.dp)
                    )
                    Column {
                        Text(
                            text = "Estado: Monitoreo Activo",
                            fontWeight = FontWeight.Bold,
                            color = PulsoAlert,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Ritmo cardíaco ligeramente elevado (88 BPM)",
                            fontSize = 12.sp,
                            color = PulsoTextPrimary
                        )
                    }
                }
                Button(
                    onClick = onNavigateToEmergency,
                    colors = ButtonDefaults.buttonColors(containerColor = PulsoAlert),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(text = "VER EMERGENCIA", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // RF02-AM / RF06-AM: Monitoreo en Tiempo Real (Frecuencia Cardíaca, Batería Smartwatch, SpO2)
        Text(
            text = "Monitoreo en Tiempo Real",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = PulsoTextPrimary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Heart Rate Card
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PulsoSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = "Ritmo Cardíaco",
                            tint = PulsoAlert
                        )
                        Text(text = "Pulso", fontSize = 13.sp, color = PulsoTextSecondary)
                    }
                    Text(
                        text = "72",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = PulsoTextPrimary
                    )
                    Text(text = "BPM (Normal)", fontSize = 11.sp, color = PulsoSecondary, fontWeight = FontWeight.SemiBold)
                }
            }

            // Smartwatch Battery & SpO2 Card
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PulsoSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BatteryChargingFull,
                            contentDescription = "Batería",
                            tint = PulsoSecondary
                        )
                        Text(text = "Smartwatch", fontSize = 13.sp, color = PulsoTextSecondary)
                    }
                    Text(
                        text = "78%",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = PulsoTextPrimary
                    )
                    Text(text = "SpO2: 97% (Óptimo)", fontSize = 11.sp, color = PulsoTextSecondary)
                }
            }
        }

        // Próximos Medicamentos
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Próximos Medicamentos",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = PulsoTextPrimary
            )
            TextButton(onClick = { }) {
                Text(text = "Ver Todos", color = PulsoPrimary, fontSize = 13.sp)
            }
        }

        // Medication Item 1
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = PulsoSurface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(PulsoSecondary.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Medication,
                            contentDescription = "Medicina",
                            tint = PulsoSecondary
                        )
                    }
                    Column {
                        Text(
                            text = "Aspirina 100mg",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = PulsoTextPrimary
                        )
                        Text(
                            text = "08:00 AM - 1 tableta con desayuno",
                            fontSize = 12.sp,
                            color = PulsoTextSecondary
                        )
                    }
                }
                Checkbox(
                    checked = medicationTaken,
                    onCheckedChange = { medicationTaken = it },
                    colors = CheckboxDefaults.colors(checkedColor = PulsoPrimary)
                )
            }
        }

        // Medication Item 2
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = PulsoSurface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(PulsoSecondary.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Medication,
                            contentDescription = "Medicina",
                            tint = PulsoSecondary
                        )
                    }
                    Column {
                        Text(
                            text = "Enalapril 10mg",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = PulsoTextPrimary
                        )
                        Text(
                            text = "02:00 PM - 1 tableta",
                            fontSize = 12.sp,
                            color = PulsoTextSecondary
                        )
                    }
                }
                Checkbox(
                    checked = medicationTaken2,
                    onCheckedChange = { medicationTaken2 = it },
                    colors = CheckboxDefaults.colors(checkedColor = PulsoPrimary)
                )
            }
        }
    }
}
