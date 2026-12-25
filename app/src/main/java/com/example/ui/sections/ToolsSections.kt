package com.example.ui.sections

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.example.hardware.AudioPlayerState
import com.example.hardware.CompassState
import com.example.model.AMBIENT_TRACKS
import com.example.model.cardinalDirection
import com.example.model.formatDuration
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassSoftBox
import com.example.ui.components.NeonButtonContentColor
import com.example.ui.components.neonGradientBrush
import com.example.ui.theme.LocalLiquidPalette
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OutfitFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun CompassCard(
    compassState: CompassState,
    onToggleCompass: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val targetAngle = compassState.azimuthDegrees ?: 0f
    val animatedAngle by animateFloatAsState(
        targetValue = targetAngle,
        animationSpec = spring(stiffness = 120f),
        label = "compass_angle",
    )

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Filled.Explore, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                Text("Brújula", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            }

            Box(
                modifier = Modifier.size(196.dp),
                contentAlignment = Alignment.Center,
            ) {
                val primaryColor = MaterialTheme.colorScheme.primary
                val secondaryColor = MaterialTheme.colorScheme.secondary
                val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension / 2f - 8.dp.toPx()

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(primaryColor.copy(alpha = 0.14f), Color.Transparent),
                            center = center,
                            radius = radius,
                        ),
                        radius = radius,
                        center = center,
                    )
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.35f),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx()),
                    )

                    // Degree ticks
                    for (deg in 0 until 360 step 15) {
                        val isCardinal = deg % 90 == 0
                        val innerR = radius - if (isCardinal) 14.dp.toPx() else 7.dp.toPx()
                        val rad = Math.toRadians((deg - 90).toDouble())
                        val start = Offset(
                            center.x + (cos(rad) * innerR).toFloat(),
                            center.y + (sin(rad) * innerR).toFloat(),
                        )
                        val end = Offset(
                            center.x + (cos(rad) * radius).toFloat(),
                            center.y + (sin(rad) * radius).toFloat(),
                        )
                        drawLine(
                            color = if (deg == 0) primaryColor else mutedColor.copy(alpha = if (isCardinal) 0.85f else 0.35f),
                            start = start,
                            end = end,
                            strokeWidth = if (isCardinal) 2.5.dp.toPx() else 1.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }

                    // Rotating needle pointing North
                    rotate(degrees = -animatedAngle, pivot = center) {
                        val northPath = Path().apply {
                            moveTo(center.x, center.y - radius + 24.dp.toPx())
                            lineTo(center.x - 10.dp.toPx(), center.y)
                            lineTo(center.x + 10.dp.toPx(), center.y)
                            close()
                        }
                        val southPath = Path().apply {
                            moveTo(center.x, center.y + radius - 24.dp.toPx())
                            lineTo(center.x - 10.dp.toPx(), center.y)
                            lineTo(center.x + 10.dp.toPx(), center.y)
                            close()
                        }
                        drawPath(northPath, color = primaryColor)
                        drawPath(southPath, color = secondaryColor.copy(alpha = 0.65f))
                    }
                }

                // Cardinal labels
                Text(
                    "N",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 18.dp),
                )
                Text(
                    "S",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 18.dp),
                )
                Text(
                    "O",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 20.dp),
                )
                Text(
                    "E",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 20.dp),
                )

                // Center readout hub
                GlassSoftBox(
                    shape = CircleShape,
                    contentPadding = 0.dp,
                    modifier = Modifier.size(64.dp),
                ) {
                    Text(
                        text = compassState.azimuthDegrees?.let { "${it.roundToInt()}°" } ?: "—°",
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }

            Text(
                text = compassState.azimuthDegrees?.let { "Rumbo ${cardinalDirection(it)} · ${it.roundToInt()}°" }
                    ?: "Sin lectura todavía",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = compassState.statusMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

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
fun AmbientMusicCard(
    audioState: AudioPlayerState,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSelectTrack: (Int) -> Unit,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = audioState.currentTrack
    val progressFraction = (audioState.progressSec.toFloat() / track.durationSec.toFloat()).coerceIn(0f, 1f)

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Filled.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(22.dp))
                Text("Audio ambiente", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(track.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text("${track.detail} · síntesis nativa sin conexión", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color.White.copy(alpha = 0.14f),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(formatDuration(audioState.progressSec), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatDuration(track.durationSec), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassSoftBox(
                    shape = CircleShape,
                    contentPadding = 0.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("music_prev_button"),
                    onClick = onPrevious,
                ) {
                    Icon(
                        Icons.Filled.SkipPrevious,
                        contentDescription = "Pista anterior",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(24.dp),
                    )
                }
                Spacer(Modifier.width(18.dp))
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(neonGradientBrush())
                        .testTag("music_play_button"),
                ) {
                    IconButton(
                        onClick = onTogglePlay,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Icon(
                            imageVector = if (audioState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (audioState.isPlaying) "Pausar" else "Reproducir",
                            tint = NeonButtonContentColor,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }
                Spacer(Modifier.width(18.dp))
                GlassSoftBox(
                    shape = CircleShape,
                    contentPadding = 0.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("music_next_button"),
                    onClick = onNext,
                ) {
                    Icon(
                        Icons.Filled.SkipNext,
                        contentDescription = "Pista siguiente",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(24.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                Slider(
                    value = audioState.volume,
                    onValueChange = onVolumeChange,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("music_volume_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = Color.White.copy(alpha = 0.16f),
                    ),
                )
                Text(
                    text = "${(audioState.volume * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AMBIENT_TRACKS.forEachIndexed { index, item ->
                    val active = index == audioState.trackIndex
                    GlassSoftBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("track_item_${item.id}"),
                        shape = RoundedCornerShape(16.dp),
                        borderColor = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f) else LocalLiquidPalette.current.softBorder,
                        tintColor = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else null,
                        contentPadding = 12.dp,
                        onClick = { onSelectTrack(index) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (active && audioState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = item.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = formatDuration(item.durationSec),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuickNoteCard(
    savedNote: String,
    statusMessage: String,
    onSave: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var draft by remember(savedNote) { mutableStateOf(savedNote) }
    val isDirty = draft != savedNote

    // Automatic debounced save 1 second after user pauses typing
    androidx.compose.runtime.LaunchedEffect(draft, savedNote) {
        if (draft != savedNote) {
            kotlinx.coroutines.delay(1000L)
            onSave(draft)
        }
    }

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Filled.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                Text("Nota rápida", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            }

            OutlinedTextField(
                value = draft,
                onValueChange = { if (it.length <= 4000) draft = it },
                placeholder = {
                    Text(
                        "Escribe datos clave, direcciones o recordatorios…",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                minLines = 4,
                maxLines = 8,
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = LocalLiquidPalette.current.softBorder,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f),
                    cursorColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_note_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .background(
                            if (isDirty) neonGradientBrush()
                            else Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f),
                                ),
                            ),
                        ),
                ) {
                    Button(
                        onClick = { onSave(draft) },
                        enabled = isDirty,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = if (isDirty) NeonButtonContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledContainerColor = Color.Transparent,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("save_note_button"),
                    ) {
                        Text("Guardar ahora", style = MaterialTheme.typography.labelLarge)
                    }
                }

                GlassSoftBox(
                    shape = CircleShape,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("discard_note_button"),
                    onClick = if (isDirty) { { draft = savedNote } } else null,
                ) {
                    Text(
                        text = "Descartar",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isDirty) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 4.dp),
                    )
                }

                Spacer(Modifier.weight(1f))
                Text(
                    text = "${draft.length}/4000",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = if (isDirty) "Guardando automáticamente…" else statusMessage,
                style = MaterialTheme.typography.bodySmall,
                color = if (isDirty) Color(0xFFFFD166) else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
