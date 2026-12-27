package com.example.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.R
import com.example.data.EmergencyRepository
import com.example.data.local.AppDatabase
import com.example.data.remote.NetworkModule
import com.example.hardware.EarthquakeNotifier
import com.example.model.EarthquakeEvent
import com.example.model.seismicIntensityLabel
import com.example.util.TimeFormatters
import java.util.Locale
import kotlin.math.roundToInt

private val SeismicBgColor = Color(0xFF0B1220)
private val SeismicCardColor = Color(0xFF152035)
private val SeismicSosRed = Color(0xFFDC2626)
private val SeismicTextPrimary = Color(0xFFF8FAFC)
private val SeismicTextMuted = Color(0xFF94A3B8)
private val SeismicMint = Color(0xFF10B981)
private val SeismicAmber = Color(0xFFF59E0B)
private val SeismicOrange = Color(0xFFF97316)
private val SeismicDangerRed = Color(0xFFEF4444)

/**
 * Pure formatting and layout helpers for [SeismicSosGlanceWidget] so sizing and
 * color rules can be unit-tested independently from RemoteViews rendering.
 */
object SeismicSosWidgetFormatter {
    const val SIGNIFICANT_ALERT_MAG = 4.5

    fun maxVisibleQuakes(widgetHeight: Dp): Int = when {
        widgetHeight >= 210.dp -> 3
        widgetHeight >= 145.dp -> 2
        else -> 1
    }

    fun badgeColor(magnitude: Double): Color = when {
        magnitude >= 5.5 -> SeismicDangerRed
        magnitude >= SIGNIFICANT_ALERT_MAG -> SeismicOrange
        magnitude >= 3.5 -> SeismicAmber
        else -> SeismicMint
    }

    fun badgeText(magnitude: Double): String =
        "M ${String.format(Locale.US, "%.1f", magnitude)}"

    fun subtitleLine(event: EarthquakeEvent): String {
        val depthStr = "${event.depthKm.roundToInt()} km"
        val intensity = seismicIntensityLabel(event.magnitude)
        val clock = TimeFormatters.formatClockHm(event.timeMillis)
        return "$depthStr · $intensity · $clock"
    }

    fun alertSummary(events: List<EarthquakeEvent>): Pair<String, Color> {
        val latest = events.firstOrNull() ?: return "Sin datos USGS" to SeismicTextMuted
        val strongestRecent = events.maxByOrNull { it.magnitude } ?: latest
        return if (strongestRecent.magnitude >= SIGNIFICANT_ALERT_MAG) {
            "Alerta ${badgeText(strongestRecent.magnitude)}" to badgeColor(strongestRecent.magnitude)
        } else {
            "Último ${badgeText(latest.magnitude)}" to badgeColor(latest.magnitude)
        }
    }
}

/**
 * Jetpack Glance home screen widget showing a one-tap SOS emergency button alongside
 * real recent Chile earthquakes pulled from the Room cache and live USGS API.
 */
class SeismicSosGlanceWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appContext = context.applicationContext
        val (events, lastCheckAt) = runCatching {
            val db = AppDatabase.getInstance(appContext)
            val repo = EmergencyRepository(
                dao = db.emergencyDao(),
                openMeteoApi = NetworkModule.openMeteoApi,
                usgsApi = NetworkModule.usgsApi,
            )
            val cached = repo.getCachedEarthquakes()
            val lastUpdate = cached.maxOfOrNull { it.timeMillis } ?: 0L
            cached to lastUpdate
        }.getOrDefault(emptyList<EarthquakeEvent>() to 0L)

        provideContent {
            GlanceTheme {
                WidgetContent(
                    context = appContext,
                    events = events,
                    lastUpdateMillis = lastCheckAt,
                )
            }
        }
    }

    @Composable
    private fun WidgetContent(
        context: Context,
        events: List<EarthquakeEvent>,
        lastUpdateMillis: Long,
    ) {
        val size = LocalSize.current
        val maxRows = SeismicSosWidgetFormatter.maxVisibleQuakes(size.height)
        val visibleEvents = events.take(maxRows)
        val showFooter = size.height >= 165.dp
        val (summaryText, summaryColor) = SeismicSosWidgetFormatter.alertSummary(events)

        val homeIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sosIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EarthquakeNotifier.EXTRA_OPEN_TAB, EarthquakeNotifier.TAB_EMERGENCY)
        }

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(SeismicBgColor)
                .cornerRadius(android.R.dimen.system_app_widget_background_radius)
                .padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Header row: icon + title + refresh action
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .clickable(actionStartActivity(homeIntent)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_seismic),
                        contentDescription = "Sismos en Chile",
                        modifier = GlanceModifier.size(16.dp),
                    )
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Text(
                        text = "Menque SOS · Sismos Chile",
                        style = TextStyle(
                            color = ColorProvider(SeismicTextPrimary),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                }
                Box(
                    modifier = GlanceModifier
                        .size(32.dp)
                        .background(SeismicCardColor)
                        .cornerRadius(16.dp)
                        .clickable(actionRunCallback<RefreshSeismicWidgetAction>()),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_refresh),
                        contentDescription = "Actualizar sismos de USGS",
                        modifier = GlanceModifier.size(16.dp),
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            // Quick SOS button + live alert summary
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = GlanceModifier
                        .background(SeismicSosRed)
                        .cornerRadius(16.dp)
                        .clickable(actionStartActivity(sosIntent))
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_sos),
                            contentDescription = "Abrir SOS de emergencia",
                            modifier = GlanceModifier.size(16.dp),
                        )
                        Spacer(modifier = GlanceModifier.width(6.dp))
                        Text(
                            text = "SOS",
                            style = TextStyle(
                                color = ColorProvider(Color.White),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                        )
                    }
                }

                Spacer(modifier = GlanceModifier.width(10.dp))

                Column(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .clickable(actionStartActivity(sosIntent)),
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(
                        text = summaryText,
                        style = TextStyle(
                            color = ColorProvider(summaryColor),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                    Text(
                        text = if (events.isNotEmpty()) "${events.size} eventos USGS" else "Toca actualizar",
                        style = TextStyle(
                            color = ColorProvider(SeismicTextMuted),
                            fontSize = 10.sp,
                        ),
                        maxLines = 1,
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            // Recent Chile earthquakes list
            if (visibleEvents.isEmpty()) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(SeismicCardColor)
                        .cornerRadius(14.dp)
                        .clickable(actionRunCallback<RefreshSeismicWidgetAction>())
                        .padding(10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Sin sismos cacheados · Toca para consultar USGS",
                        style = TextStyle(
                            color = ColorProvider(SeismicTextMuted),
                            fontSize = 11.sp,
                        ),
                        maxLines = 2,
                    )
                }
            } else {
                visibleEvents.forEachIndexed { index, event ->
                    val badgeColor = SeismicSosWidgetFormatter.badgeColor(event.magnitude)
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .background(SeismicCardColor)
                            .cornerRadius(12.dp)
                            .clickable(actionStartActivity(sosIntent))
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .width(52.dp)
                                .background(badgeColor.copy(alpha = 0.22f))
                                .cornerRadius(10.dp)
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = SeismicSosWidgetFormatter.badgeText(event.magnitude),
                                style = TextStyle(
                                    color = ColorProvider(badgeColor),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                maxLines = 1,
                            )
                        }
                        Spacer(modifier = GlanceModifier.width(8.dp))
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            Text(
                                text = event.place,
                                style = TextStyle(
                                    color = ColorProvider(SeismicTextPrimary),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                maxLines = 1,
                            )
                            Text(
                                text = SeismicSosWidgetFormatter.subtitleLine(event),
                                style = TextStyle(
                                    color = ColorProvider(SeismicTextMuted),
                                    fontSize = 10.sp,
                                ),
                                maxLines = 1,
                            )
                        }
                    }
                    if (index < visibleEvents.lastIndex) {
                        Spacer(modifier = GlanceModifier.height(5.dp))
                    }
                }
            }

            if (showFooter) {
                Spacer(modifier = GlanceModifier.height(6.dp))
                val footerText = if (lastUpdateMillis > 0L) {
                    "Fuente: USGS · Último evento ${TimeFormatters.formatClockHm(lastUpdateMillis)} hrs"
                } else {
                    "Fuente: USGS Chile"
                }
                Text(
                    text = footerText,
                    style = TextStyle(
                        color = ColorProvider(SeismicTextMuted),
                        fontSize = 10.sp,
                    ),
                    maxLines = 1,
                )
            }
        }
    }

    companion object {
        suspend fun refreshAllWidgets(context: Context) {
            runCatching {
                SeismicSosGlanceWidget().updateAll(context.applicationContext)
            }
        }
    }
}

class RefreshSeismicWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val appContext = context.applicationContext
        runCatching {
            val db = AppDatabase.getInstance(appContext)
            val repo = EmergencyRepository(
                dao = db.emergencyDao(),
                openMeteoApi = NetworkModule.openMeteoApi,
                usgsApi = NetworkModule.usgsApi,
            )
            repo.fetchChileEarthquakes()
        }
        SeismicSosGlanceWidget.refreshAllWidgets(appContext)
    }
}
