package com.example.pulsoappmovil.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import com.example.pulsoappmovil.ui.theme.*
import com.example.pulsoappmovil.ui.viewmodel.PulsoViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

data class MedicationItemData(
    val id: String,
    val name: String,
    val dose: String,
    val time: String,
    val note: String,
    val period: String, // "MAÑANA", "TARDE", "NOCHE"
    val dayLabel: String, // "Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"
    val dias: List<String> = listOf(dayLabel),
    val fechaInicio: String? = null,
    val fechaFin: String? = null,
    val createdAt: String? = null,
    val tomasHistorial: Map<String, List<String>> = emptyMap(),
    val horasTomadasHoy: List<String> = emptyList(),
    val isTaken: Boolean,
    val color: Color = PulsoBrand700
)

fun extractTime24h(timeDisplay: String): String {
    val clean = timeDisplay.trim()
    if (clean.length >= 5 && clean[2] == ':') {
        val parts = clean.split(" ")
        val timePart = parts.getOrNull(0) ?: "08:00"
        val isPm = clean.uppercase().contains("PM")
        val isAm = clean.uppercase().contains("AM")
        val tParts = timePart.split(":")
        var h = tParts.getOrNull(0)?.toIntOrNull() ?: 8
        val m = tParts.getOrNull(1)?.toIntOrNull() ?: 0
        if (isPm && h < 12) h += 12
        if (isAm && h == 12) h = 0
        return String.format(Locale.getDefault(), "%02d:%02d", h, m)
    }
    return clean.take(5)
}

fun isMedicationTakenOnDate(med: MedicationItemData, date: LocalDate): Boolean {
    val fechaKey = date.toString()
    val time24h = extractTime24h(med.time)
    val tomadasEnFecha = med.tomasHistorial[fechaKey] ?: if (date == LocalDate.now()) med.horasTomadasHoy else emptyList()
    return tomadasEnFecha.any { it.startsWith(time24h.take(5)) }
}

fun isMedicationScheduledForDate(med: MedicationItemData, date: LocalDate): Boolean {
    val dayName = when (date.dayOfWeek.value) {
        1 -> "Lun"
        2 -> "Mar"
        3 -> "Mié"
        4 -> "Jue"
        5 -> "Vie"
        6 -> "Sáb"
        7 -> "Dom"
        else -> "Lun"
    }

    val daysList = med.dias.ifEmpty { listOf(med.dayLabel) }
    val matchesDay = daysList.any {
        it.equals("TODOS", ignoreCase = true) ||
        it.equals("Diario", ignoreCase = true) ||
        it.equals(dayName, ignoreCase = true)
    } || med.dayLabel.equals(dayName, ignoreCase = true)

    val startStr = med.fechaInicio?.takeIf { it.isNotBlank() } ?: med.createdAt?.takeIf { it.isNotBlank() }
    val startDate = try {
        startStr?.let { LocalDate.parse(it.take(10)) } ?: LocalDate.now()
    } catch (_: Exception) {
        LocalDate.now()
    }

    val endDate = med.fechaFin?.takeIf { it.isNotBlank() }?.let {
        try { LocalDate.parse(it.take(10)) } catch (_: Exception) { null }
    }

    val afterStart = !date.isBefore(startDate)
    val beforeEnd = endDate == null || !date.isAfter(endDate)

    return matchesDay && afterStart && beforeEnd
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedicationsScreen(
    medicationsList: List<MedicationItemData> = emptyList(),
    onAddMedication: (MedicationItemData) -> Unit = {},
    onToggleTaken: (String, LocalDate) -> Unit = { _, _ -> },
    onRemoveMedication: (String) -> Unit = {},
    onRefresh: () -> Unit = {},
    onBack: () -> Unit = {},
    viewModel: PulsoViewModel = viewModel()
) {
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(Unit) {
        while (true) {
            viewModel.cargarMedicamentos()
            onRefresh()
            delay(5000L)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.cargarMedicamentos()
                onRefresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    val daysList = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom")

    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showFullCalendarDialog by remember { mutableStateOf(false) }

    val startOfWeek = selectedDate.minusDays((selectedDate.dayOfWeek.value - 1).toLong())
    val weekDaysData = remember(selectedDate) {
        (0..6).map { offset ->
            val date = startOfWeek.plusDays(offset.toLong())
            val dayName = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("es"))
                .replace(".", "")
                .replaceFirstChar { it.uppercase() }
            val dayNum = date.dayOfMonth.toString()
            Triple(dayName, dayNum, date)
        }
    }

    val currentMonthYear = remember(selectedDate) {
        selectedDate.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("es")))
            .replaceFirstChar { it.uppercase() }
    }

    val currentDayLabel = selectedDate.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("es"))
        .replace(".", "")
        .replaceFirstChar { it.uppercase() }

    val dayMedications = medicationsList.filter { isMedicationScheduledForDate(it, selectedDate) }

    val takenCount = dayMedications.count { isMedicationTakenOnDate(it, selectedDate) }
    val totalCount = dayMedications.size
    val progressFraction = if (totalCount > 0) takenCount.toFloat() / totalCount else 0f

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Medicamentos",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Surface(
                        color = Color.White.copy(alpha = 0.25f),
                        shape = Tailwind.roundedMd
                    ) {
                        Text(
                            text = "$takenCount/$totalCount hoy",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Sincronizado con el calendario del teléfono",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.95f)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Progreso del día ($currentDayLabel): ${(progressFraction * 100).toInt()}%",
                            fontSize = 12.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$takenCount de $totalCount tomados",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(Tailwind.roundedFull),
                        color = MaterialTheme.colorScheme.okColor,
                        trackColor = Color.White.copy(alpha = 0.35f)
                    )
                }
            }
        }

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Selector de Calendario Semanal con acceso al calendario mensual
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = Tailwind.rounded2Xl,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = Tailwind.cardBorder,
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showFullCalendarDialog = true },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = currentMonthYear,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = "Ver calendario completo",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = "Toca para calendario",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        weekDaysData.forEach { (dayName, dayNum, date) ->
                            val isSelected = date == selectedDate
                            val isToday = date == LocalDate.now()
                            val hasMeds = medicationsList.any { isMedicationScheduledForDate(it, date) }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(Tailwind.roundedMd)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                                    )
                                    .clickable { selectedDate = date }
                                    .padding(vertical = 8.dp, horizontal = 10.dp)
                            ) {
                                Text(
                                    text = dayName,
                                    fontSize = 11.sp,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = dayNum,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                if (hasMeds) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) Color.White else MaterialTheme.colorScheme.primary)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.height(5.dp))
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Agenda del día: $currentDayLabel",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Button(
                    onClick = { showAddDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = Tailwind.roundedMd,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Agregar",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Nuevo", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (dayMedications.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = Tailwind.rounded2Xl,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = Tailwind.cardBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Medication,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "Sin medicamentos para el día $currentDayLabel",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Toca el botón 'Nuevo' para agregar recordatorios en esta fecha.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                MedicationPeriodSection(
                    periodTitle = "MAÑANA",
                    periodCount = "${dayMedications.filter { it.period == "MAÑANA" && isMedicationTakenOnDate(it, selectedDate) }.size}/${dayMedications.count { it.period == "MAÑANA" }}",
                    medList = dayMedications.filter { it.period == "MAÑANA" },
                    selectedDate = selectedDate,
                    onToggleTaken = { id -> onToggleTaken(id, selectedDate) },
                    onRemoveMedication = onRemoveMedication
                )

                MedicationPeriodSection(
                    periodTitle = "TARDE",
                    periodCount = "${dayMedications.filter { it.period == "TARDE" && isMedicationTakenOnDate(it, selectedDate) }.size}/${dayMedications.count { it.period == "TARDE" }}",
                    medList = dayMedications.filter { it.period == "TARDE" },
                    selectedDate = selectedDate,
                    onToggleTaken = { id -> onToggleTaken(id, selectedDate) },
                    onRemoveMedication = onRemoveMedication
                )

                MedicationPeriodSection(
                    periodTitle = "NOCHE",
                    periodCount = "${dayMedications.filter { it.period == "NOCHE" && isMedicationTakenOnDate(it, selectedDate) }.size}/${dayMedications.count { it.period == "NOCHE" }}",
                    medList = dayMedications.filter { it.period == "NOCHE" },
                    selectedDate = selectedDate,
                    onToggleTaken = { id -> onToggleTaken(id, selectedDate) },
                    onRemoveMedication = onRemoveMedication
                )
            }
        }
    }

    // Modal/Diálogo "Nuevo Medicamento"
    if (showAddDialog) {
        var newName by remember { mutableStateOf("") }
        var newDoseMg by remember { mutableStateOf("") }
        var selectedTime24h by remember { mutableStateOf("08:30") }
        var selectedDays by remember { mutableStateOf(setOf(currentDayLabel)) }
        var fechaFinInput by remember { mutableStateOf<String?>(null) }
        var newNote by remember { mutableStateOf("") }
        var selectedPeriod by remember { mutableStateOf("MAÑANA") }

        val modalTextFieldColors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            cursorColor = MaterialTheme.colorScheme.primary,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline
        )

        val mgVal = newDoseMg.toIntOrNull() ?: 0
        val formattedDose = when {
            mgVal == 0 -> ""
            mgVal >= 1000 -> {
                val g = mgVal / 1000.0
                if (g % 1.0 == 0.0) "${g.toInt()} g" else "%.1f g".format(g)
            }
            else -> "$mgVal mg"
        }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = Tailwind.rounded2Xl,
            title = {
                Text(
                    text = "Nuevo Medicamento",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Nombre del fármaco", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        colors = modalTextFieldColors,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            capitalization = KeyboardCapitalization.Words
                        ),
                        singleLine = true,
                        shape = Tailwind.roundedXl,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = newDoseMg,
                        onValueChange = { input ->
                            newDoseMg = input.filter { it.isDigit() }.take(6)
                        },
                        label = { Text("Dosis en miligramos (ej. 500 o 1000)", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        placeholder = { Text("500") },
                        supportingText = {
                            if (formattedDose.isNotBlank()) {
                                Text(
                                    text = "Formato automático: $formattedDose",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        },
                        colors = modalTextFieldColors,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = Tailwind.roundedXl,
                        modifier = Modifier.fillMaxWidth()
                    )

                    MedicationTimePickerField(
                        selectedTime24h = selectedTime24h,
                        onTimeSelected = { time24h ->
                            selectedTime24h = time24h
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(text = "Días de la semana (Selección múltiple)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        daysList.forEach { day ->
                            val isSelected = selectedDays.contains(day)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedDays = if (isSelected) {
                                        if (selectedDays.size > 1) selectedDays - day else selectedDays
                                    } else {
                                        selectedDays + day
                                    }
                                },
                                label = { Text(day, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                            )
                        }
                    }

                    Text(text = "Momento del día", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("MAÑANA", "TARDE", "NOCHE").forEach { period ->
                            FilterChip(
                                selected = selectedPeriod == period,
                                onClick = { selectedPeriod = period },
                                label = { Text(period, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                            )
                        }
                    }

                    MedicationDatePickerField(
                        fechaFin = fechaFinInput,
                        onDateSelected = { dateStr ->
                            fechaFinInput = dateStr
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = newNote,
                        onValueChange = { newNote = it },
                        label = { Text("Notas adicionales (ej. Con alimentos)", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        colors = modalTextFieldColors,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            capitalization = KeyboardCapitalization.Sentences
                        ),
                        shape = Tailwind.roundedXl,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newName.isNotBlank() && formattedDose.isNotBlank()) {
                            val parts = selectedTime24h.split(":")
                            val h24 = parts.getOrNull(0)?.toIntOrNull() ?: 8
                            val m24 = parts.getOrNull(1)?.toIntOrNull() ?: 30
                            val h12 = when {
                                h24 == 0 -> 12
                                h24 > 12 -> h24 - 12
                                else -> h24
                            }
                            val amPm = if (h24 >= 12) "PM" else "AM"
                            val formattedTime = String.format(Locale.getDefault(), "%02d:%02d %s", h12, m24, amPm)

                            val activeDias = selectedDays.toList()
                            val newItem = MedicationItemData(
                                id = System.currentTimeMillis().toString(),
                                name = newName,
                                dose = formattedDose,
                                time = formattedTime,
                                note = newNote.ifBlank { "Sin notas" },
                                period = selectedPeriod,
                                dayLabel = activeDias.firstOrNull() ?: currentDayLabel,
                                dias = activeDias,
                                fechaInicio = LocalDate.now().toString(),
                                fechaFin = fechaFinInput,
                                createdAt = LocalDate.now().toString(),
                                isTaken = false
                            )
                            onAddMedication(newItem)
                            showAddDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = Tailwind.roundedXl
                ) {
                    Text("Guardar Medicamento", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    if (showFullCalendarDialog) {
        FullMonthlyCalendarDialog(
            initialDate = selectedDate,
            medicationsList = medicationsList,
            onDateSelected = { date ->
                selectedDate = date
            },
            onDismiss = { showFullCalendarDialog = false }
        )
    }
}

@Composable
private fun MedicationPeriodSection(
    periodTitle: String,
    periodCount: String,
    medList: List<MedicationItemData>,
    selectedDate: LocalDate,
    onToggleTaken: (String) -> Unit,
    onRemoveMedication: (String) -> Unit
) {
    if (medList.isEmpty()) return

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
                    text = periodTitle,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = periodCount,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            medList.forEachIndexed { index, med ->
                if (index > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 8.dp))
                }

                val isTaken = isMedicationTakenOnDate(med, selectedDate)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(Tailwind.roundedMd)
                                .background(med.color.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Medication,
                                contentDescription = "Medicina",
                                tint = med.color,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = med.name,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = med.dose,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${med.time} • ${med.note}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (isTaken) {
                            Surface(
                                color = MaterialTheme.colorScheme.okContainer,
                                shape = Tailwind.roundedMd
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clickable { onToggleTaken(med.id) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Tomada",
                                        tint = MaterialTheme.colorScheme.okColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Registrada",
                                        color = MaterialTheme.colorScheme.okColor,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        } else {
                            Button(
                                onClick = { onToggleTaken(med.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = Tailwind.roundedMd,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(text = "Marcar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        IconButton(onClick = { onRemoveMedication(med.id) }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Eliminar",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicationTimePickerField(
    selectedTime24h: String,
    onTimeSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }

    val initialHour = selectedTime24h.substringBefore(":").toIntOrNull() ?: 8
    val initialMinute = selectedTime24h.substringAfter(":").toIntOrNull() ?: 30

    val timePickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = false
    )

    val displayTime12h = remember(selectedTime24h) {
        val h = selectedTime24h.substringBefore(":").toIntOrNull() ?: 8
        val m = selectedTime24h.substringAfter(":").toIntOrNull() ?: 30
        val hour12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        val amPm = if (h >= 12) "PM" else "AM"
        String.format(Locale.getDefault(), "%02d:%02d %s", hour12, m, amPm)
    }

    Box(modifier = modifier) {
        OutlinedTextField(
            value = displayTime12h,
            onValueChange = {},
            readOnly = true,
            enabled = false,
            label = { Text("Hora de toma", color = MaterialTheme.colorScheme.onSurfaceVariant) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = "Hora",
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            textStyle = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            ),
            colors = OutlinedTextFieldDefaults.colors(
                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                disabledBorderColor = MaterialTheme.colorScheme.outline,
                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledLeadingIconColor = MaterialTheme.colorScheme.primary
            ),
            shape = Tailwind.roundedXl,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showDialog = true }
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { showDialog = true }
        )
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = Tailwind.rounded2Xl,
            title = {
                Text(
                    text = "Seleccionar hora de toma",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val h24 = timePickerState.hour
                        val m24 = timePickerState.minute
                        val time24hStr = String.format(Locale.getDefault(), "%02d:%02d", h24, m24)
                        onTimeSelected(time24hStr)
                        showDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = Tailwind.roundedXl
                ) {
                    Text("Confirmar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicationDatePickerField(
    fechaFin: String?,
    onDateSelected: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }

    val displayText = remember(fechaFin) {
        if (fechaFin == null) {
            "Sin fecha fin / Continuo"
        } else {
            try {
                val parsed = LocalDate.parse(fechaFin)
                val formatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("es"))
                "Hasta el ${parsed.format(formatter)}"
            } catch (_: Exception) {
                fechaFin
            }
        }
    }

    Box(modifier = modifier) {
        OutlinedTextField(
            value = displayText,
            onValueChange = {},
            readOnly = true,
            enabled = false,
            label = { Text("¿Hasta cuándo?", color = MaterialTheme.colorScheme.onSurfaceVariant) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = "Calendario",
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            ),
            colors = OutlinedTextFieldDefaults.colors(
                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                disabledBorderColor = MaterialTheme.colorScheme.outline,
                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledLeadingIconColor = MaterialTheme.colorScheme.primary
            ),
            shape = Tailwind.roundedXl,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showDialog = true }
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { showDialog = true }
        )
    }

    if (showDialog) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = fechaFin?.let {
                try { LocalDate.parse(it).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() } catch (_: Exception) { null }
            }
        )

        DatePickerDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                Button(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            val selectedLocalDate = Instant.ofEpochMilli(millis)
                                .atZone(ZoneId.systemDefault())
                                .toLocalDate()
                            onDateSelected(selectedLocalDate.toString())
                        } else {
                            onDateSelected(null)
                        }
                        showDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            onDateSelected(null)
                            showDialog = false
                        }
                    ) {
                        Text("Sin fecha fin", color = MaterialTheme.colorScheme.primary)
                    }
                    TextButton(onClick = { showDialog = false }) {
                        Text("Cancelar")
                    }
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
fun FullMonthlyCalendarDialog(
    initialDate: LocalDate,
    medicationsList: List<MedicationItemData>,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    var viewYearMonth by remember { mutableStateOf(YearMonth.from(initialDate)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = Tailwind.rounded2Xl,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewYearMonth = viewYearMonth.minusMonths(1) }) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Mes anterior")
                }
                Text(
                    text = "${viewYearMonth.month.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("es")).replaceFirstChar { it.uppercase() }} ${viewYearMonth.year}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(onClick = { viewYearMonth = viewYearMonth.plusMonths(1) }) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Mes siguiente")
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom").forEach { dayStr ->
                        Text(
                            text = dayStr,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(36.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                val firstDayOfMonth = viewYearMonth.atDay(1)
                val daysInMonth = viewYearMonth.lengthOfMonth()
                val dayOfWeekValue = firstDayOfMonth.dayOfWeek.value
                val paddingDays = dayOfWeekValue - 1

                val totalCells = paddingDays + daysInMonth
                val weeks = (totalCells + 6) / 7

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (week in 0 until weeks) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                            for (dayOfWeek in 1..7) {
                                val cellIndex = week * 7 + dayOfWeek - 1
                                val dayNum = cellIndex - paddingDays + 1
                                if (dayNum in 1..daysInMonth) {
                                    val date = viewYearMonth.atDay(dayNum)
                                    val isSelected = date == initialDate
                                    val isToday = date == LocalDate.now()
                                    val hasMeds = medicationsList.any { isMedicationScheduledForDate(it, date) }

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isSelected -> MaterialTheme.colorScheme.primary
                                                    isToday -> MaterialTheme.colorScheme.primaryContainer
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .clickable {
                                                onDateSelected(date)
                                                onDismiss()
                                            },
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = dayNum.toString(),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                isSelected -> Color.White
                                                isToday -> MaterialTheme.colorScheme.primary
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        if (hasMeds) {
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isSelected) Color.White else MaterialTheme.colorScheme.primary)
                                            )
                                        }
                                    }
                                } else {
                                    Spacer(modifier = Modifier.size(36.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", fontWeight = FontWeight.Bold)
            }
        }
    )
}
