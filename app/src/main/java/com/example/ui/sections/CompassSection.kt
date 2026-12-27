package com.example.ui.sections

import android.hardware.SensorManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hardware.CompassMath
import com.example.hardware.CompassState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassSoftBox
import com.example.ui.components.NeonButtonContentColor
import com.example.ui.components.neonGradientBrush
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.LocalLiquidPalette
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.WarningAmber
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun CompassQuickEntryCard(
    compassState: CompassState,
    onOpenCompass: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val heading = compassState.azimuthDegrees
    val subtitle = when {
        !compassState.available -> "Sensores magnéticos no disponibles en este dispositivo"
        compassState.active && heading != null ->
            "Rumbo ${heading.roundToInt()}° ${CompassMath.cardinalFull(heading)} · en vivo"
        else -> "Magnetómetro + acelerómetro · orientación táctica"
    }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_compass_shortcut"),
        shape = RoundedCornerShape(24.dp),
        contentPadding = 14.dp,
        onClick = onOpenCompass,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Explore,
                    contentDescription = "Abrir brújula digital",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Brújula digital",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (compassState.active && heading != null) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun CompassCard(
    compassState: CompassState,
    onToggleCompass: () -> Unit,
    onToggleNorthMode: () -> Unit,
    onToggleBearingLock: () -> Unit,
    onShareHeading: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Keep a continuous unwrapped rotation value so crossing 359° <-> 0° always takes the shortest arc.
    var unwrappedAngle by remember { mutableFloatStateOf(0f) }
    val rawTarget = compassState.azimuthDegrees
    LaunchedEffect(rawTarget) {
        if (rawTarget != null) {
            val delta = CompassMath.shortestAngleDelta(unwrappedAngle, rawTarget)
            unwrappedAngle += delta
        }
    }
    val animatedAngle by animateFloatAsState(
        targetValue = unwrappedAngle,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 140f),
        label = "compass_rose_angle",
    )

    val headingDeg = compassState.azimuthDegrees
    val lockedDeg = compassState.lockedBearingDegrees
    val pitch = compassState.pitchDegrees ?: 0f
    val roll = compassState.rollDegrees ?: 0f
    val isLevel = CompassMath.isLevel(pitch, roll)
    val needsCalibration = compassState.sensorAccuracy == SensorManager.SENSOR_STATUS_UNRELIABLE ||
        compassState.sensorAccuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW
    val showWarning = compassState.active && (compassState.magneticInterference || needsCalibration)
    val isTrueNorthActive = compassState.useTrueNorth && compassState.declinationDegrees != null

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header row + sensor source badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Explore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Brújula digital",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = compassState.sensorSource,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (compassState.declinationDegrees != null) {
                    FilterChip(
                        selected = isTrueNorthActive,
                        onClick = onToggleNorthMode,
                        label = {
                            Text(
                                text = if (isTrueNorthActive) "N. Verd." else "N. Mag.",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("compass_north_mode_chip"),
                    )
                }
            }

            // Calibration / interference warning banner
            if (showWarning) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (compassState.magneticInterference) EmergencyRed.copy(alpha = 0.16f)
                    else WarningAmber.copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = if (compassState.magneticInterference) EmergencyRed else WarningAmber,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (compassState.magneticInterference) {
                                "Interferencia magnética (${compassState.magneticFieldUt?.roundToInt()} μT). Aléjate de metal, vehículos o radios."
                            } else {
                                "Precisión baja: mueve el teléfono formando un 8 para calibrar el magnetómetro."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Tactical rotating 360° compass rose + fixed lubber line + bubble level
            Box(
                modifier = Modifier.size(236.dp),
                contentAlignment = Alignment.Center,
            ) {
                val primaryColor = MaterialTheme.colorScheme.primary
                val secondaryColor = MaterialTheme.colorScheme.secondary
                val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
                val surfaceColor = MaterialTheme.colorScheme.surfaceVariant
                val dangerColor = EmergencyRed

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerRadius = size.minDimension / 2f - 10.dp.toPx()

                    // Soft radial glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(primaryColor.copy(alpha = 0.14f), Color.Transparent),
                            center = center,
                            radius = outerRadius,
                        ),
                        radius = outerRadius,
                        center = center,
                    )

                    // Outer bezel ring
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.35f),
                        radius = outerRadius,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx()),
                    )

                    // Fixed top lubber line marker (where the top of the phone points)
                    val lubber = Path().apply {
                        moveTo(center.x, center.y - outerRadius - 6.dp.toPx())
                        lineTo(center.x - 6.dp.toPx(), center.y - outerRadius + 6.dp.toPx())
                        lineTo(center.x + 6.dp.toPx(), center.y - outerRadius + 6.dp.toPx())
                        close()
                    }
                    drawPath(lubber, color = primaryColor)

                    // Rotating dial rose aligned to magnetic/true North
                    rotate(degrees = -animatedAngle, pivot = center) {
                        for (deg in 0 until 360 step 5) {
                            val isCardinal = deg % 90 == 0
                            val isMajor = deg % 30 == 0
                            val tickLen = when {
                                isCardinal -> 14.dp.toPx()
                                isMajor -> 10.dp.toPx()
                                else -> 5.dp.toPx()
                            }
                            val innerR = outerRadius - 6.dp.toPx() - tickLen
                            val endR = outerRadius - 6.dp.toPx()
                            val rad = Math.toRadians((deg - 90).toDouble())
                            val start = Offset(
                                center.x + (cos(rad) * innerR).toFloat(),
                                center.y + (sin(rad) * innerR).toFloat(),
                            )
                            val end = Offset(
                                center.x + (cos(rad) * endR).toFloat(),
                                center.y + (sin(rad) * endR).toFloat(),
                            )
                            drawLine(
                                color = when {
                                    deg == 0 -> dangerColor
                                    isCardinal -> primaryColor.copy(alpha = 0.9f)
                                    isMajor -> mutedColor.copy(alpha = 0.7f)
                                    else -> mutedColor.copy(alpha = 0.30f)
                                },
                                start = start,
                                end = end,
                                strokeWidth = when {
                                    isCardinal -> 2.8.dp.toPx()
                                    isMajor -> 1.6.dp.toPx()
                                    else -> 1.dp.toPx()
                                },
                                cap = StrokeCap.Round,
                            )
                        }

                        // Locked target bearing marker on the rotating rose
                        if (lockedDeg != null) {
                            rotate(degrees = lockedDeg, pivot = center) {
                                val marker = Path().apply {
                                    moveTo(center.x, center.y - outerRadius + 8.dp.toPx())
                                    lineTo(center.x - 8.dp.toPx(), center.y - outerRadius + 24.dp.toPx())
                                    lineTo(center.x + 8.dp.toPx(), center.y - outerRadius + 24.dp.toPx())
                                    close()
                                }
                                drawPath(marker, color = WarningAmber)
                            }
                        }

                        // Bold North/South tactical needle
                        val northPath = Path().apply {
                            moveTo(center.x, center.y - outerRadius + 30.dp.toPx())
                            lineTo(center.x - 10.dp.toPx(), center.y)
                            lineTo(center.x + 10.dp.toPx(), center.y)
                            close()
                        }
                        val southPath = Path().apply {
                            moveTo(center.x, center.y + outerRadius - 30.dp.toPx())
                            lineTo(center.x - 10.dp.toPx(), center.y)
                            lineTo(center.x + 10.dp.toPx(), center.y)
                            close()
                        }
                        drawPath(northPath, color = dangerColor)
                        drawPath(southPath, color = secondaryColor.copy(alpha = 0.65f))
                    }

                    // Bubble level reticle in the center (driven by accelerometer tilt)
                    val levelRadius = 26.dp.toPx()
                    drawCircle(
                        color = surfaceColor.copy(alpha = 0.35f),
                        radius = levelRadius,
                        center = center,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                    if (compassState.active) {
                        val maxOffset = levelRadius - 5.dp.toPx()
                        val bubbleX = (roll / 45f).coerceIn(-1f, 1f) * maxOffset
                        val bubbleY = (-pitch / 45f).coerceIn(-1f, 1f) * maxOffset
                        drawCircle(
                            color = (if (isLevel) primaryColor else WarningAmber).copy(alpha = 0.85f),
                            radius = 4.dp.toPx(),
                            center = Offset(center.x + bubbleX, center.y + bubbleY),
                        )
                    }
                }

                // Fixed cardinal ring hints rotating smoothly around the dial
                val cardinalItems = listOf(0f to "N", 90f to "E", 180f to "S", 270f to "O")
                cardinalItems.forEach { (deg, label) ->
                    val rad = Math.toRadians((deg - animatedAngle - 90f).toDouble())
                    val xDp = (cos(rad) * 76f).dp
                    val yDp = (sin(rad) * 76f).dp
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (label == "N") FontWeight.ExtraBold else FontWeight.Bold,
                        color = if (label == "N") EmergencyRed else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.offset(x = xDp, y = yDp),
                    )
                }

                // Center digital azimuth readout hub
                GlassSoftBox(
                    shape = CircleShape,
                    contentPadding = 0.dp,
                    borderColor = if (compassState.active && headingDeg != null) primaryColor.copy(alpha = 0.6f)
                    else LocalLiquidPalette.current.softBorder,
                    modifier = Modifier.size(72.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.align(Alignment.Center),
                    ) {
                        Text(
                            text = headingDeg?.let { "${it.roundToInt()}°" } ?: "—°",
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = headingDeg?.let { CompassMath.cardinalShort(it) } ?: "—",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = primaryColor,
                        )
                    }
                }
            }

            // Primary cardinal heading readout
            Text(
                text = headingDeg?.let {
                    val refLabel = if (isTrueNorthActive) "N. verdadero" else "N. magnético"
                    "Rumbo ${CompassMath.cardinalFull(it)} (${it.roundToInt()}°) · $refLabel"
                } ?: "Sin lectura todavía",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            // Locked bearing guidance chip
            if (lockedDeg != null && headingDeg != null) {
                val guidance = CompassMath.bearingGuidance(headingDeg, lockedDeg)
                val onCourse = abs(CompassMath.shortestAngleDelta(headingDeg, lockedDeg)) <= CompassMath.ON_BEARING_TOLERANCE_DEG
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = (if (onCourse) MaterialTheme.colorScheme.primary else WarningAmber).copy(alpha = 0.18f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Navigation,
                            contentDescription = null,
                            tint = if (onCourse) MaterialTheme.colorScheme.primary else WarningAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Fijado ${lockedDeg.roundToInt()}° · $guidance",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Real sensor telemetry tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CompassMetricTile(
                    label = "Campo mag.",
                    value = compassState.magneticFieldUt?.let { "${it.roundToInt()} μT" } ?: "—",
                    accent = if (compassState.magneticInterference) EmergencyRed else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                CompassMetricTile(
                    label = "Precisión",
                    value = CompassMath.accuracyLabelEs(compassState.sensorAccuracy),
                    accent = if (needsCalibration) WarningAmber else MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                )
                CompassMetricTile(
                    label = "Nivel",
                    value = when {
                        !compassState.active -> "—"
                        isLevel -> "Nivelado"
                        else -> "${abs(pitch).roundToInt()}°/${abs(roll).roundToInt()}°"
                    },
                    accent = if (compassState.active && !isLevel) WarningAmber else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
            }

            // Optional magnetic declination note when GPS fix is available
            compassState.declinationDegrees?.let { decl ->
                val sign = if (decl >= 0f) "+" else ""
                Text(
                    text = "Declinación magnética local: $sign${String.format(Locale.US, "%.1f", decl)}° (GPS)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = compassState.statusMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            // Secondary actions: lock bearing & share heading
            if (compassState.active && headingDeg != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GlassSoftBox(
                        shape = CircleShape,
                        borderColor = if (lockedDeg != null) WarningAmber.copy(alpha = 0.65f)
                        else LocalLiquidPalette.current.softBorder,
                        tintColor = if (lockedDeg != null) WarningAmber.copy(alpha = 0.16f) else null,
                        contentPadding = 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("compass_lock_bearing_button"),
                        onClick = onToggleBearingLock,
                    ) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (lockedDeg != null) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                contentDescription = null,
                                tint = if (lockedDeg != null) WarningAmber else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (lockedDeg != null) "Soltar rumbo" else "Fijar rumbo",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }

                    GlassSoftBox(
                        shape = CircleShape,
                        contentPadding = 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("compass_share_button"),
                        onClick = onShareHeading,
                    ) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Compartir",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Primary Start / Stop sensor toggle button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .background(
                        if (compassState.active) Brush.horizontalGradient(listOf(Color(0x28FFFFFF), Color(0x14FFFFFF)))
                        else neonGradientBrush(),
                    ),
            ) {
                Button(
                    onClick = onToggleCompass,
                    enabled = compassState.available,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = if (compassState.active) MaterialTheme.colorScheme.onSurface else NeonButtonContentColor,
                    ),
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("compass_toggle_button"),
                ) {
                    Text(
                        text = if (compassState.active) "Apagar sensores" else "Activar sensores",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun CompassMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    GlassSoftBox(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        contentPadding = 10.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = value,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
