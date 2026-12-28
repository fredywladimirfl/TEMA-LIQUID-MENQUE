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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CHILE_CITIES
import com.example.model.CityOption
import com.example.model.EarthquakeEvent
import com.example.model.LoadState
import com.example.model.WeatherSnapshot
import com.example.model.computeFireRisk
import com.example.model.depthClassification
import com.example.model.seismicIntensityLabel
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
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun WeatherCard(
    selectedCityId: String,
    weatherState: LoadState<WeatherSnapshot>,
    onSelectCity: (CityOption) -> Unit,
    onUseGpsWeather: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
                ) {
                    Icon(Icons.Filled.Cloud, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(22.dp))
                    Text("Clima en vivo", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                }
                GlassSoftBox(
                    shape = CircleShape,
                    contentPadding = 10.dp,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("weather_gps_button"),
                    onClick = onUseGpsWeather,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 4.dp),
                    ) {
                        Icon(Icons.Filled.GpsFixed, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Text("Mi ubicación", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }

            // City chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CHILE_CITIES.forEach { city ->
                    val selected = selectedCityId == city.id
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) neonGradientBrush()
                                else Brush.horizontalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.20f),
                                    ),
                                ),
                            )
                            .testTag("city_chip_${city.id}"),
                    ) {
                        GlassSoftBox(
                            shape = CircleShape,
                            tintColor = Color.Transparent,
                            borderColor = if (selected) Color.Transparent else LocalLiquidPalette.current.softBorder,
                            contentPadding = 12.dp,
                            onClick = { onSelectCity(city) },
                        ) {
                            Text(
                                text = city.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) NeonButtonContentColor else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                    }
                }
            }

            when (weatherState) {
                LoadState.Idle, LoadState.Loading -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Consultando Open-Meteo…", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                is LoadState.Error -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(weatherState.message, style = MaterialTheme.typography.bodyMedium, color = EmergencyRed)
                        GlassSoftBox(
                            shape = CircleShape,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("weather_retry_button"),
                            onClick = onRetry,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 6.dp),
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text("Reintentar", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
                is LoadState.Success -> {
                    val data = weatherState.data
                    val fireRisk = remember(data.tempC, data.humidityPct, data.windKmh) {
                        computeFireRisk(data)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(data.locationName, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                            Text(data.conditionLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = "${data.tempC}°",
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 44.sp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MetricTile(
                            icon = Icons.Filled.Thermostat,
                            iconTint = MaterialTheme.colorScheme.primary,
                            label = "Máx / Mín",
                            value = "${data.maxTempC}° / ${data.minTempC}°",
                            modifier = Modifier.weight(1f),
                        )
                        MetricTile(
                            icon = Icons.Filled.Air,
                            iconTint = MaterialTheme.colorScheme.secondary,
                            label = "Viento",
                            value = "${data.windKmh} km/h",
                            modifier = Modifier.weight(1f),
                        )
                        MetricTile(
                            icon = Icons.Filled.WaterDrop,
                            iconTint = MaterialTheme.colorScheme.primary,
                            label = "Humedad",
                            value = "${data.humidityPct}%",
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Automatic wildfire weather risk indicator (30-30-30 rule)
                    GlassSoftBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("fire_risk_badge"),
                        shape = RoundedCornerShape(16.dp),
                        borderColor = fireRisk.color.copy(alpha = 0.55f),
                        tintColor = fireRisk.color.copy(alpha = 0.14f),
                        contentPadding = 12.dp,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = null,
                                tint = fireRisk.color,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Riesgo de incendio: ${fireRisk.label}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = fireRisk.color,
                                )
                                Text(
                                    text = fireRisk.advice,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    if (data.hourly.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            data.hourly.forEach { slot ->
                                GlassSoftBox(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = 8.dp,
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = slot.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                        Text(
                                            text = "${slot.tempC}°",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val sourceLabel = if (data.isFromCache) "Caché sin conexión" else "Open-Meteo en vivo"
                    Text(
                        text = "$sourceLabel · ${TimeFormatters.formatTimeHms(data.updatedAtMillis)} · auto-refresco 15 min",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (data.isFromCache) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    )
                }
            }
        }
    }
}

@Composable
fun EarthquakeCard(
    quakeState: LoadState<List<EarthquakeEvent>>,
    alertsEnabled: Boolean,
    referenceLabel: String,
    onToggleAlerts: () -> Unit,
    onRefresh: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onPinSeismicWidget: (() -> Unit)? = null,
    referenceLat: Double = -36.6177,
    referenceLon: Double = -72.9559,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var minMagFilter by rememberSaveable { mutableStateOf(0.0) } // 0.0 = Todos, 3.5, 4.5
    var showMapView by rememberSaveable { mutableStateOf(false) }
    var showFullscreenMap by remember { mutableStateOf(false) }
    var mapSelectedQuake by remember { mutableStateOf<EarthquakeEvent?>(null) }
    var selectedQuake by remember { mutableStateOf<EarthquakeEvent?>(null) }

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
                    Icon(Icons.Filled.ShowChart, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(22.dp))
                    Text(
                        text = "Sismos Chile (USGS)",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleAlerts,
                        modifier = Modifier.testTag("quake_alerts_toggle"),
                    ) {
                        Icon(
                            imageVector = if (alertsEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                            contentDescription = if (alertsEnabled) "Desactivar alertas sísmicas" else "Activar alertas sísmicas",
                            tint = if (alertsEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("quake_refresh_button"),
                    ) {
                        if (quakeState is LoadState.Loading) {
                            CircularProgressIndicator(
                                color = WarningAmber,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Actualizar sismos",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }

            // Magnitude filter chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "Todos" to 0.0,
                    "M ≥ 3.5" to 3.5,
                    "M ≥ 4.5" to 4.5,
                ).forEach { (label, threshold) ->
                    val active = minMagFilter == threshold
                    GlassSoftBox(
                        shape = CircleShape,
                        borderColor = if (active) WarningAmber else LocalLiquidPalette.current.softBorder,
                        tintColor = if (active) WarningAmber.copy(alpha = 0.22f) else null,
                        contentPadding = 8.dp,
                        onClick = { minMagFilter = threshold },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("quake_filter_${threshold.toString().replace('.', '_')}"),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) WarningAmber else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                }
            }

            // View switcher: Lista vs Mapa interactivo de Chile
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    Triple("Lista", false, Icons.AutoMirrored.Filled.FormatListBulleted),
                    Triple("Mapa Chile", true, Icons.Filled.Map),
                ).forEach { (label, isMap, icon) ->
                    val active = showMapView == isMap
                    GlassSoftBox(
                        shape = CircleShape,
                        borderColor = if (active) MaterialTheme.colorScheme.primary else LocalLiquidPalette.current.softBorder,
                        tintColor = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.20f) else null,
                        contentPadding = 0.dp,
                        onClick = { showMapView = isMap },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag(if (isMap) "quake_view_map_button" else "quake_view_list_button"),
                    ) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            when (quakeState) {
                LoadState.Idle, LoadState.Loading -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            color = WarningAmber,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Consultando sismos en tiempo real (USGS)…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                is LoadState.Error -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(quakeState.message, style = MaterialTheme.typography.bodyMedium, color = EmergencyRed)
                        GlassSoftBox(
                            shape = CircleShape,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("quake_retry_button"),
                            onClick = onRefresh,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 6.dp),
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                                Text("Reintentar", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
                is LoadState.Success -> {
                    val filtered = remember(quakeState.data, minMagFilter) {
                        quakeState.data.filter { it.magnitude >= minMagFilter }
                    }
                    if (filtered.isEmpty()) {
                        Text(
                            text = if (minMagFilter > 0.0) {
                                "Sin sismos recientes con M ≥ $minMagFilter en Chile."
                            } else {
                                "No se registraron sismos recientes ≥ 2.5 en Chile."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else if (showMapView) {
                        ChileEarthquakeMapPanel(
                            events = filtered,
                            referenceLat = referenceLat,
                            referenceLon = referenceLon,
                            referenceLabel = referenceLabel,
                            selectedEvent = mapSelectedQuake ?: filtered.first(),
                            onSelectEvent = { mapSelectedQuake = it },
                            onOpenDetail = { selectedQuake = it },
                            onExpandFullscreen = { showFullscreenMap = true },
                            mapHeight = 330.dp,
                        )
                    } else {
                        val latest = filtered.first()
                        val latestColor = magnitudeColor(latest.magnitude)
                        val intensity = seismicIntensityLabel(latest.magnitude)
                        val depthKind = depthClassification(latest.depthKm)

                        // Featured latest quake card with explicit magnitude, depth, distance & 24h time
                        GlassSoftBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quake_featured_card"),
                            shape = RoundedCornerShape(18.dp),
                            borderColor = latestColor.copy(alpha = 0.55f),
                            tintColor = latestColor.copy(alpha = 0.10f),
                            onClick = { selectedQuake = latest },
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(latestColor.copy(alpha = 0.22f))
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = "M ${String.format(Locale.US, "%.1f", latest.magnitude)}",
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 18.sp,
                                            color = latestColor,
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = latest.place,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "Intensidad: $intensity · ${TimeFormatters.formatRelativeTime(latest.timeMillis)} (${TimeFormatters.formatClockHm(latest.timeMillis)})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    MetricTile(
                                        icon = Icons.Filled.Layers,
                                        iconTint = MaterialTheme.colorScheme.secondary,
                                        label = "Profundidad",
                                        value = "${String.format(Locale.US, "%.1f", latest.depthKm)} km",
                                        modifier = Modifier.weight(1f),
                                    )
                                    MetricTile(
                                        icon = Icons.Filled.GpsFixed,
                                        iconTint = MaterialTheme.colorScheme.primary,
                                        label = "Tipo / Dist.",
                                        value = latest.distanceKm?.let { "${it.roundToInt()} km" } ?: depthKind,
                                        modifier = Modifier.weight(1f),
                                    )
                                }

                                Text(
                                    text = "Sismo $depthKind${latest.distanceKm?.let { " · a ${it.roundToInt()} km de $referenceLabel" }.orEmpty()} · Toca para ver detalle y mapa",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = latestColor,
                                )
                            }
                        }

                        if (filtered.size > 1) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                filtered.drop(1).take(6).forEach { ev ->
                                    val c = magnitudeColor(ev.magnitude)
                                    GlassSoftBox(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        contentPadding = 10.dp,
                                        onClick = { selectedQuake = ev },
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(c.copy(alpha = 0.18f))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                            ) {
                                                Text(
                                                    text = String.format(Locale.US, "%.1f", ev.magnitude),
                                                    fontFamily = MonoFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = c,
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = ev.place,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                val dStr = ev.distanceKm?.let { " · ${it.roundToInt()} km" }.orEmpty()
                                                Text(
                                                    text = "${ev.depthKm.roundToInt()} km (${depthClassification(ev.depthKm)})$dStr · ${TimeFormatters.formatRelativeTime(ev.timeMillis)}",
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

                    val cached = quakeState.data.firstOrNull()?.isFromCache == true
                    Text(
                        text = if (cached) {
                            "Mostrando caché sin conexión · se actualizará al volver la señal"
                        } else {
                            val alertTxt = if (alertsEnabled) "Alertas activas (M ≥ 4.5 o cercano)" else "Alertas silenciadas"
                            "${filtered.size} sismos · $alertTxt · auto-refresco 5 min"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (cached) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    )
                }
            }

            if (onPinSeismicWidget != null) {
                GlassSoftBox(
                    shape = CircleShape,
                    contentPadding = 0.dp,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                    tintColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pin_seismic_widget_button"),
                    onClick = onPinSeismicWidget,
                ) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Widgets,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Fijar widget SOS y Sismos en inicio",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }

    if (showFullscreenMap && quakeState is LoadState.Success) {
        val filtered = remember(quakeState.data, minMagFilter) {
            quakeState.data.filter { it.magnitude >= minMagFilter }
        }
        ChileEarthquakeMapDialog(
            events = filtered,
            referenceLat = referenceLat,
            referenceLon = referenceLon,
            referenceLabel = referenceLabel,
            selectedEvent = mapSelectedQuake ?: filtered.firstOrNull(),
            onSelectEvent = { mapSelectedQuake = it },
            onOpenDetail = { selectedQuake = it },
            onDismiss = { showFullscreenMap = false },
        )
    }

    selectedQuake?.let { quake ->
        EarthquakeDetailDialog(
            quake = quake,
            referenceLabel = referenceLabel,
            onDismiss = { selectedQuake = null },
            onOpenMaps = { lat, lng ->
                onOpenUrl("https://maps.google.com/?q=${String.format(Locale.US, "%.5f,%.5f", lat, lng)}")
            },
            onOpenReport = { url -> onOpenUrl(url) },
            onShare = {
                val coords = if (quake.latitude != null && quake.longitude != null) {
                    "\nEpicentro: https://maps.google.com/?q=${String.format(Locale.US, "%.5f,%.5f", quake.latitude, quake.longitude)}"
                } else {
                    ""
                }
                val summary = "Sismo M ${String.format(Locale.US, "%.1f", quake.magnitude)} (${seismicIntensityLabel(quake.magnitude)})\n" +
                    "Lugar: ${quake.place}\n" +
                    "Profundidad: ${String.format(Locale.US, "%.1f", quake.depthKm)} km (${depthClassification(quake.depthKm)})\n" +
                    "Hora Chile: ${TimeFormatters.formatShortDateTime(quake.timeMillis)}$coords\n" +
                    "Fuente: USGS"
                IntentHelpers.shareText(context, "Reporte sísmico — Menque SOS", summary)
            },
        )
    }
}

@Composable
private fun EarthquakeDetailDialog(
    quake: EarthquakeEvent,
    referenceLabel: String,
    onDismiss: () -> Unit,
    onOpenMaps: (Double, Double) -> Unit,
    onOpenReport: (String) -> Unit,
    onShare: () -> Unit,
) {
    val accent = magnitudeColor(quake.magnitude)
    val depthKind = depthClassification(quake.depthKm)
    val depthProgress = (quake.depthKm / 300.0).toFloat().coerceIn(0.05f, 1f)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.2f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "M ${String.format(Locale.US, "%.1f", quake.magnitude)}",
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent,
                    )
                }
                Text(
                    text = seismicIntensityLabel(quake.magnitude),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = quake.place,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Hora de Chile (24h): ${TimeFormatters.formatShortDateTime(quake.timeMillis)} (${TimeFormatters.formatRelativeTime(quake.timeMillis)})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Profundidad: ${String.format(Locale.US, "%.1f", quake.depthKm)} km ($depthKind)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    LinearProgressIndicator(
                        progress = { depthProgress },
                        color = accent,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape),
                    )
                }
                quake.distanceKm?.let { dist ->
                    Text(
                        text = "Distancia estimada: ${dist.roundToInt()} km de $referenceLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (quake.latitude != null && quake.longitude != null) {
                    Text(
                        text = "Coordenadas: ${String.format(Locale.US, "%.4f, %.4f", quake.latitude, quake.longitude)}",
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (quake.latitude != null && quake.longitude != null) {
                        GlassSoftBox(
                            shape = CircleShape,
                            onClick = { onOpenMaps(quake.latitude, quake.longitude) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Filled.Map, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text("Maps", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                    quake.detailUrl?.let { url ->
                        GlassSoftBox(
                            shape = CircleShape,
                            onClick = { onOpenReport(url) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                                Text("USGS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                    GlassSoftBox(
                        shape = CircleShape,
                        onClick = onShare,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Row(
                            modifier = Modifier.align(Alignment.Center),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                            Text("Enviar", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        },
    )
}

@Composable
private fun MetricTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    GlassSoftBox(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        contentPadding = 10.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun magnitudeColor(magnitude: Double): Color = when {
    magnitude >= 5.5 -> EmergencyRed
    magnitude >= 4.2 -> WarningAmber
    else -> MaterialTheme.colorScheme.primary
}
