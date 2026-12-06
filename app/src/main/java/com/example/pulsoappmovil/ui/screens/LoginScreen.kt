package com.example.pulsoappmovil.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pulsoappmovil.R
import com.example.pulsoappmovil.ui.theme.*

@Composable
fun LoginScreen(
    onLoginSuccess: (String, String, (Boolean, String?) -> Unit) -> Unit,
    onRegisterSuccess: (String, String, String, (Boolean, String?) -> Unit) -> Unit = { _, _, _, _ -> }
) {
    var isRegistering by remember { mutableStateOf(false) }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var legalAccepted by remember { mutableStateOf(false) }

    var passwordVisible by remember { mutableStateOf(false) }
    var passwordFocused by remember { mutableStateOf(false) }
    var attemptedSubmit by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        cursorColor = MaterialTheme.colorScheme.primary,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline
    )

    val isNameError = isRegistering && attemptedSubmit && name.isBlank()
    val isEmailError = attemptedSubmit && email.isBlank()
    val isPasswordError = attemptedSubmit && password.isBlank()
    val isConfirmError = isRegistering && ((attemptedSubmit && confirmPassword.isBlank()) || (confirmPassword.isNotEmpty() && confirmPassword != password))
    val isLegalError = isRegistering && attemptedSubmit && !legalAccepted

    val submitAction = {
        attemptedSubmit = true
        if (isRegistering) {
            val hasMinLength = password.length >= 8
            val hasUppercase = password.any { it.isUpperCase() }
            val hasDigit = password.any { it.isDigit() }
            val hasSpecial = password.any { !it.isLetterOrDigit() }

            if (name.isBlank() || email.isBlank() || password.isBlank() || confirmPassword.isBlank()) {
                errorMessage = "Por favor completa todos los campos"
            } else if (!hasMinLength || !hasUppercase || !hasDigit || !hasSpecial) {
                errorMessage = "La contraseña no es segura. Debe cumplir con todos los requisitos de seguridad."
            } else if (password != confirmPassword) {
                errorMessage = "Las contraseñas no coinciden. Por favor verifícalas."
            } else if (!legalAccepted) {
                errorMessage = "Debes aceptar el Aviso de Privacidad y los Términos y Condiciones para continuar."
            } else {
                isLoading = true
                errorMessage = null
                onRegisterSuccess(name, email, password) { success, msg ->
                    isLoading = false
                    if (!success) {
                        errorMessage = msg
                    }
                }
            }
        } else {
            if (email.isNotBlank() && password.isNotBlank()) {
                isLoading = true
                errorMessage = null
                onLoginSuccess(email, password) { success, msg ->
                    isLoading = false
                    if (!success) {
                        errorMessage = msg
                    }
                }
            } else {
                errorMessage = "Por favor ingresa correo y contraseña válidos"
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(modifier = Modifier.height(20.dp))

        // Logo Circular con Gradiente
        Box(
            modifier = Modifier
                .size(92.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(PulsoBrand900, PulsoBrand700)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.size(82.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(id = R.drawable.pulso_logo),
                        contentDescription = "Logotipo Pulso",
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Pulso: Salud y Bienestar",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Monitoreo y cuidado inteligente de adultos mayores",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(28.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = Tailwind.rounded2Xl,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = Tailwind.cardBorder,
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = if (isRegistering) "Crear Cuenta" else "Iniciar Sesión",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (errorMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = Tailwind.roundedMd
                    ) {
                        Text(
                            text = errorMessage ?: "",
                            modifier = Modifier.padding(12.dp),
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (isRegistering) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { input ->
                            val filtered = input.filter { char ->
                                char.isLetter() || char.isWhitespace()
                            }
                            name = filtered
                            errorMessage = null
                        },
                        label = { Text("Nombre completo del cuidador/familiar") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Person, contentDescription = null, tint = if (isNameError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                        },
                        isError = isNameError,
                        colors = textFieldColors,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        singleLine = true,
                        shape = Tailwind.roundedXl,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; errorMessage = null },
                    label = { Text("Correo electrónico") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Email, contentDescription = null, tint = if (isEmailError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                    },
                    isError = isEmailError,
                    colors = textFieldColors,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    singleLine = true,
                    shape = Tailwind.roundedXl,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; errorMessage = null },
                    label = { Text("Contraseña") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = if (isPasswordError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                    },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Ver contraseña",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    isError = isPasswordError,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    colors = textFieldColors,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            submitAction()
                        }
                    ),
                    singleLine = true,
                    shape = Tailwind.roundedXl,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState ->
                            passwordFocused = focusState.isFocused
                        }
                )

                if (isRegistering && passwordFocused) {
                    val hasMinLength = password.length >= 8
                    val hasUppercase = password.any { it.isUpperCase() }
                    val hasDigit = password.any { it.isDigit() }
                    val hasSpecial = password.any { !it.isLetterOrDigit() }
                    val isTyping = password.isNotEmpty()

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = Tailwind.roundedMd
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Requisitos de seguridad:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            PasswordRequirementRow(text = "Mínimo 8 caracteres", met = hasMinLength, isTyping = isTyping)
                            PasswordRequirementRow(text = "Al menos una letra mayúscula", met = hasUppercase, isTyping = isTyping)
                            PasswordRequirementRow(text = "Al menos un número", met = hasDigit, isTyping = isTyping)
                            PasswordRequirementRow(text = "Al menos un símbolo especial (!@#\$%^&*)", met = hasSpecial, isTyping = isTyping)
                        }
                    }
                }

                if (isRegistering) {
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it; errorMessage = null },
                        label = { Text("Confirmar contraseña") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = if (isConfirmError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                        },
                        isError = isConfirmError,
                        supportingText = {
                            if (isConfirmError && confirmPassword.isNotEmpty() && confirmPassword != password) {
                                Text(
                                    text = "Las contraseñas no coinciden",
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        },
                        visualTransformation = PasswordVisualTransformation(),
                        colors = textFieldColors,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                submitAction()
                            }
                        ),
                        singleLine = true,
                        shape = Tailwind.roundedXl,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Surface(
                        color = if (isLegalError) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f) else Color.Transparent,
                        shape = Tailwind.roundedMd,
                        border = if (isLegalError) BorderStroke(1.dp, MaterialTheme.colorScheme.error) else null
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(
                                checked = legalAccepted,
                                onCheckedChange = { legalAccepted = it; errorMessage = null },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = MaterialTheme.colorScheme.primary,
                                    uncheckedColor = if (isLegalError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
                                )
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "He leído y acepto el",
                                    fontSize = 11.sp,
                                    color = if (isLegalError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Aviso de Privacidad",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isLegalError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                        textDecoration = TextDecoration.Underline,
                                        modifier = Modifier.clickable { showPrivacyDialog = true }
                                    )
                                    Text(
                                        text = "y los",
                                        fontSize = 11.sp,
                                        color = if (isLegalError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Términos y Condiciones",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isLegalError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                        textDecoration = TextDecoration.Underline,
                                        modifier = Modifier.clickable { showTermsDialog = true }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = submitAction,
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = Tailwind.roundedXl
                ) {
                    if (isLoading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "Despertando servidor...",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    } else {
                        Text(
                            text = if (isRegistering) "Registrarse" else "Iniciar Sesión",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Opción de alternar debajo del botón principal
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    TextButton(onClick = {
                        isRegistering = !isRegistering
                        attemptedSubmit = false
                        legalAccepted = false
                        errorMessage = null
                    }) {
                        Text(
                            text = if (isRegistering) "¿Ya tienes cuenta? Inicia sesión" else "¿No tienes cuenta? Regístrate aquí",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }

    // Diálogo del Aviso de Privacidad Integral
    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = Tailwind.rounded2Xl,
            title = {
                Text(
                    text = "Aviso de Privacidad Integral – “PULSO”",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Salud y Bienestar\n\n" +
                                "1. Responsable\n" +
                                "El equipo de desarrollo del proyecto “Pulso” (Gestión de Cuidado para Adultos Mayores), de la carrera de Ingeniería en Desarrollo y Gestión de Software de la Universidad Tecnológica de la Zona Metropolitana de Guadalajara (UTZMG), con domicilio en Carretera Santa Cruz-San Isidro Km. 4.5, 45640 Santa Cruz de las Flores, Jalisco, es responsable del tratamiento de sus datos personales, conforme a la Ley Federal de Protección de Datos Personales en Posesión de los Particulares.\n\n" +
                                "2. Datos personales que se recaban\n" +
                                "• Identificación y contacto: nombre, edad, domicilio y teléfono del adulto mayor, y nombre, parentesco y teléfono de sus contactos de emergencia, familiares o tutores.\n" +
                                "• Datos personales sensibles: historial médico, medicamentos y horarios de toma, y constantes vitales y registros biométricos capturados por dispositivos vinculados (como frecuencia cardíaca, oxigenación en sangre, pasos y sueño).\n" +
                                "• Ubicación: la ubicación del dispositivo, en los casos en que usted active las funciones que la requieran.\n" +
                                "• Datos de uso: registro de alertas y de acciones de emergencia realizadas desde la aplicación o la plataforma web.\n\n" +
                                "3. Finalidades\n" +
                                "Finalidades necesarias para el servicio:\n" +
                                "• Monitorear la salud y el bienestar del adulto mayor.\n" +
                                "• Detectar situaciones de riesgo y enviar alertas de emergencia.\n" +
                                "• Recordar la toma de medicamentos.\n" +
                                "• Generar reportes de seguimiento para las personas autorizadas.\n" +
                                "Finalidades que no son necesarias: ninguna. Sus datos no se usan para publicidad, mercadotecnia ni venta de información.\n\n" +
                                "4. Consentimiento para datos sensibles\n" +
                                "Para tratar sus datos personales sensibles requerimos su consentimiento expreso, que usted otorga al aceptar este aviso en la aplicación o en la plataforma web. Cuando la persona usuaria sea un adulto mayor que no pueda otorgarlo por sí misma, lo hará su tutor o representante legal acreditado.\n\n" +
                                "5. Transferencias de datos\n" +
                                "Sus datos personales y sensibles podrán compartirse con los familiares, tutores legales y profesionales de la salud que usted haya autorizado previamente en la plataforma, con el único fin de brindar asistencia oportuna y seguimiento médico. No se realizarán otras transferencias sin su consentimiento, salvo las que exija una autoridad competente conforme a la ley.\n\n" +
                                "6. Medidas de seguridad\n" +
                                "Implementamos medidas de seguridad técnicas, administrativas y físicas para proteger sus datos contra daño, pérdida, alteración, destrucción o acceso o uso no autorizado.\n\n" +
                                "7. Tecnologías en la plataforma web\n" +
                                "La plataforma web puede utilizar cookies o tecnologías similares solo para mantener su sesión y su correcto funcionamiento. No se usan con fines publicitarios. Puede deshabilitarlas desde su navegador, aunque algunas funciones podrían dejar de operar.\n\n" +
                                "8. Derechos ARCO, revocación y limitación del uso\n" +
                                "Usted tiene derecho a Acceder a sus datos, Rectificarlos, Cancelarlos u Oponerse a sus tratamientos (derechos ARCO), así como a revocar su consentimiento y a limitar el uso o la divulgación de sus datos.\n" +
                                "Para ejercerlos, envíe una solicitud que incluya su nombre, medio de respuesta, identificación y descripción clara a:\n" +
                                "Domicilio: Carretera Santa Cruz-San Isidro Km. 4.5, 45640 Santa Cruz de las Flores, Jalisco.\n\n" +
                                "9. Cambios al aviso de privacidad\n" +
                                "Cualquier modificación a este aviso se le notificará a través de la aplicación y de la plataforma web.\n\n" +
                                "Última actualización: 20 de noviembre de 2026",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 17.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        legalAccepted = true
                        showPrivacyDialog = false
                        errorMessage = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = Tailwind.roundedXl
                ) {
                    Text("Aceptar aviso", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Cerrar", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    // Diálogo de Términos y Condiciones
    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = Tailwind.rounded2Xl,
            title = {
                Text(
                    text = "Términos y Condiciones de Uso – “PULSO”",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Salud y Bienestar\n\n" +
                                "1. Aceptación\n" +
                                "Estos Términos y Condiciones regulan el uso de la aplicación móvil y la plataforma web “Pulso”, desarrolladas por el equipo del proyecto “Pulso” (Gestión de Cuidado para Adultos Mayores), de la carrera de Ingeniería en Desarrollo y Gestión de Software de la Universidad Tecnológica de la Zona Metropolitana de Guadalajara (UTZMG), con domicilio en Carretera Santa Cruz-San Isidro Km. 4.5, 45640 Santa Cruz de las Flores, Jalisco.\n\n" +
                                "Al instalar, registrarse o usar Pulso, usted declara haber leído y aceptado estos términos y el Aviso de Privacidad. Si no está de acuerdo, no debe usar Pulso.\n\n" +
                                "2. Qué es Pulso\n" +
                                "Pulso es una herramienta de apoyo para el cuidado de adultos mayores. Permite programar recordatorios de medicamentos, constantes vitales, configurar alertas y contactos de emergencia, iniciar llamadas y mensajes de ayuda, y compartir información con personas autorizadas.\n\n" +
                                "3. Pulso no es un dispositivo médico ni un servicio de emergencias\n" +
                                "Pulso es una herramienta de apoyo y seguimiento. No es un dispositivo médico, no diagnostica, no trata ni previene enfermedades, y no sustituye la valoración, el diagnóstico ni el tratamiento de un profesional de la salud. Tampoco sustituye al servicio de emergencias. En una emergencia, llame directamente al 911.\n\n" +
                                "4. Limitations del servicio\n" +
                                "Usted reconoce y acepta que los recordatorios y alertas pueden retrasarse por causas ajenas (batería, ahorro de energía, permisos, internet). Los datos de salud provienen de dispositivos de terceros y pueden tener retrasos.\n\n" +
                                "5. Requisitos y uso de la cuenta\n" +
                                "Para usar Pulso debe contar con un dispositivo compatible y conexión a internet. Information proporcionada debe ser veraz y actualizada.\n\n" +
                                "6. Personas autorizadas\n" +
                                "Usted decide con quién compartir su información. El Equipo no se hace responsable por el uso que las personas autorizadas hagan de la información.\n\n" +
                                "7. Uso permitido y prohibido\n" +
                                "Se prohíbe registrar datos de otra persona sin autorización, enviar alertas falsas, o intentar acceder sin autorización a cuentas o sistemas.\n\n" +
                                "8. Permisos del dispositivo\n" +
                                "Pulso puede solicitar permisos como notificaciones, alarmas exactas, acceso a datos de salud y ubicación opcional.\n\n" +
                                "9. infraestructura y Propiedad intelectual\n" +
                                "El nombre, logotipo, diseño, código y contenidos pertenecen al Equipo y/o a la UTZMG.\n\n" +
                                "10. Privacidad\n" +
                                "El tratamiento de sus datos se rige por el Aviso de Privacidad de Pulso.\n\n" +
                                "11. Limitación de responsabilidad\n" +
                                "El Equipo y la UTZMG no serán responsables por daños derivados del uso o imposibilidad de uso de Pulso, fallas de internet o decisiones médicas tomadas con base en la app.\n\n" +
                                "12. Disponibilidad y terminación\n" +
                                "El Equipo puede modificar o suspender Pulso con notificación razonable.\n\n" +
                                "13. Legislación y jurisdicción\n" +
                                "Estos términos se rigen por las leyes de los Estados Unidos Mexicanos y los tribunales de Jalisco.\n\n" +
                                "14. Contacto\n" +
                                "Teléfono: 33 4981 5577\n" +
                                "Domicilio: Carretera Santa Cruz-San Isidro Km. 4.5, 45640 Santa Cruz de las Flores, Jalisco.\n\n" +
                                "Última actualización: 20 de noviembre de 2026",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 17.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        legalAccepted = true
                        showTermsDialog = false
                        errorMessage = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = Tailwind.roundedXl
                ) {
                    Text("Aceptar términos", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTermsDialog = false }) {
                    Text("Cerrar", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun PasswordRequirementRow(text: String, met: Boolean, isTyping: Boolean) {
    val tintColor = when {
        met -> MaterialTheme.colorScheme.okColor
        isTyping -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = if (met) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = null,
            tint = tintColor,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            fontSize = 11.sp,
            color = tintColor,
            fontWeight = if (met || isTyping) FontWeight.Bold else FontWeight.Normal
        )
    }
}
