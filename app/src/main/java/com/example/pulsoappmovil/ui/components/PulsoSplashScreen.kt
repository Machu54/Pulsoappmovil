package com.example.pulsoappmovil.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun PulsoSplashScreen(
    onFinished: () -> Unit,
    isDarkMode: Boolean = false
) {
    val bgColors = if (isDarkMode) {
        listOf(Color(0xFF102224), Color(0xFF162E30))
    } else {
        listOf(Color(0xFFE9F2F1), Color(0xFFFFFFFF))
    }

    val textColor = if (isDarkMode) Color(0xFFE8F1F0) else Color(0xFF1F3B3D)
    val subtitleColor = if (isDarkMode) Color(0xFF9AB0B2) else Color(0xFF5C7678)
    val trackColor = if (isDarkMode) Color(0xFF2A4245) else Color(0xFFDFE9E7)

    // Infinite transition for waves and heartbeat
    val infiniteTransition = rememberInfiniteTransition(label = "splash_transition")

    val waveScale1 by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_scale_1"
    )

    val waveAlpha1 by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_alpha_1"
    )

    val waveScale2 by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, delayMillis = 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_scale_2"
    )

    val waveAlpha2 by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, delayMillis = 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_alpha_2"
    )

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.10f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    // Progress bar animation from 0f to 1f over 1700ms
    val progressAnimatable = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progressAnimatable.animateTo(
            targetValue = 1f,
            animationSpec = tween(1700, easing = LinearEasing)
        )
        delay(100L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(bgColors)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(160.dp)
            ) {
                // Wave 1
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .scale(waveScale1)
                        .clip(CircleShape)
                        .background(Color(0xFF4A9C9C).copy(alpha = waveAlpha1))
                )
                // Wave 2
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .scale(waveScale2)
                        .clip(CircleShape)
                        .background(Color(0xFF4A9C9C).copy(alpha = waveAlpha2))
                )
                // Main logo container
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(104.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(Color(0xFF2D6E73))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = "Pulso Logo",
                        tint = Color.White,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Pulso",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Monitoreo de salud",
                fontSize = 15.sp,
                color = subtitleColor
            )

            Spacer(modifier = Modifier.height(48.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LinearProgressIndicator(
                    progress = { progressAnimatable.value },
                    modifier = Modifier
                        .width(160.dp)
                        .height(4.dp)
                        .clip(CircleShape),
                    color = Color(0xFF2D6E73),
                    trackColor = trackColor
                )

                Text(
                    text = "Sincronizando datos...",
                    fontSize = 12.sp,
                    color = subtitleColor
                )
            }
        }
    }
}
