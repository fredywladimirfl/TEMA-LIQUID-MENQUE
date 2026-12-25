package com.example.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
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
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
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
import com.example.hardware.EarthquakeNotifier
import com.example.hardware.TorchMode

private val WidgetSurfaceColor = Color(0xFF0B1220)
private val WidgetCardBorderTint = Color(0xFF1A263C)
private val WidgetSosRed = Color(0xFFDC2626)
private val WidgetAccentCyan = Color(0xFF06B6D4)
private val WidgetAmber = Color(0xFFF59E0B)
private val WidgetTextPrimary = Color(0xFFF8FAFC)
private val WidgetTextMuted = Color(0xFF94A3B8)

/**
 * Jetpack Glance (Compose for App Widgets) home screen widget providing instant one-tap access
 * to the SOS emergency panel, high-visibility strobe flashlight, and automatic SOS Morse beacon.
 */
class EmergencyGlanceWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val activeMode = EmergencyWidgetState.getTorchMode(context)
        provideContent {
            GlanceTheme {
                WidgetContent(context = context, activeMode = activeMode)
            }
        }
    }

    @Composable
    private fun WidgetContent(context: Context, activeMode: TorchMode) {
        val size = LocalSize.current
        val showHeader = size.height >= 86.dp
        val showMorseButton = size.width >= 200.dp

        val sosIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EarthquakeNotifier.EXTRA_OPEN_TAB, EarthquakeNotifier.TAB_EMERGENCY)
        }

        val statusLabel = when (activeMode) {
            TorchMode.BLINK -> "ESTROBO ON"
            TorchMode.SOS_MORSE -> "MORSE ON"
            TorchMode.STEADY -> "LUZ ON"
            TorchMode.OFF -> "LISTO"
        }
        val statusColor = when (activeMode) {
            TorchMode.BLINK -> WidgetAccentCyan
            TorchMode.SOS_MORSE -> WidgetSosRed
            TorchMode.STEADY -> WidgetAmber
            TorchMode.OFF -> WidgetTextMuted
        }

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(WidgetSurfaceColor)
                .cornerRadius(android.R.dimen.system_app_widget_background_radius)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (showHeader) {
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Liquid Emergencias",
                        style = TextStyle(
                            color = ColorProvider(WidgetTextPrimary),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight(),
                    )
                    Text(
                        text = statusLabel,
                        style = TextStyle(
                            color = ColorProvider(statusColor),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                }
                Spacer(modifier = GlanceModifier.height(6.dp))
            }

            Row(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Primary SOS button -> jumps straight to Emergency tab
                Box(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .fillMaxHeight()
                        .background(WidgetSosRed)
                        .cornerRadius(18.dp)
                        .clickable(actionStartActivity(sosIntent))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_sos),
                            contentDescription = "Abrir botón SOS",
                            modifier = GlanceModifier.size(20.dp),
                        )
                        Spacer(modifier = GlanceModifier.width(6.dp))
                        Text(
                            text = "SOS",
                            style = TextStyle(
                                color = ColorProvider(Color.White),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                        )
                    }
                }

                Spacer(modifier = GlanceModifier.width(8.dp))

                // Strobe / blink flashlight toggle button
                val blinkActive = activeMode == TorchMode.BLINK
                Box(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .fillMaxHeight()
                        .background(if (blinkActive) WidgetAccentCyan else WidgetCardBorderTint)
                        .cornerRadius(18.dp)
                        .clickable(actionRunCallback<ToggleStrobeAction>())
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_strobe),
                            contentDescription = "Linterna estroboscópica",
                            modifier = GlanceModifier.size(20.dp),
                        )
                        Spacer(modifier = GlanceModifier.width(5.dp))
                        Text(
                            text = if (blinkActive) "PARAR" else "Estrobo",
                            style = TextStyle(
                                color = ColorProvider(if (blinkActive) Color(0xFF041016) else WidgetTextPrimary),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                        )
                    }
                }

                if (showMorseButton) {
                    Spacer(modifier = GlanceModifier.width(8.dp))

                    // Automatic SOS Morse beacon toggle button
                    val morseActive = activeMode == TorchMode.SOS_MORSE
                    Box(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .fillMaxHeight()
                            .background(if (morseActive) WidgetAmber else WidgetCardBorderTint)
                            .cornerRadius(18.dp)
                            .clickable(actionRunCallback<ToggleSosMorseAction>())
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Image(
                                provider = ImageProvider(R.drawable.ic_widget_morse),
                                contentDescription = "SOS en código Morse",
                                modifier = GlanceModifier.size(20.dp),
                            )
                            Spacer(modifier = GlanceModifier.width(5.dp))
                            Text(
                                text = if (morseActive) "PARAR" else "Morse",
                                style = TextStyle(
                                    color = ColorProvider(if (morseActive) Color(0xFF1A1002) else WidgetTextPrimary),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

class ToggleStrobeAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        EmergencyFlashlightService.startOrToggle(context, TorchMode.BLINK)
        EmergencyWidgetState.refreshAllWidgets(context)
    }
}

class ToggleSosMorseAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        EmergencyFlashlightService.startOrToggle(context, TorchMode.SOS_MORSE)
        EmergencyWidgetState.refreshAllWidgets(context)
    }
}
