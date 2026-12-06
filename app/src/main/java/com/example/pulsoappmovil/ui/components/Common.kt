package com.example.pulsoappmovil.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pulsoappmovil.R
import com.example.pulsoappmovil.ui.theme.*

/**
 * Traza la línea de latido característica del logo de Pulso.
 */
@Composable
fun HeartbeatLine(
    modifier: Modifier = Modifier,
    color: Color = PulsoMint,
    strokeWidth: Dp = 2.5.dp,
    alpha: Float = 0.85f
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val midY = h * 0.5f

        val path = Path().apply {
            moveTo(0f, midY)
            lineTo(w * 0.22f, midY)
            quadraticTo(w * 0.28f, midY, w * 0.32f, midY - h * 0.15f)
            lineTo(w * 0.42f, midY - h * 0.48f)
            lineTo(w * 0.54f, midY + h * 0.45f)
            lineTo(w * 0.65f, midY - h * 0.20f)
            quadraticTo(w * 0.72f, midY, w * 0.78f, midY)
            lineTo(w, midY)
        }

        drawPath(
            path = path,
            color = color.copy(alpha = alpha),
            style = Stroke(
                width = strokeWidth.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

/**
 * Encabezado de marca unificado para todas las pantallas de Pulso.
 */
@Composable
fun PulsoBrandHeader(
    title: String,
    subtitle: String? = null,
    badgeText: String? = null,
    onBack: (() -> Unit)? = null,
    showLogo: Boolean = false,
    onNotificationClick: (() -> Unit)? = null,
    notificationCount: Int = 2,
    gradientColors: List<Color> = listOf(PulsoBrandPrimary, PulsoBrandSecondary, PulsoMint),
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.horizontalGradient(gradientColors))
    ) {
        HeartbeatLine(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .align(Alignment.BottomEnd)
                .padding(end = Tailwind.space2),
            color = Color.White,
            strokeWidth = 3.dp,
            alpha = 0.18f
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = Tailwind.space5,
                    end = Tailwind.space5,
                    top = if (onBack != null) Tailwind.space3 else Tailwind.space6,
                    bottom = Tailwind.space6
                )
        ) {
            if (onBack != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onBack,
                        shape = Tailwind.roundedFull,
                        color = Color.White.copy(alpha = 0.20f),
                        modifier = Modifier.size(Tailwind.minTouchTarget)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Volver",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    if (badgeText != null) {
                        Surface(
                            color = Color.White.copy(alpha = 0.25f),
                            shape = Tailwind.roundedFull
                        ) {
                            Text(
                                text = badgeText,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(Tailwind.space3))
            } else if (badgeText != null) {
                Surface(
                    color = Color.White.copy(alpha = 0.25f),
                    shape = Tailwind.roundedFull
                ) {
                    Text(
                        text = badgeText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 0.8.sp
                    )
                }
                Spacer(modifier = Modifier.height(Tailwind.space2))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    if (subtitle != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(Tailwind.space2),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onNotificationClick != null) {
                        Box {
                            Surface(
                                onClick = onNotificationClick,
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.22f),
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Notifications,
                                        contentDescription = "Notificaciones",
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            if (notificationCount > 0) {
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 2.dp, y = (-2).dp),
                                    shape = CircleShape,
                                    color = PulsoRedAlert
                                ) {
                                    Text(
                                        text = notificationCount.toString(),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    if (showLogo) {
                        Surface(
                            modifier = Modifier.size(52.dp),
                            shape = CircleShape,
                            color = Color.White,
                            shadowElevation = 4.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Image(
                                    painter = painterResource(id = R.drawable.pulso_logo),
                                    contentDescription = "Logotipo Pulso",
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Estado vacío cálido y amigable con el latido de la marca Pulso.
 */
@Composable
fun PulsoEmptyStateView(
    icon: ImageVector,
    title: String,
    description: String,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = Tailwind.rounded2Xl,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = Tailwind.cardBorder,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Tailwind.space6),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.size(72.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(Tailwind.space3))

            HeartbeatLine(
                modifier = Modifier
                    .width(120.dp)
                    .height(26.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                strokeWidth = 2.dp
            )

            Spacer(modifier = Modifier.height(Tailwind.space3))

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(Tailwind.space2))

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (actionText != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(Tailwind.space5))
                Button(
                    onClick = onActionClick,
                    shape = Tailwind.roundedXl,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .heightIn(min = Tailwind.buttonHeight)
                        .defaultMinSize(minWidth = 160.dp)
                ) {
                    Text(
                        text = actionText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
