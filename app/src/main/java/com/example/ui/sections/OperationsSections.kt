package com.example.ui.sections

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.RadioCodeLogEntity
import com.example.model.FIRE_STATIONS
import com.example.model.LocationFix
import com.example.model.RADIO_CODES
import com.example.model.StationStatus
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassSoftBox
import com.example.ui.components.NeonButtonContentColor
import com.example.ui.components.neonGradientBrush
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.LocalLiquidPalette
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.WarningAmber
import com.example.util.IntentHelpers
import com.example.util.TimeFormatters

@Composable
fun FireStationsCard(
    stationStatuses: Map<String, StationStatus>,
    onCycleStation: (String) -> Unit,
    onShareShiftReport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val operativoCount = stationStatuses.values.count { it == StationStatus.OPERATIVO }
    val enServicioCount = stationStatuses.values.count { it == StationStatus.EN_SERVICIO }
    val fueraCount = stationStatuses.values.count { it == StationStatus.FUERA_DE_SERVICIO }

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = EmergencyRed, modifier = Modifier.size(22.dp))
                    Text("Estado de cuarteles", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                }
                IconButton(
                    onClick = onShareShiftReport,
                    modifier = Modifier.testTag("share_shift_report_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Compartir resumen de turno",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatusSummaryPill("Operativo", operativoCount, StationStatus.OPERATIVO.color, Modifier.weight(1f))
                StatusSummaryPill("En servicio", enServicioCount, WarningAmber, Modifier.weight(1f))
                StatusSummaryPill("Fuera", fueraCount, EmergencyRed, Modifier.weight(1f))
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FIRE_STATIONS.forEach { station ->
                    val status = stationStatuses[station.id] ?: StationStatus.OPERATIVO
                    GlassSoftBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("station_row_${station.id}"),
                        shape = RoundedCornerShape(18.dp),
                        borderColor = status.color.copy(alpha = 0.42f),
                        contentPadding = 12.dp,
                        onClick = { onCycleStation(station.id) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .background(status.color, CircleShape),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = station.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = station.sector,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.28f))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = status.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = status.color,
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "Toca un cuartel para cambiar su estado. Toca el ícono de compartir para enviar el resumen del turno.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatusSummaryPill(
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier,
) {
    GlassSoftBox(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        borderColor = color.copy(alpha = 0.35f),
        contentPadding = 8.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = count.toString(),
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = color,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun RadioCodesCard(
    logs: List<RadioCodeLogEntity>,
    currentFix: LocationFix?,
    onRequestGpsForAddress: () -> Unit,
    onRegisterCode: (code: String, description: String, address: String) -> Unit,
    onDeleteLog: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedCode by remember { mutableStateOf(RADIO_CODES.first().code) }
    var description by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    val selectedHint = remember(selectedCode) {
        RADIO_CODES.firstOrNull { it.code == selectedCode }?.hint.orEmpty()
    }

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Filled.Radio, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                Text("Última clave", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            }

            val latest = logs.firstOrNull()
            if (latest != null) {
                GlassSoftBox(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                    tintColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    contentPadding = 14.dp,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = latest.code,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 28.sp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = TimeFormatters.formatShortDateTime(latest.createdAtMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = latest.description.ifEmpty { "Sin descripción" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = latest.address.ifEmpty { "Sin dirección" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                Text(
                    text = "Aún no hay claves registradas. Selecciona una clave y pulsa Registrar.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RADIO_CODES.forEach { item ->
                    val active = selectedCode == item.code
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) neonGradientBrush()
                                else Brush.horizontalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.20f),
                                    ),
                                ),
                            )
                            .testTag("radio_code_chip_${item.code}"),
                    ) {
                        GlassSoftBox(
                            shape = CircleShape,
                            tintColor = Color.Transparent,
                            borderColor = if (active) Color.Transparent else LocalLiquidPalette.current.softBorder,
                            contentPadding = 12.dp,
                            onClick = { selectedCode = item.code },
                        ) {
                            Text(
                                text = item.code,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (active) NeonButtonContentColor else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                    }
                }
            }

            if (selectedHint.isNotEmpty()) {
                Text(
                    text = "$selectedCode: $selectedHint",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 300) description = it },
                placeholder = { Text("Descripción (ej.: $selectedHint)", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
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
                    .testTag("radio_desc_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = address,
                    onValueChange = { if (it.length <= 300) address = it },
                    placeholder = { Text("Dirección o coordenadas", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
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
                        .weight(1f)
                        .testTag("radio_addr_input"),
                )
                GlassSoftBox(
                    shape = RoundedCornerShape(16.dp),
                    borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f),
                    contentPadding = 0.dp,
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("radio_autofill_gps_button"),
                    onClick = {
                        if (currentFix != null) {
                            address = IntentHelpers.formatShortCoords(currentFix)
                        } else {
                            onRequestGpsForAddress()
                        }
                    },
                ) {
                    Icon(
                        imageVector = Icons.Filled.GpsFixed,
                        contentDescription = "Rellenar con GPS actual",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(22.dp),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .background(neonGradientBrush()),
            ) {
                Button(
                    onClick = {
                        onRegisterCode(selectedCode, description.ifBlank { selectedHint }, address)
                        description = ""
                        address = ""
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = NeonButtonContentColor,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("register_code_button"),
                ) {
                    Text("Registrar $selectedCode", style = MaterialTheme.typography.labelLarge)
                }
            }

            if (logs.size > 1) {
                Spacer(Modifier.heightIn(min = 4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Filled.Assignment, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                    Text("Historial reciente", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    logs.drop(1).take(10).forEach { entry ->
                        GlassSoftBox(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = 10.dp,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = entry.code,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 14.sp,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.description.ifEmpty { "Sin descripción" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${entry.address.ifEmpty { "Sin dirección" }} · ${TimeFormatters.formatShortDateTime(entry.createdAtMillis)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteLog(entry.id) },
                                    modifier = Modifier.testTag("delete_log_${entry.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Eliminar registro",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
