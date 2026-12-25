package com.example.ui.sections

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Flare
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sos
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.hardware.FlashlightState
import com.example.hardware.SirenMode
import com.example.hardware.SirenState
import com.example.hardware.TorchMode
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassSoftBox
import com.example.ui.components.NeonButtonContentColor
import com.example.ui.components.neonGradientBrush
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.LocalLiquidPalette
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WarningAmber
import kotlin.math.roundToInt

/**
 * Field survival card combining physical rear-camera LED flashlight (steady + SOS Morse cadence)
 * and high-volume emergency siren / rescue whistle synthesizer.
 */
@Composable
fun FieldSignalsCard(
    flashlightState: FlashlightState,
    sirenState: SirenState,
    onToggleSteady: () -> Unit,
    onToggleBlink: () -> Unit,
    onBlinkHzChange: (Float) -> Unit,
    onToggleSosMorse: () -> Unit,
    onTurnOffFlashlight: () -> Unit,
    onToggleSiren: () -> Unit,
    onToggleWhistle: () -> Unit,
    onStopSiren: () -> Unit,
    onSirenVolumeChange: (Float) -> Unit,
    onPinWidget: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = LocalLiquidPalette.current
    val pulseColor by animateColorAsState(
        targetValue = when {
            flashlightState.mode == TorchMode.SOS_MORSE && flashlightState.isLitNow -> EmergencyRed
            flashlightState.mode == TorchMode.BLINK && flashlightState.isLitNow -> MaterialTheme.colorScheme.primary
            flashlightState.mode == TorchMode.STEADY -> WarningAmber
            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
        },
        label = "torch_pulse",
    )

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.FlashlightOn,
                    contentDescription = null,
                    tint = WarningAmber,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = "Señales de emergencia en terreno",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (flashlightState.mode != TorchMode.OFF) {
                    GlassSoftBox(
                        shape = CircleShape,
                        borderColor = WarningAmber.copy(alpha = 0.65f),
                        tintColor = WarningAmber.copy(alpha = 0.16f),
                        contentPadding = 6.dp,
                        onClick = onTurnOffFlashlight,
                        modifier = Modifier.testTag("flashlight_off_chip"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FlashlightOff,
                                contentDescription = "Apagar linterna",
                                tint = WarningAmber,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Apagar",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(pulseColor),
                )
            }

            // Flashlight section: Steady / Blink (Strobe) / SOS Morse
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = flashlightState.statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val steadyOn = flashlightState.mode == TorchMode.STEADY
                    GlassSoftBox(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .testTag("flashlight_steady_button"),
                        shape = RoundedCornerShape(18.dp),
                        borderColor = if (steadyOn) WarningAmber else palette.softBorder,
                        tintColor = if (steadyOn) WarningAmber.copy(alpha = 0.24f) else null,
                        contentPadding = 10.dp,
                        onClick = onToggleSteady,
                    ) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = if (steadyOn) Icons.Filled.FlashlightOff else Icons.Filled.FlashlightOn,
                                contentDescription = "Linterna fija",
                                tint = if (steadyOn) WarningAmber else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "Fija",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }

                    val blinkOn = flashlightState.mode == TorchMode.BLINK
                    GlassSoftBox(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .testTag("flashlight_blink_button"),
                        shape = RoundedCornerShape(18.dp),
                        borderColor = if (blinkOn) MaterialTheme.colorScheme.primary else palette.softBorder,
                        tintColor = if (blinkOn) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else null,
                        contentPadding = 10.dp,
                        onClick = onToggleBlink,
                    ) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Flare,
                                contentDescription = "Modo intermitente",
                                tint = if (blinkOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "Intermitente",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (blinkOn) FontWeight.Bold else FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }

                    val sosOn = flashlightState.mode == TorchMode.SOS_MORSE
                    GlassSoftBox(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .testTag("flashlight_sos_button"),
                        shape = RoundedCornerShape(18.dp),
                        borderColor = if (sosOn) EmergencyRed else palette.softBorder,
                        tintColor = if (sosOn) EmergencyRed.copy(alpha = 0.24f) else null,
                        contentPadding = 10.dp,
                        onClick = onToggleSosMorse,
                    ) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Sos,
                                contentDescription = "Transmisión automática SOS Morse",
                                tint = if (sosOn) EmergencyRed else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = if (sosOn) "SOS ON" else "SOS Morse",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (sosOn) FontWeight.Bold else FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }

                // Adjustable blink frequency panel
                if (flashlightState.mode == TorchMode.BLINK) {
                    GlassSoftBox(
                        shape = RoundedCornerShape(16.dp),
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                        tintColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Frecuencia de destello",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${String.format(java.util.Locale.US, "%.1f", flashlightState.blinkHz)} Hz",
                                    fontFamily = MonoFontFamily,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Slider(
                                value = flashlightState.blinkHz,
                                onValueChange = onBlinkHzChange,
                                valueRange = com.example.hardware.FlashlightController.MIN_BLINK_HZ..com.example.hardware.FlashlightController.MAX_BLINK_HZ,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("flashlight_blink_hz_slider"),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf("Lento 1 Hz" to 1.0f, "Medio 3 Hz" to 3.0f, "Rápido 6 Hz" to 6.0f).forEach { (label, hz) ->
                                    val active = kotlin.math.abs(flashlightState.blinkHz - hz) < 0.35f
                                    GlassSoftBox(
                                        shape = CircleShape,
                                        borderColor = if (active) MaterialTheme.colorScheme.primary else palette.softBorder,
                                        tintColor = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else null,
                                        contentPadding = 6.dp,
                                        onClick = { onBlinkHzChange(hz) },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            modifier = Modifier.align(Alignment.Center),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Live synchronized SOS Morse transmission strip
                if (flashlightState.mode == TorchMode.SOS_MORSE) {
                    GlassSoftBox(
                        shape = RoundedCornerShape(16.dp),
                        borderColor = EmergencyRed.copy(alpha = 0.55f),
                        tintColor = EmergencyRed.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Transmisión SOS automática",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = EmergencyRed,
                                )
                                Text(
                                    text = "Ciclos: ${flashlightState.sosCyclesCompleted}",
                                    fontFamily = MonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                // 0..2 dots (S), 3..5 dashes (O), 6..8 dots (S)
                                for (i in 0..8) {
                                    val isDash = i in 3..5
                                    val isLit = flashlightState.isLitNow && flashlightState.activeMorseSymbol == i
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 3.dp)
                                            .size(width = if (isDash) 26.dp else 12.dp, height = 12.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isLit) EmergencyRed
                                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f),
                                            ),
                                    )
                                    if (i == 2 || i == 5) {
                                        Spacer(Modifier.width(10.dp))
                                    }
                                }
                            }
                            Text(
                                text = "S (· · ·)   O (— — —)   S (· · ·)",
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            )
                        }
                    }
                }
            }

            // Siren / Whistle section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Campaign,
                        contentDescription = null,
                        tint = EmergencyRed,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Sirena y silbato de rescate",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    if (sirenState.mode != SirenMode.OFF) {
                        GlassSoftBox(
                            shape = CircleShape,
                            borderColor = EmergencyRed,
                            tintColor = EmergencyRed.copy(alpha = 0.22f),
                            contentPadding = 8.dp,
                            modifier = Modifier.testTag("siren_stop_chip"),
                            onClick = onStopSiren,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 4.dp),
                            ) {
                                Icon(Icons.Filled.Stop, contentDescription = "Detener alarma", tint = EmergencyRed, modifier = Modifier.size(16.dp))
                                Text("Parar", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val sirenActive = sirenState.mode == SirenMode.SIREN
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (sirenActive) neonGradientBrush()
                                else androidx.compose.ui.graphics.Brush.horizontalGradient(
                                    listOf(Color.Transparent, Color.Transparent),
                                ),
                            ),
                    ) {
                        GlassSoftBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("siren_toggle_button"),
                            shape = RoundedCornerShape(18.dp),
                            borderColor = if (sirenActive) Color.Transparent else EmergencyRed.copy(alpha = 0.55f),
                            tintColor = if (sirenActive) Color.Transparent else EmergencyRed.copy(alpha = 0.12f),
                            onClick = onToggleSiren,
                        ) {
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = if (sirenActive) NeonButtonContentColor else EmergencyRed,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = if (sirenActive) "Sirena ON" else "Sirena",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (sirenActive) NeonButtonContentColor else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    val whistleActive = sirenState.mode == SirenMode.WHISTLE
                    GlassSoftBox(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .testTag("whistle_toggle_button"),
                        shape = RoundedCornerShape(18.dp),
                        borderColor = if (whistleActive) MaterialTheme.colorScheme.primary else palette.softBorder,
                        tintColor = if (whistleActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else null,
                        onClick = onToggleWhistle,
                    ) {
                        Row(
                            modifier = Modifier.align(Alignment.Center),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VolumeUp,
                                contentDescription = null,
                                tint = if (whistleActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (whistleActive) "Silbato ON" else "Silbato",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Vol. alarma",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Slider(
                        value = sirenState.volume,
                        onValueChange = onSirenVolumeChange,
                        valueRange = 0.1f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = EmergencyRed,
                            activeTrackColor = EmergencyRed,
                            inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${(sirenState.volume * 100).roundToInt()}%",
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    text = "Usa el canal de alarma del dispositivo para máxima audición en exteriores.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // One-tap shortcut to pin the Glance home screen widget
            GlassSoftBox(
                shape = RoundedCornerShape(16.dp),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                onClick = onPinWidget,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("pin_emergency_widget_button"),
            ) {
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Widgets,
                        contentDescription = "Agregar widget a pantalla de inicio",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Fijar widget SOS en pantalla de inicio",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Compact 1-tap emergency strip shown on the Emergencies tab so flashlight SOS and siren
 * remain immediately reachable alongside the hold-to-SOS button.
 */
@Composable
fun QuickSignalsStrip(
    flashlightState: FlashlightState,
    sirenState: SirenState,
    onToggleBlink: () -> Unit,
    onToggleSosMorse: () -> Unit,
    onToggleSiren: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLiquidPalette.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val blinkOn = flashlightState.mode == TorchMode.BLINK
        GlassSoftBox(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 52.dp)
                .testTag("quick_blink_flash_button"),
            shape = RoundedCornerShape(18.dp),
            borderColor = if (blinkOn) MaterialTheme.colorScheme.primary else palette.softBorder,
            tintColor = if (blinkOn) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else null,
            contentPadding = 8.dp,
            onClick = onToggleBlink,
        ) {
            Row(
                modifier = Modifier.align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Flare,
                    contentDescription = "Linterna intermitente",
                    tint = if (blinkOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (blinkOn) "Baliza ON" else "Baliza",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (blinkOn) FontWeight.Bold else FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }

        val sosOn = flashlightState.mode == TorchMode.SOS_MORSE
        GlassSoftBox(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 52.dp)
                .testTag("quick_sos_flash_button"),
            shape = RoundedCornerShape(18.dp),
            borderColor = if (sosOn) WarningAmber else palette.softBorder,
            tintColor = if (sosOn) WarningAmber.copy(alpha = 0.24f) else null,
            contentPadding = 8.dp,
            onClick = onToggleSosMorse,
        ) {
            Row(
                modifier = Modifier.align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = if (sosOn) Icons.Filled.FlashlightOff else Icons.Filled.FlashlightOn,
                    contentDescription = "Estrobo SOS Morse",
                    tint = WarningAmber,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (sosOn) "SOS ON" else "Flash SOS",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (sosOn) FontWeight.Bold else FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }

        val sirenOn = sirenState.mode != SirenMode.OFF
        GlassSoftBox(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 52.dp)
                .testTag("quick_siren_button"),
            shape = RoundedCornerShape(18.dp),
            borderColor = if (sirenOn) EmergencyRed else palette.softBorder,
            tintColor = if (sirenOn) EmergencyRed.copy(alpha = 0.26f) else null,
            contentPadding = 8.dp,
            onClick = onToggleSiren,
        ) {
            Row(
                modifier = Modifier.align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = if (sirenOn) Icons.Filled.Stop else Icons.Filled.Campaign,
                    contentDescription = "Sirena de emergencia",
                    tint = EmergencyRed,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (sirenOn) "Parar" else "Sirena",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (sirenOn) FontWeight.Bold else FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Configures automatic 15-minute background monitoring for USGS earthquakes and Open-Meteo
 * strong wind / 30-30-30 forest fire risk alerts.
 */
@Composable
fun BackgroundAlertsCard(
    quakeAlertsEnabled: Boolean,
    windAlertsEnabled: Boolean,
    lastBgCheckInfo: Pair<Long, String>,
    onToggleQuakeAlerts: () -> Unit,
    onToggleWindAlerts: () -> Unit,
    onCheckNow: () -> Unit,
    onSendTestAlert: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLiquidPalette.current
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Alertas automáticas en segundo plano",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Revisión cada 15 min con conexión activa, aunque la app esté cerrada.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            GlassSoftBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("toggle_bg_quake_alerts"),
                shape = RoundedCornerShape(18.dp),
                borderColor = if (quakeAlertsEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else palette.softBorder,
                onClick = onToggleQuakeAlerts,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Vibration,
                        contentDescription = null,
                        tint = if (quakeAlertsEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Alertas de sismos",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Magnitud ≥ 4.5 o ≥ 3.8 a menos de 150 km.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = quakeAlertsEnabled,
                        onCheckedChange = { onToggleQuakeAlerts() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = NeonButtonContentColor,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }
            }

            GlassSoftBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("toggle_bg_wind_alerts"),
                shape = RoundedCornerShape(18.dp),
                borderColor = if (windAlertsEnabled) WarningAmber.copy(alpha = 0.65f) else palette.softBorder,
                onClick = onToggleWindAlerts,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Air,
                        contentDescription = null,
                        tint = if (windAlertsEnabled) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Viento fuerte y riesgo 30-30-30",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Avisa con viento ≥ 30 km/h o índice forestal alto/extremo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = windAlertsEnabled,
                        onCheckedChange = { onToggleWindAlerts() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = NeonButtonContentColor,
                            checkedTrackColor = WarningAmber,
                        ),
                    )
                }
            }

            val (lastAt, lastStatus) = lastBgCheckInfo
            val statusLine = if (lastAt > 0L) {
                val rel = com.example.util.TimeFormatters.formatRelativeTime(lastAt)
                "Última revisión WorkManager ($rel): ${lastStatus.ifBlank { "OK" }}"
            } else {
                "WorkManager programado cada 15 min. Aún sin primera revisión en segundo plano."
            }
            Text(
                text = statusLine,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GlassSoftBox(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("bg_alerts_check_now_button"),
                    shape = CircleShape,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                    onClick = onCheckNow,
                ) {
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text("Revisar ahora", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                    }
                }
                GlassSoftBox(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("bg_alerts_test_button"),
                    shape = CircleShape,
                    borderColor = WarningAmber.copy(alpha = 0.55f),
                    onClick = onSendTestAlert,
                ) {
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(18.dp))
                        Text("Probar alerta", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                    }
                }
            }
        }
    }
}
