package com.example.pulsoappmovil.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Sistema de diseño inspirado en Tailwind CSS (Espaciados, Radios, Bordes y Accesibilidad)
object Tailwind {
    // Escala de espaciado (Tailwind space scale)
    val space05 = 2.dp
    val space1 = 4.dp
    val space2 = 8.dp
    val space3 = 12.dp
    val space4 = 16.dp
    val space5 = 20.dp
    val space6 = 24.dp
    val space8 = 32.dp
    val space10 = 40.dp
    val space12 = 48.dp

    // Radios de esquinas redondeadas (16dp - 24dp según la guía de estilo de Pulso)
    val roundedSm = RoundedCornerShape(8.dp)
    val roundedMd = RoundedCornerShape(12.dp)
    val roundedLg = RoundedCornerShape(16.dp)
    val roundedXl = RoundedCornerShape(20.dp)
    val rounded2Xl = RoundedCornerShape(24.dp)
    val roundedFull = RoundedCornerShape(999.dp)

    // Accesibilidad para adultos mayores (WCAG AA/AAA)
    val minTouchTarget = 48.dp
    val buttonHeight = 52.dp
    val largeButtonHeight = 58.dp

    // Borde estándar de tarjeta adaptativo a modo claro/oscuro
    val cardBorder: BorderStroke
        @Composable
        get() = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)

    fun border(color: Color, width: androidx.compose.ui.unit.Dp = 1.dp) = BorderStroke(width, color)
}
