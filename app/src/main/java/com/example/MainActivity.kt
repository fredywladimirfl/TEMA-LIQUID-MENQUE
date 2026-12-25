package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppThemeMode
import com.example.model.isNightEmergencyHour
import com.example.model.resolveEffectiveThemeMode
import com.example.ui.LiquidDashboardScreen
import com.example.ui.MainViewModel
import com.example.ui.theme.DayBgBottom
import com.example.ui.theme.DeepAbyss
import com.example.ui.theme.LiquidEmergenciasTheme
import com.example.ui.theme.NightBgBottom
import android.content.Intent
import com.example.hardware.EarthquakeNotifier
import kotlinx.coroutines.delay
import java.util.Calendar

class MainActivity : ComponentActivity() {
    private var requestedTabState by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestedTabState = intent?.getStringExtra(EarthquakeNotifier.EXTRA_OPEN_TAB)

        val container = (application as LiquidApp).container

        setContent {
            val mainViewModel: MainViewModel = viewModel(
                factory = MainViewModel.Factory(container),
            )
            val themeMode by mainViewModel.themeMode.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            var isNightHour by remember {
                mutableStateOf(isNightEmergencyHour(com.example.util.TimeFormatters.currentChileHour()))
            }

            // Re-evaluate time-based nocturnal mode at the start of every minute in Chile time
            LaunchedEffect(Unit) {
                while (true) {
                    val cal = Calendar.getInstance(com.example.util.TimeFormatters.chileTimeZone)
                    isNightHour = isNightEmergencyHour(cal.get(Calendar.HOUR_OF_DAY))
                    val secToNextMin = 60 - cal.get(Calendar.SECOND)
                    delay((secToNextMin.coerceAtLeast(1) * 1000L))
                }
            }

            val effectiveMode = resolveEffectiveThemeMode(themeMode, isNightHour, systemDark)
            val useDarkBars = effectiveMode != AppThemeMode.LIGHT
            val navBarColor = when (effectiveMode) {
                AppThemeMode.NIGHT_TACTICAL -> NightBgBottom.toArgb()
                AppThemeMode.LIGHT -> DayBgBottom.toArgb()
                AppThemeMode.DARK, AppThemeMode.AUTO -> DeepAbyss.toArgb()
            }

            LaunchedEffect(useDarkBars, navBarColor) {
                val statusStyle = if (useDarkBars) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                }
                val navStyle = if (useDarkBars) {
                    SystemBarStyle.dark(navBarColor)
                } else {
                    SystemBarStyle.light(navBarColor, navBarColor)
                }
                enableEdgeToEdge(statusBarStyle = statusStyle, navigationBarStyle = navStyle)
            }

            LiquidEmergenciasTheme(themeMode = themeMode, isNightHour = isNightHour) {
                LiquidDashboardScreen(
                    viewModel = mainViewModel,
                    isNightHour = isNightHour,
                    requestedTabKey = requestedTabState,
                    onConsumeRequestedTab = { requestedTabState = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        requestedTabState = intent.getStringExtra(EarthquakeNotifier.EXTRA_OPEN_TAB)
    }
}
