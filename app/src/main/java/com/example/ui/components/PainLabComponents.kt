package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.GestureType
import com.example.ui.theme.ChromeBluePrimary
import com.example.ui.theme.ChromeIceTertiary
import com.example.ui.theme.CrustGold
import com.example.ui.theme.FermentMint
import com.example.ui.theme.HeatCoral
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ChromeSectionCard(
    title: String,
    stepBadge: String? = null,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (stepBadge != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = stepBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                } else if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun MetricPill(
    label: String,
    value: String,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accentColor,
                maxLines = 1
            )
        }
    }
}

/**
 * Animated vector gesture guide replacing external GIFs so every baking technique
 * works 100% offline in Chrome Dark Blue vector style.
 */
@Composable
fun AnimatedGestureGuide(
    gestureType: GestureType,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "gesture_anim")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gesture_phase"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(72.dp)) {
                    val w = size.width
                    val h = size.height
                    val cx = w / 2f
                    val cy = h / 2f

                    when (gestureType) {
                        GestureType.STRETCH_AND_FOLD -> {
                            // Bowl + folding dough arc
                            drawCircle(
                                color = ChromeBluePrimary.copy(alpha = 0.25f),
                                radius = w * 0.42f,
                                center = Offset(cx, cy),
                                style = Stroke(width = 3f)
                            )
                            val foldProgress = sin(phase * PI.toFloat())
                            val doughHeight = h * (0.48f - 0.16f * foldProgress)
                            drawRoundRect(
                                color = CrustGold.copy(alpha = 0.9f),
                                topLeft = Offset(cx - w * 0.28f, cy - doughHeight / 2f),
                                size = Size(w * 0.56f, doughHeight),
                                cornerRadius = CornerRadius(18f, 18f)
                            )
                            // Fold arrow
                            val arrowY = cy - h * 0.28f + foldProgress * h * 0.25f
                            drawLine(
                                color = ChromeIceTertiary,
                                start = Offset(cx, cy - h * 0.34f),
                                end = Offset(cx, arrowY),
                                strokeWidth = 4f,
                                cap = StrokeCap.Round
                            )
                            drawCircle(
                                color = ChromeIceTertiary,
                                radius = 5f,
                                center = Offset(cx, arrowY)
                            )
                        }

                        GestureType.SCARIFICATION -> {
                            // Loaf + razor scoring slash
                            drawRoundRect(
                                color = CrustGold.copy(alpha = 0.85f),
                                topLeft = Offset(cx - w * 0.34f, cy - h * 0.20f),
                                size = Size(w * 0.68f, h * 0.40f),
                                cornerRadius = CornerRadius(24f, 24f)
                            )
                            val slashProgress = phase.coerceIn(0f, 1f)
                            val start = Offset(cx - w * 0.18f, cy - h * 0.12f)
                            val end = Offset(
                                start.x + w * 0.36f * slashProgress,
                                start.y + h * 0.24f * slashProgress
                            )
                            drawLine(
                                color = Color(0xFF161B26),
                                start = start,
                                end = end,
                                strokeWidth = 5f,
                                cap = StrokeCap.Round
                            )
                            // Blade indicator
                            drawCircle(
                                color = ChromeIceTertiary,
                                radius = 5f,
                                center = end
                            )
                        }

                        GestureType.BOULAGE, GestureType.FACONNAGE -> {
                            // Tension spiral / tucking motion
                            val pulse = 0.34f + 0.05f * sin(phase * 2f * PI.toFloat())
                            drawCircle(
                                color = CrustGold.copy(alpha = 0.9f),
                                radius = w * pulse,
                                center = Offset(cx, cy)
                            )
                            val angle = phase * 2f * PI.toFloat()
                            val rx = cx + cos(angle) * w * 0.38f
                            val ry = cy + sin(angle) * h * 0.38f
                            drawArc(
                                color = ChromeBluePrimary,
                                startAngle = phase * 360f,
                                sweepAngle = 110f,
                                useCenter = false,
                                topLeft = Offset(cx - w * 0.42f, cy - h * 0.42f),
                                size = Size(w * 0.84f, h * 0.84f),
                                style = Stroke(width = 4f, cap = StrokeCap.Round)
                            )
                            drawCircle(color = ChromeIceTertiary, radius = 4.5f, center = Offset(rx, ry))
                        }

                        GestureType.BAKING -> {
                            // Heat waves rising + loaf
                            drawRoundRect(
                                color = CrustGold,
                                topLeft = Offset(cx - w * 0.30f, cy + h * 0.05f),
                                size = Size(w * 0.60f, h * 0.26f),
                                cornerRadius = CornerRadius(16f, 16f)
                            )
                            for (i in -1..1) {
                                val x = cx + i * w * 0.18f
                                val offsetY = (phase * 14f) % 14f
                                drawLine(
                                    color = HeatCoral,
                                    start = Offset(x, cy - h * 0.05f - offsetY),
                                    end = Offset(x, cy - h * 0.26f - offsetY),
                                    strokeWidth = 3.5f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }

                        GestureType.AUTOLYSE, GestureType.FRASAGE, GestureType.PREFERMENT -> {
                            // Mixing & bubble formation
                            drawCircle(
                                color = CrustGold.copy(alpha = 0.22f),
                                radius = w * 0.38f,
                                center = Offset(cx, cy)
                            )
                            val r1 = 5f + 4f * sin(phase * 2f * PI.toFloat())
                            val r2 = 6f + 3f * cos(phase * 2f * PI.toFloat())
                            drawCircle(color = FermentMint, radius = r1.coerceAtLeast(2f), center = Offset(cx - 12f, cy - 6f))
                            drawCircle(color = ChromeBluePrimary, radius = r2.coerceAtLeast(2f), center = Offset(cx + 12f, cy + 8f))
                            drawCircle(color = CrustGold, radius = 4f, center = Offset(cx + 6f, cy - 12f))
                        }

                        GestureType.COOLING -> {
                            // Cooling rack lines + gentle steam
                            drawRoundRect(
                                color = CrustGold,
                                topLeft = Offset(cx - w * 0.28f, cy - h * 0.02f),
                                size = Size(w * 0.56f, h * 0.22f),
                                cornerRadius = CornerRadius(14f, 14f)
                            )
                            drawLine(
                                color = ChromeBluePrimary,
                                start = Offset(cx - w * 0.36f, cy + h * 0.24f),
                                end = Offset(cx + w * 0.36f, cy + h * 0.24f),
                                strokeWidth = 4f,
                                cap = StrokeCap.Round
                            )
                            val path = Path().apply {
                                val dy = phase * 10f
                                moveTo(cx, cy - h * 0.10f - dy)
                                lineTo(cx + 5f, cy - h * 0.24f - dy)
                            }
                            drawPath(path, color = ChromeIceTertiary, style = Stroke(width = 3f, cap = StrokeCap.Round))
                        }
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.tertiary)
                    )
                    Text(
                        text = "Geste technique • ${gestureType.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = gestureType.shortTip,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
