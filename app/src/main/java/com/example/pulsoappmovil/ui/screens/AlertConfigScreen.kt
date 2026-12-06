package com.example.pulsoappmovil.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pulsoappmovil.data.AlertSettings
import com.example.pulsoappmovil.data.PatientProfile
import com.example.pulsoappmovil.ui.theme.*

data class ContactData(
    val id: String,
    val name: String,
    val role: String, // "Emergencias", "Familiar", "Médico"
    val phone: String,
    val isPrimary: Boolean = false,
    val isDefault: Boolean = false
)

@Composable
fun AlertConfigScreen(
    alertSettings: AlertSettings = AlertSettings(),
    onUpdateAlertSettings: (AlertSettings) -> Unit = {},
    patientProfile: PatientProfile = PatientProfile(),
    onUpdatePatientProfile: (PatientProfile) -> Unit = {},
    contactsList: List<ContactData> = emptyList(),
    onSetPrimaryContact: (String) -> Unit = {},
    onAddContact: (ContactData) -> Unit = {},
    onRemoveContact: (String) -> Unit = {},
    currentBaseUrl: String = "https://backendpulso.onrender.com/api/",
    onTestConnection: (String, (Boolean, String) -> Unit) -> Unit = { _, _ -> },
    isDarkMode: Boolean = false,
    onToggleDarkMode: (Boolean) -> Unit = {},
    onLogout: () -> Unit = {},
    onOpenEmergencyContacts: (() -> Unit)? = null,
    onBack: () -> Unit = {}
) {
    var minHeartRate by remember(alertSettings) { mutableIntStateOf(alertSettings.minHeartRate) }
    var maxHeartRate by remember(alertSettings) { mutableIntStateOf(alertSettings.maxHeartRate) }
    var minSpO2 by remember(alertSettings) { mutableIntStateOf(alertSettings.minSpO2) }

    var inputUrl by remember { mutableStateOf(currentBaseUrl) }
    var connectionStatusMsg by remember { mutableStateOf<String?>(null) }
    var connectionSuccess by remember { mutableStateOf<Boolean?>(null) }
    var isTestingConnection by remember { mutableStateOf(false) }

    var localContacts by remember {
        mutableStateOf(
            if (contactsList.isNotEmpty()) contactsList else listOf(
                ContactData("1", "Servicios de Emergencia", "Emergencias", "911", isPrimary = false, isDefault = true)
            )
        )
    }

    val displayContacts = if (contactsList.isNotEmpty()) contactsList else localContacts
    val primaryContact = displayContacts.firstOrNull { it.isPrimary } ?: displayContacts.firstOrNull { !it.isDefault }

    var hrAlertEnabled by remember(alertSettings) { mutableStateOf(alertSettings.hrAlertEnabled) }
    var fallDetectionEnabled by remember(alertSettings) { mutableStateOf(alertSettings.fallDetectionEnabled) }
    var lowBatteryEnabled by remember(alertSettings) { mutableStateOf(alertSettings.lowBatteryEnabled) }
    var lowSpO2AlertEnabled by remember(alertSettings) { mutableStateOf(alertSettings.lowSpO2AlertEnabled) }
    var medRemindersEnabled by remember(alertSettings) { mutableStateOf(alertSettings.medRemindersEnabled) }

    var quietModeEnabled by remember(alertSettings) { mutableStateOf(alertSettings.quietModeEnabled) }
    var showAddContactDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    var selectedName by remember { mutableStateOf("") }
    var selectedPhone by remember { mutableStateOf("") }
    var showRelationshipDialog by remember { mutableStateOf(false) }

    val pickContactLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickContact()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val cursor = context.contentResolver.query(uri, null, null, null, null)
                if (cursor != null && cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                    val idIdx = cursor.getColumnIndex(ContactsContract.Contacts._ID)
                    val hasPhoneIdx = cursor.getColumnIndex(ContactsContract.Contacts.HAS_PHONE_NUMBER)

                    val name = if (nameIdx >= 0) cursor.getString(nameIdx) ?: "Contacto" else "Contacto"
                    val id = if (idIdx >= 0) cursor.getString(idIdx) else ""
                    val hasPhone = if (hasPhoneIdx >= 0) cursor.getInt(hasPhoneIdx) > 0 else false
                    cursor.close()

                    var phone = ""
                    if (id.isNotBlank() && hasPhone) {
                        val phoneCursor = context.contentResolver.query(
                            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                            null,
                            ContactsContract.CommonDataKinds.Phone.CONTACT_ID + " = ?",
                            arrayOf(id),
                            null
                        )
                        if (phoneCursor != null && phoneCursor.moveToFirst()) {
                            val numIdx = phoneCursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                            if (numIdx >= 0) {
                                phone = phoneCursor.getString(numIdx) ?: ""
                            }
                            phoneCursor.close()
                        }
                    }

                    selectedName = name
                    selectedPhone = phone
                    showRelationshipDialog = true
                }
            } catch (_: Exception) {}
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            pickContactLauncher.launch(null)
        }
    }

    val okColorVal = MaterialTheme.colorScheme.okColor

    fun saveCurrentSettings() {
        val updated = alertSettings.copy(
            minHeartRate = minHeartRate,
            maxHeartRate = maxHeartRate,
            minSpO2 = minSpO2,
            hrAlertEnabled = hrAlertEnabled,
            fallDetectionEnabled = fallDetectionEnabled,
            lowBatteryEnabled = lowBatteryEnabled,
            lowSpO2AlertEnabled = lowSpO2AlertEnabled,
            medRemindersEnabled = medRemindersEnabled,
            quietModeEnabled = quietModeEnabled
        )
        onUpdateAlertSettings(updated)

        try {
            val prefs = context.getSharedPreferences("pulso_umbrales", Context.MODE_PRIVATE)
            prefs.edit()
                .putInt("bpm_min", minHeartRate)
                .putInt("bpm_max", maxHeartRate)
                .putInt("spo2_min", minSpO2)
                .apply()
        } catch (_: Exception) {}
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
    ) {
        // Header (Sin botón de volver al inicio)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.primary)
                .padding(top = 22.dp, bottom = 20.dp, start = 16.dp, end = 16.dp)
        ) {
            Column {
                Text(
                    text = "Configuración de Alertas",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Umbrales, contactos y cuenta",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.95f)
                )
            }
        }

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Card Perfil del Paciente (Solo Lectura)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = Tailwind.cardBorder,
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Perfil",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Perfil del Paciente",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = patientProfile.name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "• Edad: ${patientProfile.age} años\n• Tipo de sangre: ${patientProfile.bloodType}\n• Alergias y padecimientos: ${patientProfile.conditions}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Card Apariencia (Modo Oscuro / Claro)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = Tailwind.cardBorder,
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NightlightRound,
                            contentDescription = "Apariencia",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Apariencia Visual",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    ConfigSwitchRow(
                        title = "Modo Oscuro / Modo Claro",
                        subtitle = if (isDarkMode) "Tema Oscuro Activo" else "Tema Claro Activo",
                        checked = isDarkMode,
                        onCheckedChange = { onToggleDarkMode(it) }
                    )
                }
            }

            // Card Umbrales de Frecuencia Cardíaca
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = Tailwind.cardBorder,
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = "Corazón",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Umbrales de Frecuencia Cardíaca",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "MÍNIMO", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FilledIconButton(
                                    onClick = {
                                        if (minHeartRate > 40) {
                                            minHeartRate--
                                            saveCurrentSettings()
                                        }
                                    },
                                    modifier = Modifier.size(36.dp),
                                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Text("-", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                }
                                Text(
                                    text = "$minHeartRate BPM",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                FilledIconButton(
                                    onClick = {
                                        if (minHeartRate < maxHeartRate - 10) {
                                            minHeartRate++
                                            saveCurrentSettings()
                                        }
                                    },
                                    modifier = Modifier.size(36.dp),
                                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "MÁXIMO", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FilledIconButton(
                                    onClick = {
                                        if (maxHeartRate > minHeartRate + 10) {
                                            maxHeartRate--
                                            saveCurrentSettings()
                                        }
                                    },
                                    modifier = Modifier.size(36.dp),
                                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Text("-", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                }
                                Text(
                                    text = "$maxHeartRate BPM",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                FilledIconButton(
                                    onClick = {
                                        if (maxHeartRate < 180) {
                                            maxHeartRate++
                                            saveCurrentSettings()
                                        }
                                    },
                                    modifier = Modifier.size(36.dp),
                                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                    ) {
                        val width = size.width
                        val height = size.height

                        drawRoundRect(
                            color = PulsoAmberWarning,
                            topLeft = Offset(0f, 0f),
                            size = Size(width * 0.25f, height),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                        drawRoundRect(
                            color = okColorVal,
                            topLeft = Offset(width * 0.25f + 4.dp.toPx(), 0f),
                            size = Size(width * 0.50f - 8.dp.toPx(), height),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                        drawRoundRect(
                            color = Color(0xFFD64545),
                            topLeft = Offset(width * 0.75f, 0f),
                            size = Size(width * 0.25f, height),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }


                }
            }

            // Card SpO₂
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = Tailwind.cardBorder,
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Opacity,
                            contentDescription = "SpO2",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Umbral de Oxígeno en Sangre (SpO₂)",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ALERTA SI BAJA DE",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilledIconButton(
                                onClick = {
                                    if (minSpO2 > 85) {
                                        minSpO2--
                                        saveCurrentSettings()
                                    }
                                },
                                modifier = Modifier.size(34.dp),
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Text("-", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = "$minSpO2%",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp),
                                color = MaterialTheme.colorScheme.primary
                            )
                            FilledIconButton(
                                onClick = {
                                    if (minSpO2 < 98) {
                                        minSpO2++
                                        saveCurrentSettings()
                                    }
                                },
                                modifier = Modifier.size(34.dp),
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Text("+", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(text = "≥98%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text(text = "Excelente", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.okContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(text = "95-97%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.okColor)
                                Text(text = "Normal", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(text = "<95%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                                Text(text = "Peligro", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Card Contactos
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = Tailwind.cardBorder,
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Contactos de Emergencia (${displayContacts.size})",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Toca la estrella ⭐ para elegir cuál es el contacto principal",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    displayContacts.forEachIndexed { index, contact ->
                        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 8.dp))

                        val isPrimary = contact.isPrimary || (primaryContact?.id == contact.id && !contact.isDefault)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (isPrimary) PulsoAmberSoft else MaterialTheme.colorScheme.primaryContainer
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isPrimary) Icons.Default.Star else Icons.Default.Person,
                                        contentDescription = "Contacto",
                                        tint = if (isPrimary) PulsoAmberWarning else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = contact.name,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (isPrimary) {
                                            Surface(
                                                color = PulsoAmberSoft,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = "Principal",
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = PulsoAmberWarning
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "${contact.role} • ${contact.phone}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (!contact.isDefault) {
                                    IconButton(
                                        onClick = {
                                            onSetPrimaryContact(contact.id)
                                            localContacts = localContacts.map {
                                                it.copy(isPrimary = (it.id == contact.id))
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (isPrimary) Icons.Default.Star else Icons.Outlined.StarBorder,
                                            contentDescription = "Marcar Principal",
                                            tint = if (isPrimary) PulsoAmberWarning else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                if (!contact.isDefault) {
                                    IconButton(
                                        onClick = {
                                            onRemoveContact(contact.id)
                                            localContacts = localContacts.filter { it.id != contact.id }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Eliminar",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedButton(
                        onClick = {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
                                pickContactLauncher.launch(null)
                            } else {
                                permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Agregar Contacto", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Card Alertas y Notificaciones (Switches)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = Tailwind.cardBorder,
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Notificaciones",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Alertas y Notificaciones",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    ConfigSwitchRow("Alerta de Frecuencia Cardíaca", "Avisa si sale del rango configurado", hrAlertEnabled) {
                        hrAlertEnabled = it
                        saveCurrentSettings()
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 4.dp))

                    ConfigSwitchRow("Detección de Caídas", "Alerta por impactos o caídas del adulto mayor", fallDetectionEnabled, isRecommended = true) {
                        fallDetectionEnabled = it
                        saveCurrentSettings()
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 4.dp))

                    ConfigSwitchRow("Batería Baja del Smartwatch", "Avisa cuando la batería sea menor al 20%", lowBatteryEnabled) {
                        lowBatteryEnabled = it
                        saveCurrentSettings()
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 4.dp))

                    ConfigSwitchRow("Alerta de SpO₂ Bajo", "Notifica caídas de oxígeno en sangre", lowSpO2AlertEnabled) {
                        lowSpO2AlertEnabled = it
                        saveCurrentSettings()
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 4.dp))

                    ConfigSwitchRow("Recordatorios de Medicamentos", "Alertas 10 minutos antes de cada toma", medRemindersEnabled) {
                        medRemindersEnabled = it
                        saveCurrentSettings()
                    }
                }
            }

            // Botón Cerrar Sesión
            Button(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(imageVector = Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Cerrar Sesión",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }

    // Modal Agregar Contacto
    if (showAddContactDialog) {
        var cName by remember { mutableStateOf("") }
        var cRole by remember { mutableStateOf("") }
        var cPhone by remember { mutableStateOf("") }
        var makePrimary by remember { mutableStateOf(false) }

        val modalTextFieldColors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            cursorColor = MaterialTheme.colorScheme.primary,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline
        )

        AlertDialog(
            onDismissRequest = { showAddContactDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(text = "Nuevo Contacto de Emergencia", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = cName,
                        onValueChange = { cName = it },
                        label = { Text("Nombre completo", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        colors = modalTextFieldColors,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            capitalization = KeyboardCapitalization.Words
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = cRole,
                        onValueChange = { cRole = it },
                        label = { Text("Parentesco / Rol (ej. Hijo)", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        colors = modalTextFieldColors,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            capitalization = KeyboardCapitalization.Words
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = cPhone,
                        onValueChange = { input ->
                            cPhone = input.filter { char -> char.isDigit() || char == '+' || char == ' ' || char == '-' }
                        },
                        label = { Text("Teléfono (ej. +52 55 1234 5678)", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        placeholder = { Text("+52 55 1234 5678") },
                        colors = modalTextFieldColors,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = makePrimary,
                            onCheckedChange = { makePrimary = it }
                        )
                        Text(text = "Establecer como Contacto Principal", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (cName.isNotBlank() && cPhone.isNotBlank()) {
                            val newC = ContactData(
                                id = System.currentTimeMillis().toString(),
                                name = cName,
                                role = cRole.ifBlank { "Contacto" },
                                phone = cPhone,
                                isPrimary = makePrimary
                            )
                            onAddContact(newC)
                            if (makePrimary) {
                                onSetPrimaryContact(newC.id)
                                localContacts = localContacts.map { it.copy(isPrimary = false) } + newC
                            } else {
                                localContacts = localContacts + newC
                            }
                        }
                        showAddContactDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Agregar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddContactDialog = false }) {
                    Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    if (showRelationshipDialog) {
        var cRole by remember { mutableStateOf("Familiar") }
        var makePrimary by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showRelationshipDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(text = "Confirmar Contacto de Emergencia", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(text = "Nombre: $selectedName", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(text = "Teléfono: $selectedPhone", color = MaterialTheme.colorScheme.onSurfaceVariant)

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "Selecciona el parentesco / rol:", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)

                    val roles = listOf("Familiar", "Madre", "Padre", "Hijo/a", "Esposo/a", "Doctor", "Amigo/a")
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        roles.forEach { role ->
                            FilterChip(
                                selected = cRole == role,
                                onClick = { cRole = role },
                                label = { Text(role, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = makePrimary,
                            onCheckedChange = { makePrimary = it }
                        )
                        Text(text = "Establecer como Contacto Principal", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (selectedName.isNotBlank() && selectedPhone.isNotBlank()) {
                            val newC = ContactData(
                                id = System.currentTimeMillis().toString(),
                                name = selectedName,
                                role = cRole,
                                phone = selectedPhone,
                                isPrimary = makePrimary
                            )
                            onAddContact(newC)
                            if (makePrimary) {
                                onSetPrimaryContact(newC.id)
                                localContacts = localContacts.map { it.copy(isPrimary = false) } + newC
                            } else {
                                localContacts = localContacts + newC
                            }
                        }
                        showRelationshipDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Guardar Contacto", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRelationshipDialog = false }) {
                    Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun ConfigSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    isRecommended: Boolean = false,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                if (isRecommended) {
                    Surface(
                        color = MaterialTheme.colorScheme.okContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "Recomendado",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.okColor
                        )
                    }
                }
            }
            Text(text = subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = MaterialTheme.colorScheme.primary)
        )
    }
}
