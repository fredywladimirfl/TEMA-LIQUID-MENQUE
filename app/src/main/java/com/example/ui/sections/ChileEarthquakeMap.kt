package com.example.ui.sections

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.EarthquakeEvent
import com.example.model.depthClassification
import com.example.model.seismicIntensityLabel
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassSoftBox
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.LocalLiquidPalette
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WarningAmber
import com.example.util.TimeFormatters
import java.util.Locale
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt

data class GeoPoint(val lat: Double, val lon: Double)

data class MapCityPin(
    val name: String,
    val lat: Double,
    val lon: Double,
    val primary: Boolean = false,
    val isHomeBase: Boolean = false,
)

/**
 * Pure geographic projection and hit-testing utilities for Chile (17.5°S..56.2°S, 76.5°W..66.0°W)
 * using cosine-corrected equirectangular coordinates centered at -36.8°S (Biobío/Tomé).
 */
object ChileMapProjection {
    const val MIN_LAT = -56.2
    const val MAX_LAT = -17.3
    const val MIN_LON = -76.8
    const val MAX_LON = -66.0
    private val COS_REF = cos(Math.toRadians(-36.8))

    val WORLD_WIDTH: Double = (MAX_LON - MIN_LON) * COS_REF
    val WORLD_HEIGHT: Double = MAX_LAT - MIN_LAT

    /** Projects WGS84 coordinates into normalized [0..1] map-box space. */
    fun toNormalized(lat: Double, lon: Double): Pair<Float, Float> {
        val nx = (((lon - MIN_LON) * COS_REF) / WORLD_WIDTH).toFloat()
        val ny = ((MAX_LAT - lat) / WORLD_HEIGHT).toFloat()
        return nx to ny
    }

    /**
     * Converts normalized coordinates into viewport pixel coordinates while preserving
     * geographic aspect ratio with comfortable padding, then applying pan/zoom.
     */
    fun toScreenOffset(
        lat: Double,
        lon: Double,
        viewportWidth: Float,
        viewportHeight: Float,
        scale: Float,
        pan: Offset,
        paddingPx: Float = 24f,
    ): Offset {
        val availW = (viewportWidth - paddingPx * 2f).coerceAtLeast(1f)
        val availH = (viewportHeight - paddingPx * 2f).coerceAtLeast(1f)
        val worldAspect = (WORLD_WIDTH / WORLD_HEIGHT).toFloat()
        val fitH: Float
        val fitW: Float
        if (availW / availH > worldAspect) {
            fitH = availH
            fitW = fitH * worldAspect
        } else {
            fitW = availW
            fitH = fitW / worldAspect
        }
        val originX = (viewportWidth - fitW) / 2f
        val originY = (viewportHeight - fitH) / 2f
        val (nx, ny) = toNormalized(lat, lon)
        val baseX = originX + nx * fitW
        val baseY = originY + ny * fitH
        val center = Offset(viewportWidth / 2f, viewportHeight / 2f)
        return Offset(
            x = (baseX - center.x) * scale + center.x + pan.x,
            y = (baseY - center.y) * scale + center.y + pan.y,
        )
    }

    /** Returns marker radius in dp scaled cleanly by USGS earthquake magnitude. */
    fun markerRadiusDp(magnitude: Double): Float = when {
        magnitude >= 6.5 -> 15f
        magnitude >= 5.5 -> 12f
        magnitude >= 4.5 -> 9.5f
        magnitude >= 3.5 -> 7.5f
        else -> 5.5f
    }

    /** Computes pan offset needed to center a specific (lat, lon) coordinate at [targetScale]. */
    fun panToCenter(
        lat: Double,
        lon: Double,
        viewportWidth: Float,
        viewportHeight: Float,
        targetScale: Float,
        paddingPx: Float = 24f,
    ): Offset {
        val unpanned = toScreenOffset(lat, lon, viewportWidth, viewportHeight, targetScale, Offset.Zero, paddingPx)
        return Offset(viewportWidth / 2f - unpanned.x, viewportHeight / 2f - unpanned.y)
    }

    /** Finds the closest earthquake epicenter to [tap] within [maxHitRadiusPx]. */
    fun findNearestQuake(
        tap: Offset,
        events: List<EarthquakeEvent>,
        viewportWidth: Float,
        viewportHeight: Float,
        scale: Float,
        pan: Offset,
        maxHitRadiusPx: Float,
        paddingPx: Float = 24f,
    ): EarthquakeEvent? {
        var best: EarthquakeEvent? = null
        var bestDist = maxHitRadiusPx
        for (ev in events) {
            val lat = ev.latitude ?: continue
            val lon = ev.longitude ?: continue
            val pos = toScreenOffset(lat, lon, viewportWidth, viewportHeight, scale, pan, paddingPx)
            val d = hypot(pos.x - tap.x, pos.y - tap.y)
            if (d <= bestDist) {
                bestDist = d
                best = ev
            }
        }
        return best
    }
}

// Simplified authentic mainland Chile outline (Pacific coast southwards, Andes northwards)
private val CHILE_MAINLAND = listOf(
    GeoPoint(-18.35, -70.35), // Arica
    GeoPoint(-19.20, -70.25),
    GeoPoint(-20.22, -70.15), // Iquique
    GeoPoint(-22.05, -70.22),
    GeoPoint(-23.65, -70.40), // Antofagasta
    GeoPoint(-25.40, -70.48),
    GeoPoint(-27.06, -70.82), // Caldera
    GeoPoint(-28.48, -71.22),
    GeoPoint(-29.90, -71.28), // La Serena / Coquimbo
    GeoPoint(-31.90, -71.52),
    GeoPoint(-33.05, -71.63), // Valparaíso
    GeoPoint(-34.35, -72.02),
    GeoPoint(-35.33, -72.42), // Constitución
    GeoPoint(-36.62, -72.96), // Tomé / Menque
    GeoPoint(-36.82, -73.05), // Concepción
    GeoPoint(-37.85, -73.45),
    GeoPoint(-38.74, -73.40),
    GeoPoint(-39.82, -73.38), // Valdivia
    GeoPoint(-41.47, -73.78),
    GeoPoint(-42.65, -72.75),
    GeoPoint(-44.10, -73.15),
    GeoPoint(-45.95, -73.85), // Taitao
    GeoPoint(-47.30, -74.65),
    GeoPoint(-49.25, -74.85),
    GeoPoint(-51.60, -74.20),
    GeoPoint(-53.20, -72.60),
    GeoPoint(-54.90, -68.90),
    GeoPoint(-55.60, -67.30), // Cabo de Hornos area
    GeoPoint(-54.60, -68.10),
    GeoPoint(-52.50, -69.50),
    GeoPoint(-51.20, -72.30),
    GeoPoint(-49.20, -73.10),
    GeoPoint(-47.20, -72.25),
    GeoPoint(-45.57, -71.65), // Coyhaique east border
    GeoPoint(-43.60, -71.85),
    GeoPoint(-41.55, -71.85),
    GeoPoint(-39.50, -71.25),
    GeoPoint(-37.40, -71.05),
    GeoPoint(-35.20, -70.45),
    GeoPoint(-33.40, -70.05), // Santiago cordillera
    GeoPoint(-31.20, -70.45),
    GeoPoint(-28.80, -69.70),
    GeoPoint(-26.80, -68.60),
    GeoPoint(-24.20, -67.60),
    GeoPoint(-22.85, -67.90), // Altiplano
    GeoPoint(-20.90, -68.45),
    GeoPoint(-19.00, -68.95),
    GeoPoint(-17.55, -69.48), // Visviri
)

// Chiloé Island
private val CHILOE_ISLAND = listOf(
    GeoPoint(-41.88, -73.92),
    GeoPoint(-42.55, -74.12),
    GeoPoint(-43.35, -73.78),
    GeoPoint(-43.18, -73.45),
    GeoPoint(-42.45, -73.50),
    GeoPoint(-41.90, -73.52),
)

// Chile-Peru Trench approximate axis (offshore subduction zone)
private val PERU_CHILE_TRENCH = listOf(
    GeoPoint(-18.5, -71.8),
    GeoPoint(-22.0, -71.6),
    GeoPoint(-26.0, -71.9),
    GeoPoint(-30.0, -72.5),
    GeoPoint(-34.0, -73.1),
    GeoPoint(-37.0, -74.1),
    GeoPoint(-41.0, -74.8),
    GeoPoint(-45.5, -75.8),
)

private val MAP_CITIES = listOf(
    MapCityPin("Arica", -18.48, -70.31, primary = false),
    MapCityPin("Iquique", -20.22, -70.15, primary = true),
    MapCityPin("Antofagasta", -23.65, -70.40, primary = true),
    MapCityPin("La Serena", -29.90, -71.25, primary = false),
    MapCityPin("Valparaíso", -33.05, -71.62, primary = false),
    MapCityPin("Santiago", -33.45, -70.67, primary = true),
    MapCityPin("Tomé · Menque", -36.62, -72.96, primary = true, isHomeBase = true),
    MapCityPin("Concepción", -36.82, -73.04, primary = false),
    MapCityPin("Temuco", -38.74, -72.60, primary = false),
    MapCityPin("Pto. Montt", -41.47, -72.94, primary = true),
    MapCityPin("Coyhaique", -45.57, -72.07, primary = false),
    MapCityPin("Pta. Arenas", -53.16, -70.91, primary = true),
)

@Composable
fun ChileEarthquakeMapPanel(
    events: List<EarthquakeEvent>,
    referenceLat: Double,
    referenceLon: Double,
    referenceLabel: String,
    selectedEvent: EarthquakeEvent?,
    onSelectEvent: (EarthquakeEvent) -> Unit,
    onOpenDetail: (EarthquakeEvent) -> Unit,
    onExpandFullscreen: (() -> Unit)? = null,
    mapHeight: Dp = 330.dp,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLiquidPalette.current
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var scale by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }

    val plottableEvents = remember(events) {
        events.filter { it.latitude != null && it.longitude != null }
    }
    val activeQuake = remember(selectedEvent, plottableEvents) {
        selectedEvent?.takeIf { it.latitude != null && it.longitude != null }
            ?: plottableEvents.firstOrNull()
    }

    val pulseTransition = rememberInfiniteTransition(label = "epicenter_pulse")
    val pulsePhase by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_phase",
    )

    val oceanBgTop = if (palette.isNightTactical) Color(0xFF0A0202)
    else if (palette.isDark) Color(0xFF051822)
    else Color(0xFFD6EEF8)
    val oceanBgBottom = if (palette.isNightTactical) Color(0xFF020000)
    else if (palette.isDark) Color(0xFF020E14)
    else Color(0xFFBCE1F2)

    val landFill = if (palette.isNightTactical) Color(0xFF280A0A)
    else if (palette.isDark) Color(0xFF10373A)
    else Color(0xFFE7F4EF)
    val landStroke = if (palette.isNightTactical) palette.accentPrimary.copy(alpha = 0.72f)
    else if (palette.isDark) Color(0xFF39D6B8).copy(alpha = 0.65f)
    else Color(0xFF008F5A).copy(alpha = 0.65f)

    val gridColor = if (palette.isNightTactical) Color(0x33FFD154)
    else if (palette.isDark) Color(0x2867E8F9)
    else Color(0x2A0077B6)

    val labelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val accentSecondary = MaterialTheme.colorScheme.secondary

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(mapHeight)
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(oceanBgTop, oceanBgBottom)))
                .border(palette.borderStrokeDp, palette.softBorder, RoundedCornerShape(22.dp))
                .clipToBounds()
                .onSizeChanged { viewportSize = it }
                .pointerInput(plottableEvents, scale, pan, viewportSize) {
                    detectTapGestures { tap ->
                        if (viewportSize.width == 0 || viewportSize.height == 0) return@detectTapGestures
                        val hitRadius = with(density) { 28.dp.toPx() }
                        val hit = ChileMapProjection.findNearestQuake(
                            tap = tap,
                            events = plottableEvents,
                            viewportWidth = viewportSize.width.toFloat(),
                            viewportHeight = viewportSize.height.toFloat(),
                            scale = scale,
                            pan = pan,
                            maxHitRadiusPx = hitRadius,
                        )
                        if (hit != null) {
                            onSelectEvent(hit)
                        }
                    }
                }
                .pointerInput(viewportSize) {
                    detectTransformGestures { centroid, gesturePan, gestureZoom, _ ->
                        val prevScale = scale
                        val nextScale = (prevScale * gestureZoom).coerceIn(1f, 6f)
                        val appliedZoom = nextScale / prevScale
                        val center = Offset(viewportSize.width / 2f, viewportSize.height / 2f)
                        val newPan = (pan + gesturePan) * appliedZoom + (centroid - center) * (1f - appliedZoom)
                        val maxPanX = viewportSize.width * (nextScale * 0.55f)
                        val maxPanY = viewportSize.height * (nextScale * 0.55f)
                        scale = nextScale
                        pan = Offset(
                            x = newPan.x.coerceIn(-maxPanX, maxPanX),
                            y = newPan.y.coerceIn(-maxPanY, maxPanY),
                        )
                    }
                }
                .testTag("chile_earthquake_map_canvas"),
        ) {
            val mainlandPath = remember { Path() }
            val chiloePath = remember { Path() }
            val trenchPath = remember { Path() }
            val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f) }
            val linkDash = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f) }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val paddingPx = 24.dp.toPx()

                fun project(lat: Double, lon: Double): Offset =
                    ChileMapProjection.toScreenOffset(lat, lon, w, h, scale, pan, paddingPx)

                // Latitude graticule lines (-20° to -55°)
                val latStyle = TextStyle(color = mutedColor.copy(alpha = 0.65f), fontSize = 9.sp, fontFamily = MonoFontFamily)
                for (lat in -20 downTo -55 step 5) {
                    val left = project(lat.toDouble(), ChileMapProjection.MIN_LON)
                    val right = project(lat.toDouble(), ChileMapProjection.MAX_LON)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, left.y),
                        end = Offset(w, right.y),
                        strokeWidth = 1f,
                    )
                    if (left.y in 16f..(h - 16f)) {
                        drawText(
                            textMeasurer = textMeasurer,
                            text = "${-lat}°S",
                            topLeft = Offset(8.dp.toPx(), left.y - 12.dp.toPx()),
                            style = latStyle,
                        )
                    }
                }

                // Chile-Peru offshore subduction trench
                trenchPath.reset()
                PERU_CHILE_TRENCH.forEachIndexed { idx, gp ->
                    val pt = project(gp.lat, gp.lon)
                    if (idx == 0) trenchPath.moveTo(pt.x, pt.y) else trenchPath.lineTo(pt.x, pt.y)
                }
                drawPath(
                    path = trenchPath,
                    color = WarningAmber.copy(alpha = 0.35f),
                    style = Stroke(width = 1.5.dp.toPx(), pathEffect = dashEffect),
                )

                // Mainland Chile polygon
                mainlandPath.reset()
                CHILE_MAINLAND.forEachIndexed { idx, gp ->
                    val pt = project(gp.lat, gp.lon)
                    if (idx == 0) mainlandPath.moveTo(pt.x, pt.y) else mainlandPath.lineTo(pt.x, pt.y)
                }
                mainlandPath.close()
                drawPath(path = mainlandPath, color = landFill)
                drawPath(path = mainlandPath, color = landStroke, style = Stroke(width = 1.6.dp.toPx()))

                // Chiloé Island polygon
                chiloePath.reset()
                CHILOE_ISLAND.forEachIndexed { idx, gp ->
                    val pt = project(gp.lat, gp.lon)
                    if (idx == 0) chiloePath.moveTo(pt.x, pt.y) else chiloePath.lineTo(pt.x, pt.y)
                }
                chiloePath.close()
                drawPath(path = chiloePath, color = landFill)
                drawPath(path = chiloePath, color = landStroke, style = Stroke(width = 1.2.dp.toPx()))

                // Reference cities & labels (decluttered by zoom)
                val cityStyle = TextStyle(color = labelColor, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                val homeStyle = TextStyle(color = primaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                MAP_CITIES.forEach { city ->
                    if (!city.primary && scale < 1.6f) return@forEach
                    val pt = project(city.lat, city.lon)
                    if (pt.x < -30f || pt.x > w + 30f || pt.y < -20f || pt.y > h + 20f) return@forEach
                    drawCircle(
                        color = if (city.isHomeBase) primaryColor else labelColor.copy(alpha = 0.8f),
                        radius = if (city.isHomeBase) 4.dp.toPx() else 2.2.dp.toPx(),
                        center = pt,
                    )
                    drawText(
                        textMeasurer = textMeasurer,
                        text = city.name,
                        topLeft = Offset(pt.x + 6.dp.toPx(), pt.y - 7.dp.toPx()),
                        style = if (city.isHomeBase) homeStyle else cityStyle,
                        maxLines = 1,
                    )
                }

                // Distance line connecting user reference location to selected epicenter
                val refPt = project(referenceLat, referenceLon)
                if (activeQuake != null && activeQuake.latitude != null && activeQuake.longitude != null) {
                    val eqPt = project(activeQuake.latitude, activeQuake.longitude)
                    drawLine(
                        color = primaryColor.copy(alpha = 0.65f),
                        start = refPt,
                        end = eqPt,
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = linkDash,
                    )
                }

                // User reference / GPS pin
                drawCircle(
                    color = accentSecondary.copy(alpha = 0.25f),
                    radius = 10.dp.toPx(),
                    center = refPt,
                )
                drawCircle(
                    color = accentSecondary,
                    radius = 4.5.dp.toPx(),
                    center = refPt,
                )
                drawCircle(
                    color = Color.White,
                    radius = 2.dp.toPx(),
                    center = refPt,
                )

                // Draw earthquake epicenters (strongest/selected on top)
                val sortedForDraw = plottableEvents.sortedBy {
                    if (it.id == activeQuake?.id) Double.MAX_VALUE else it.magnitude
                }
                sortedForDraw.forEach { ev ->
                    val lat = ev.latitude ?: return@forEach
                    val lon = ev.longitude ?: return@forEach
                    val pt = project(lat, lon)
                    val isSelected = ev.id == activeQuake?.id
                    val color = quakeMarkerColor(ev.magnitude, primaryColor)
                    val baseR = ChileMapProjection.markerRadiusDp(ev.magnitude).dp.toPx()

                    if (isSelected) {
                        val pulseR = baseR + (pulsePhase * 20.dp.toPx())
                        drawCircle(
                            color = color.copy(alpha = (1f - pulsePhase) * 0.65f),
                            radius = pulseR,
                            center = pt,
                            style = Stroke(width = 2.dp.toPx()),
                        )
                    }

                    drawCircle(
                        color = color.copy(alpha = if (isSelected) 0.35f else 0.22f),
                        radius = baseR * 1.45f,
                        center = pt,
                    )
                    drawCircle(
                        color = color,
                        radius = baseR,
                        center = pt,
                    )
                    if (isSelected) {
                        drawCircle(
                            color = Color.White,
                            radius = baseR,
                            center = pt,
                            style = Stroke(width = 1.8.dp.toPx()),
                        )
                    }
                }
            }

            // Zoom & navigation control column (top-end, 48.dp touch targets)
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.End,
            ) {
                MapControlButton(
                    icon = Icons.Filled.Add,
                    contentDescription = "Acercar mapa",
                    testTag = "map_zoom_in_button",
                    onClick = { scale = (scale * 1.4f).coerceIn(1f, 6f) },
                )
                MapControlButton(
                    icon = Icons.Filled.Remove,
                    contentDescription = "Alejar mapa",
                    testTag = "map_zoom_out_button",
                    onClick = {
                        val next = (scale / 1.4f).coerceIn(1f, 6f)
                        scale = next
                        if (next <= 1.05f) pan = Offset.Zero
                    },
                )
                MapControlButton(
                    icon = Icons.Filled.MyLocation,
                    contentDescription = "Centrar en $referenceLabel",
                    testTag = "map_center_ref_button",
                    onClick = {
                        if (viewportSize.width > 0 && viewportSize.height > 0) {
                            val targetScale = 3.2f
                            scale = targetScale
                            pan = ChileMapProjection.panToCenter(
                                lat = referenceLat,
                                lon = referenceLon,
                                viewportWidth = viewportSize.width.toFloat(),
                                viewportHeight = viewportSize.height.toFloat(),
                                targetScale = targetScale,
                            )
                        }
                    },
                )
                MapControlButton(
                    icon = Icons.Filled.RestartAlt,
                    contentDescription = "Ver todo Chile",
                    testTag = "map_reset_button",
                    onClick = {
                        scale = 1f
                        pan = Offset.Zero
                    },
                )
                if (onExpandFullscreen != null) {
                    MapControlButton(
                        icon = Icons.Filled.Fullscreen,
                        contentDescription = "Expandir mapa",
                        testTag = "map_fullscreen_button",
                        onClick = onExpandFullscreen,
                    )
                }
            }

            // Compact top-left live zoom + count badge
            GlassSoftBox(
                shape = CircleShape,
                contentPadding = 0.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
            ) {
                Text(
                    text = "${plottableEvents.size} epicentros · ${String.format(Locale.US, "%.1f", scale)}×",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }

            // Compact bottom-left magnitude color legend
            GlassSoftBox(
                shape = RoundedCornerShape(12.dp),
                contentPadding = 0.dp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LegendDot(color = primaryColor, label = "<4.2")
                    LegendDot(color = WarningAmber, label = "4.2+")
                    LegendDot(color = EmergencyRed, label = "5.5+")
                }
            }
        }

        // Selected epicenter interactive readout card
        if (activeQuake != null) {
            val accent = quakeMarkerColor(activeQuake.magnitude, primaryColor)
            val distStr = activeQuake.distanceKm?.let { " · ${it.roundToInt()} km de $referenceLabel" }.orEmpty()
            GlassSoftBox(
                shape = RoundedCornerShape(16.dp),
                borderColor = accent.copy(alpha = 0.6f),
                tintColor = accent.copy(alpha = 0.12f),
                contentPadding = 12.dp,
                onClick = { onOpenDetail(activeQuake) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("map_selected_quake_card"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent.copy(alpha = 0.24f))
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = "M ${String.format(Locale.US, "%.1f", activeQuake.magnitude)}",
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = accent,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeQuake.place,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${activeQuake.depthKm.roundToInt()} km (${depthClassification(activeQuake.depthKm)}) · ${seismicIntensityLabel(activeQuake.magnitude)}$distStr · ${TimeFormatters.formatClockHm(activeQuake.timeMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        } else {
            Text(
                text = "Sin coordenadas de epicentro disponibles para este filtro.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun ChileEarthquakeMapDialog(
    events: List<EarthquakeEvent>,
    referenceLat: Double,
    referenceLon: Double,
    referenceLabel: String,
    selectedEvent: EarthquakeEvent?,
    onSelectEvent: (EarthquakeEvent) -> Unit,
    onOpenDetail: (EarthquakeEvent) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        ),
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .padding(horizontal = 12.dp, vertical = 20.dp),
            shape = RoundedCornerShape(28.dp),
            contentPadding = 16.dp,
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mapa sísmico de Chile",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Pellizca para hacer zoom · toca un epicentro para ver detalle",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("map_dialog_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Cerrar mapa",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    ChileEarthquakeMapPanel(
                        events = events,
                        referenceLat = referenceLat,
                        referenceLon = referenceLon,
                        referenceLabel = referenceLabel,
                        selectedEvent = selectedEvent,
                        onSelectEvent = onSelectEvent,
                        onOpenDetail = onOpenDetail,
                        onExpandFullscreen = null,
                        mapHeight = 520.dp,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
private fun MapControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
) {
    GlassSoftBox(
        shape = CircleShape,
        contentPadding = 0.dp,
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag),
        onClick = onClick,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .align(Alignment.Center)
                .size(20.dp),
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun quakeMarkerColor(magnitude: Double, primary: Color): Color = when {
    magnitude >= 5.5 -> EmergencyRed
    magnitude >= 4.2 -> WarningAmber
    else -> primary
}
