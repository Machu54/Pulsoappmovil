package com.example.pulsoappmovil

import android.Manifest
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.work.*
import com.example.pulsoappmovil.data.PulsoBackgroundSyncWorker
import com.example.pulsoappmovil.data.PulsoSyncService
import com.example.pulsoappmovil.ui.components.PulsoSplashScreen
import com.example.pulsoappmovil.ui.screens.*
import com.example.pulsoappmovil.ui.theme.PulsoBrandPrimary
import com.example.pulsoappmovil.ui.theme.PulsoRedAlert
import com.example.pulsoappmovil.ui.theme.PulsoappmovilTheme
import com.example.pulsoappmovil.ui.viewmodel.PulsoViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)
        enableEdgeToEdge()
        registerBackgroundWorker()
        setContent {
            val viewModel: PulsoViewModel = viewModel()
            val isDarkMode by viewModel.isDarkMode.collectAsState()
            val isLoggedIn by viewModel.isLoggedIn.collectAsState()
            var showSplash by remember { mutableStateOf(true) }

            PulsoappmovilTheme(darkTheme = isDarkMode) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    Crossfade(
                        targetState = isLoggedIn,
                        animationSpec = tween(380, easing = FastOutSlowInEasing),
                        label = "auth_crossfade"
                    ) { loggedIn ->
                        if (!loggedIn) {
                            LoginScreen(
                                onLoginSuccess = { email, pass, callback ->
                                    viewModel.login(email, pass, callback)
                                },
                                onRegisterSuccess = { name, email, pass, callback ->
                                    viewModel.register(name, email, pass, "", callback)
                                }
                            )
                        } else {
                            PulsoAppMainScreen(viewModel = viewModel)
                        }
                    }

                    AnimatedVisibility(
                        visible = showSplash,
                        exit = fadeOut(animationSpec = tween(420, easing = FastOutSlowInEasing)) +
                                scaleOut(targetScale = 1.04f, animationSpec = tween(420, easing = FastOutSlowInEasing)),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        PulsoSplashScreen(
                            onFinished = { showSplash = false },
                            isDarkMode = isDarkMode
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val modulo = intent?.getStringExtra("destino_modulo")
        intent?.removeExtra("destino_modulo")
        // Module handling delegated to ViewModel via activeInstance or LaunchedEffect
    }

    private fun registerBackgroundWorker() {
        try {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val periodicRequest = PeriodicWorkRequestBuilder<PulsoBackgroundSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(applicationContext).enqueueUniquePeriodicWork(
                "pulso_bg_sync",
                ExistingPeriodicWorkPolicy.KEEP,
                periodicRequest
            )
        } catch (_: Exception) {}
    }

    override fun onStop() {
        super.onStop()
        try {
            val oneTimeRequest = OneTimeWorkRequestBuilder<PulsoBackgroundSyncWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(applicationContext).enqueue(oneTimeRequest)
        } catch (_: Exception) {}
    }
}

@Composable
fun PulsoAppMainScreen(
    viewModel: PulsoViewModel = viewModel()
) {
    val navController = rememberNavController()

    val healthDataState by viewModel.healthDataState.collectAsState()
    val alertSettings by viewModel.alertSettingsState.collectAsState()
    val alertHistory by viewModel.alertHistoryState.collectAsState()
    val contactsList by viewModel.contactsState.collectAsState()
    val primaryContact by viewModel.primaryContact.collectAsState()
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val patientProfile by viewModel.patientProfileState.collectAsState()
    val medicationsList by viewModel.medicationsState.collectAsState()
    val notificationsList by viewModel.notificationsState.collectAsState()
    val isLoggedIn by viewModel.isLoggedIn.collectAsState()
    val targetModule by viewModel.targetModule.collectAsState()

    val context = LocalContext.current

    // Notification Permission Launcher (Android 13+)
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        (context as? Activity)?.intent?.let { intent ->
            val mod = intent.getStringExtra("destino_modulo")
            intent.removeExtra("destino_modulo")
            if (!mod.isNullOrBlank()) {
                viewModel.navigateToModule(mod)
            }
        }
    }

    val healthPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { _ ->
        viewModel.checkSdkAndPermissions()
    }

    LaunchedEffect(isLoggedIn) {
        if (isLoggedIn) {
            while (true) {
                viewModel.cargarMedicamentos()
                viewModel.cargarPerfilPaciente()
                viewModel.cargarNotificaciones()
                viewModel.cargarUsuarioActual()
                delay(4000L)
            }
        }
    }

    // Detectar notificaciones nuevas de citas (24 hrs antes) y lanzar notificación local en Android
    LaunchedEffect(notificationsList, isLoggedIn) {
        if (!isLoggedIn || notificationsList.isEmpty()) return@LaunchedEffect

        val prefs = context.getSharedPreferences("pulso_notificaciones_vistas", Context.MODE_PRIVATE)
        val vistas = prefs.getStringSet("ids_notificados", emptySet())?.toMutableSet() ?: mutableSetOf()
        var huboNuevas = false

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "pulso_citas_medicas"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Recordatorios de Citas Médicas",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avisos 24 horas antes de consultas y eventos médicos"
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        notificationsList.forEach { notif ->
            val idNotif = notif.id.toString()
            val tipo = (notif.tipo ?: "").lowercase()
            val esCita24h = tipo.contains("cita") || idNotif.startsWith("cita_24h_")

            if (esCita24h && !notif.leida && !vistas.contains(idNotif)) {
                vistas.add(idNotif)
                huboNuevas = true

                val tapIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra("destino_modulo", "inicio")
                }
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    idNotif.hashCode(),
                    tapIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val builder = NotificationCompat.Builder(context, channelId)
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle(notif.titulo.ifBlank { "Recordatorio de Cita Médica" })
                    .setContentText(notif.mensaje)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(notif.mensaje))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .setContentIntent(pendingIntent)

                val tienePermiso = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

                if (tienePermiso) {
                    notificationManager.notify(idNotif.hashCode(), builder.build())
                }
            }
        }

        if (huboNuevas) {
            prefs.edit().putStringSet("ids_notificados", vistas).apply()
        }
    }

    NavHost(
        navController = navController,
        startDestination = "main_pager",
        enterTransition = { fadeIn(animationSpec = tween(260, easing = FastOutSlowInEasing)) + slideInHorizontally(initialOffsetX = { (it * 0.08f).toInt() }, animationSpec = tween(260, easing = FastOutSlowInEasing)) },
        exitTransition = { fadeOut(animationSpec = tween(220, easing = FastOutSlowInEasing)) + slideOutHorizontally(targetOffsetX = { -(it * 0.08f).toInt() }, animationSpec = tween(220, easing = FastOutSlowInEasing)) },
        popEnterTransition = { fadeIn(animationSpec = tween(260, easing = FastOutSlowInEasing)) + slideInHorizontally(initialOffsetX = { -(it * 0.08f).toInt() }, animationSpec = tween(260, easing = FastOutSlowInEasing)) },
        popExitTransition = { fadeOut(animationSpec = tween(220, easing = FastOutSlowInEasing)) + slideOutHorizontally(targetOffsetX = { (it * 0.08f).toInt() }, animationSpec = tween(220, easing = FastOutSlowInEasing)) }
    ) {
        composable("main_pager") {
            val pagerState = rememberPagerState(initialPage = 2, pageCount = { 5 })
            val coroutineScope = rememberCoroutineScope()
            var lastBackPressedTime by remember { mutableLongStateOf(0L) }

            LaunchedEffect(targetModule) {
                targetModule?.let { mod ->
                    val page = when (mod.lowercase()) {
                        "mediciones", "salud" -> 0
                        "medicamentos", "medicinas" -> 1
                        "emergencia" -> 3
                        else -> 2
                    }
                    pagerState.animateScrollToPage(page)
                    viewModel.navigateToModule(null)
                }
            }

            // Lógica inteligente de BackHandler para las 5 pestañas del HorizontalPager
            BackHandler {
                if (pagerState.currentPage != 2) {
                    // Si el usuario no está en Inicio, regresa suavemente a la pestaña central Inicio (índice 2)
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(2)
                    }
                } else {
                    // Si ya está en Inicio, requiere doble pulsación en <2 segundos para cerrar la Activity
                    val currentTime = System.currentTimeMillis()
                    if (currentTime - lastBackPressedTime < 2000) {
                        (context as? Activity)?.finish()
                    } else {
                        lastBackPressedTime = currentTime
                        Toast.makeText(context, "Presiona atrás de nuevo para salir", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        // 1. Salud (ícono de corazón) - Índice 0
                        NavigationBarItem(
                            selected = pagerState.currentPage == 0,
                            onClick = {
                                coroutineScope.launch { pagerState.animateScrollToPage(0) }
                            },
                            icon = { Icon(Icons.Default.Favorite, contentDescription = "Salud") },
                            label = { Text("Salud", maxLines = 1, softWrap = false, fontSize = 11.5.sp, fontWeight = if (pagerState.currentPage == 0) FontWeight.Bold else FontWeight.Medium) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = PulsoBrandPrimary,
                                selectedTextColor = PulsoBrandPrimary,
                                indicatorColor = PulsoBrandPrimary.copy(alpha = 0.16f),
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        // 2. Medicinas (ícono de frasco médico) - Índice 1
                        NavigationBarItem(
                            selected = pagerState.currentPage == 1,
                            onClick = {
                                coroutineScope.launch { pagerState.animateScrollToPage(1) }
                            },
                            icon = { Icon(Icons.Default.Medication, contentDescription = "Medicinas") },
                            label = { Text("Medicinas", maxLines = 1, softWrap = false, fontSize = 11.5.sp, fontWeight = if (pagerState.currentPage == 1) FontWeight.Bold else FontWeight.Medium) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = PulsoBrandPrimary,
                                selectedTextColor = PulsoBrandPrimary,
                                indicatorColor = PulsoBrandPrimary.copy(alpha = 0.16f),
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        // 3. Inicio (ícono de casa, en el centro como pestaña principal) - Índice 2
                        NavigationBarItem(
                            selected = pagerState.currentPage == 2,
                            onClick = {
                                coroutineScope.launch { pagerState.animateScrollToPage(2) }
                            },
                            icon = { Icon(Icons.Default.Home, contentDescription = "Inicio") },
                            label = { Text("Inicio", maxLines = 1, softWrap = false, fontSize = 11.5.sp, fontWeight = if (pagerState.currentPage == 2) FontWeight.Bold else FontWeight.Medium) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = PulsoBrandPrimary,
                                selectedTextColor = PulsoBrandPrimary,
                                indicatorColor = PulsoBrandPrimary.copy(alpha = 0.16f),
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        // 4. Emergencia (ícono de triángulo de alerta en color rojo suave/coral) - Índice 3
                        NavigationBarItem(
                            selected = pagerState.currentPage == 3,
                            onClick = {
                                coroutineScope.launch { pagerState.animateScrollToPage(3) }
                            },
                            icon = { Icon(Icons.Default.Warning, contentDescription = "Emergencia") },
                            label = { Text("Emergencia", maxLines = 1, softWrap = false, fontSize = 11.sp, fontWeight = if (pagerState.currentPage == 3) FontWeight.Bold else FontWeight.Medium) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = PulsoRedAlert,
                                selectedTextColor = PulsoRedAlert,
                                indicatorColor = PulsoRedAlert.copy(alpha = 0.18f),
                                unselectedIconColor = PulsoRedAlert.copy(alpha = 0.8f),
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        // 5. Ajustes (ícono de campana en el extremo derecho) - Índice 4
                        NavigationBarItem(
                            selected = pagerState.currentPage == 4,
                            onClick = {
                                coroutineScope.launch { pagerState.animateScrollToPage(4) }
                            },
                            icon = { Icon(Icons.Default.Notifications, contentDescription = "Ajustes") },
                            label = { Text("Ajustes", maxLines = 1, softWrap = false, fontSize = 11.5.sp, fontWeight = if (pagerState.currentPage == 4) FontWeight.Bold else FontWeight.Medium) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = PulsoBrandPrimary,
                                selectedTextColor = PulsoBrandPrimary,
                                indicatorColor = PulsoBrandPrimary.copy(alpha = 0.16f),
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            ) { innerPadding ->
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) { page ->
                    when (page) {
                        0 -> HealthHistoryScreen(
                            healthState = healthDataState,
                            patientProfile = patientProfile,
                            alertHistoryList = alertHistory,
                            onRequestHealthPermissions = {
                                healthPermissionLauncher.launch(viewModel.healthConnectPermissions)
                            },
                            onSelectHealthRange = { range ->
                                viewModel.selectHealthRange(range)
                            },
                            onBack = {
                                coroutineScope.launch { pagerState.animateScrollToPage(2) }
                            }
                        )
                        1 -> MedicationsScreen(
                            medicationsList = medicationsList,
                            onAddMedication = { med ->
                                viewModel.addMedication(med)
                            },
                            onToggleTaken = { id, date ->
                                viewModel.toggleMedicationTaken(id, date)
                            },
                            onRemoveMedication = { id ->
                                viewModel.removeMedication(id)
                            },
                            onRefresh = {
                                viewModel.cargarMedicamentos()
                            },
                            onBack = {
                                coroutineScope.launch { pagerState.animateScrollToPage(2) }
                            },
                            viewModel = viewModel
                        )
                        2 -> HomeScreen(
                            healthState = healthDataState,
                            patientProfile = patientProfile,
                            medicationsList = medicationsList,
                            notificationsList = notificationsList,
                            onRequestHealthPermissions = {
                                healthPermissionLauncher.launch(viewModel.healthConnectPermissions)
                            },
                            onNavigateToEmergency = {
                                coroutineScope.launch { pagerState.animateScrollToPage(3) }
                            },
                            onNavigateToHealthHistory = {
                                coroutineScope.launch { pagerState.animateScrollToPage(0) }
                            },
                            onNavigateToMedications = {
                                coroutineScope.launch { pagerState.animateScrollToPage(1) }
                            },
                            onNavigateToAlertConfig = {
                                coroutineScope.launch { pagerState.animateScrollToPage(4) }
                            },
                            onMarkAsRead = { id ->
                                viewModel.marcarNotificacionLeida(id)
                            },
                            onDeleteNotification = { id ->
                                viewModel.eliminarNotificacion(id)
                            }
                        )
                        3 -> EmergencyScreen(
                            primaryContact = primaryContact,
                            patientProfile = patientProfile,
                            contactsList = contactsList,
                            alertHistoryList = alertHistory,
                            onBack = {
                                coroutineScope.launch { pagerState.animateScrollToPage(2) }
                            }
                        )
                        4 -> AlertConfigScreen(
                            alertSettings = alertSettings,
                            onUpdateAlertSettings = { updatedSettings ->
                                viewModel.updateAlertSettings(updatedSettings)
                            },
                            patientProfile = patientProfile,
                            onUpdatePatientProfile = { profile ->
                                viewModel.savePatientProfile(profile)
                            },
                            contactsList = contactsList,
                            onSetPrimaryContact = { contactId ->
                                viewModel.setPrimaryContact(contactId)
                            },
                            onAddContact = { contact ->
                                viewModel.addContact(contact)
                            },
                            onRemoveContact = { contactId ->
                                viewModel.removeContact(contactId)
                            },
                            currentBaseUrl = viewModel.getBaseUrl(),
                            onTestConnection = { url, callback ->
                                viewModel.testConnection(url, callback)
                            },
                            isDarkMode = isDarkMode,
                            onToggleDarkMode = { enabled ->
                                viewModel.setDarkMode(enabled)
                            },
                            onLogout = {
                                viewModel.logout()
                            },
                            onBack = {
                                coroutineScope.launch { pagerState.animateScrollToPage(2) }
                            }
                        )
                    }
                }
            }
        }
        composable("login") {
            // Fallback
        }
    }
}