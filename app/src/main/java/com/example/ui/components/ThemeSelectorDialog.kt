package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.AppThemeMode
import com.example.ui.theme.DayAccentPrimary
import com.example.ui.theme.LiquidNeonMint
import com.example.ui.theme.LocalLiquidPalette
import com.example.ui.theme.NightCrimson
import com.example.ui.theme.NightGold

import com.example.model.resolveEffectiveThemeMode

fun themeModeIcon(mode: AppThemeMode): ImageVector = when (mode) {
    AppThemeMode.AUTO -> Icons.Filled.BrightnessAuto
    AppThemeMode.LIGHT -> Icons.Filled.LightMode
    AppThemeMode.DARK -> Icons.Filled.DarkMode
    AppThemeMode.NIGHT_TACTICAL -> Icons.Filled.NightsStay
}

@Composable
fun ThemeSelectorDialog(
    currentMode: AppThemeMode,
    isNightHour: Boolean,
    onSelectMode: (AppThemeMode) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalLiquidPalette.current
    val systemDark = isSystemInDarkTheme()
    val autoResolved = resolveEffectiveThemeMode(AppThemeMode.AUTO, isNightHour, systemDark)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false,
        ),
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp),
            shape = RoundedCornerShape(30.dp),
            contentPadding = 22.dp,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_sexta_cia),
                        contentDescription = "Escudo Sexta Compañía Menque",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tema visual",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Fondo oficial · 6ta Compañía Menque",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Live automatic night-emergency window status badge
                GlassSoftBox(
                    shape = RoundedCornerShape(14.dp),
                    borderColor = if (isNightHour) NightGold.copy(alpha = 0.65f) else palette.softBorder,
                    tintColor = if (isNightHour) NightCrimson.copy(alpha = 0.22f) else null,
                    contentPadding = 10.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (isNightHour) Icons.Filled.NightsStay else Icons.Filled.BrightnessAuto,
                            contentDescription = null,
                            tint = if (isNightHour) NightGold else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (isNightHour) {
                                "Horario nocturno activo (20:00–07:00 Chile) · alto contraste listo"
                            } else {
                                "Horario diurno · Auto cambia a Nocturno OLED a las 20:00 Chile"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                AppThemeMode.entries.forEach { mode ->
                    val selected = currentMode == mode
                    val previewColor = when (mode) {
                        AppThemeMode.AUTO -> MaterialTheme.colorScheme.primary
                        AppThemeMode.LIGHT -> DayAccentPrimary
                        AppThemeMode.DARK -> LiquidNeonMint
                        AppThemeMode.NIGHT_TACTICAL -> NightGold
                    }
                    val tintColor = when (mode) {
                        AppThemeMode.NIGHT_TACTICAL -> NightCrimson.copy(alpha = if (selected) 0.24f else 0.12f)
                        else -> if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else null
                    }

                    GlassSoftBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("theme_option_${mode.name.lowercase()}"),
                        shape = RoundedCornerShape(18.dp),
                        borderColor = if (selected) MaterialTheme.colorScheme.primary else palette.softBorder,
                        tintColor = tintColor,
                        contentPadding = 12.dp,
                        onClick = {
                            onSelectMode(mode)
                            onDismiss()
                        },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(previewColor.copy(alpha = 0.18f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = themeModeIcon(mode),
                                    contentDescription = mode.label,
                                    tint = previewColor,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                val hintText = if (mode == AppThemeMode.AUTO) {
                                    "Nocturno 20:00–07:00 · Ahora: ${autoResolved.label}"
                                } else {
                                    mode.shortHint
                                }
                                Text(
                                    text = hintText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Tema activo",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
