package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.EmergencyService
import com.example.model.LocationFix
import com.example.ui.components.EmergencyCallDialog
import com.example.ui.components.GlassSoftBox
import com.example.ui.components.LiquidBackground
import com.example.ui.components.LiveClockCard
import com.example.ui.components.NeonButtonContentColor
import com.example.ui.components.ThemeSelectorDialog
import com.example.ui.components.neonGradientBrush
import com.example.ui.components.themeModeIcon
import com.example.ui.sections.AmbientMusicCard
import com.example.ui.sections.BackgroundAlertsCard
import com.example.hardware.CompassMath
import com.example.ui.sections.CompassCard
import com.example.ui.sections.CompassQuickEntryCard
import com.example.ui.sections.EarthquakeCard
import com.example.ui.sections.EmergencyContactsCard
import com.example.ui.sections.EmergencyDialGridCard
import com.example.ui.sections.EmergencyDirectoryCard
import com.example.ui.sections.FieldSignalsCard
import com.example.ui.sections.FireStationsCard
import com.example.ui.sections.QuickAccessGrid
import com.example.ui.sections.QuickNoteCard
import com.example.ui.sections.QuickSignalsStrip
import com.example.ui.sections.RadioCodesCard
import com.example.ui.sections.SearchBarCard
import com.example.ui.sections.SosAndGpsCard
import com.example.ui.sections.WeatherCard
import com.example.ui.sections.ZelloIntegrationCard
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.LocalLiquidPalette
import com.example.ui.theme.WarningAmber
import com.example.util.IntentHelpers
import com.example.util.ZelloHelpers
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class AppTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
) {
    HOME(R.string.nav_home, Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "tab_home"),
    EMERGENCY(R.string.nav_emergencies, Icons.Filled.NotificationsActive, Icons.Outlined.NotificationsActive, "tab_emergency"),
    TOOLS(R.string.nav_tools, Icons.Filled.Build, Icons.Outlined.Build, "tab_tools"),
    LOG(R.string.nav_log, Icons.Filled.LocalFireDepartment, Icons.Outlined.LocalFireDepartment, "tab_log"),
}

@Composable
fun LiquidDashboardScreen(
    viewModel: MainViewModel,
    isNightHour: Boolean = false,
    requestedTabKey: String? = null,
    onConsumeRequestedTab: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val compassState by viewModel.compassState.collectAsStateWithLifecycle()
    val gpsState by viewModel.gpsState.collectAsStateWithLifecycle()
    val effectiveFix by viewModel.effectiveFix.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val flashlightState by viewModel.flashlightState.collectAsStateWithLifecycle()
    val sirenState by viewModel.sirenState.collectAsStateWithLifecycle()
    val quickNote by viewModel.quickNote.collectAsStateWithLifecycle()
    val noteStatus by viewModel.noteStatus.collectAsStateWithLifecycle()
    val stationStatuses by viewModel.stationStatuses.collectAsStateWithLifecycle()
    val radioLogs by viewModel.radioLogs.collectAsStateWithLifecycle()
    val zelloAlerts by viewModel.zelloAlerts.collectAsStateWithLifecycle()
    val zelloFilterKeywords by viewModel.zelloFilterKeywords.collectAsStateWithLifecycle()
    val zelloWorkConfig by viewModel.zelloWorkConfig.collectAsStateWithLifecycle()
    val zelloWorkState by viewModel.zelloWorkState.collectAsStateWithLifecycle()
    val sosContacts by viewModel.sosContacts.collectAsStateWithLifecycle()
    val primarySosContact = remember(sosContacts) {
        sosContacts.firstOrNull { it.isPrimary } ?: sosContacts.firstOrNull()
    }
    val quakeAlertsEnabled by viewModel.quakeAlertsEnabled.collectAsStateWithLifecycle()
    val windAlertsEnabled by viewModel.windAlertsEnabled.collectAsStateWithLifecycle()
    val lastBgCheckInfo by viewModel.lastBgCheckInfo.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val selectedCityId by viewModel.selectedCityId.collectAsStateWithLifecycle()
    val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()
    val quakeState by viewModel.quakeState.collectAsStateWithLifecycle()
    val palette = LocalLiquidPalette.current

    var currentTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    var pendingCallService by remember { mutableStateOf<EmergencyService?>(null) }
    var pendingGpsAction by remember { mutableStateOf<String?>(null) }
    var pendingAlertTarget by remember { mutableStateOf("quake") }
    var isInForeground by remember { mutableStateOf(true) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var hasLocationPermission by remember { mutableStateOf(viewModel.hasLocationPermission()) }
    var hasFineLocationPermission by remember { mutableStateOf(viewModel.hasFineLocationPermission()) }
    var isSystemLocationEnabled by remember { mutableStateOf(viewModel.isSystemLocationEnabled()) }
    var isAcquiringSosFix by remember { mutableStateOf(false) }

    fun refreshLocationFlags() {
        hasLocationPermission = viewModel.hasLocationPermission()
        hasFineLocationPermission = viewModel.hasFineLocationPermission()
        isSystemLocationEnabled = viewModel.isSystemLocationEnabled()
    }

    fun showMessage(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    fun showMessageWithSettingsAction(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val res = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = "Ajustes",
            )
            if (res == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                IntentHelpers.openAppSettings(context)
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            when (pendingAlertTarget) {
                "wind" -> {
                    viewModel.setWindAlertsEnabled(true)
                    showMessage("Alertas de viento y riesgo 30-30-30 activadas.")
                }
                "test" -> {
                    val sent = viewModel.sendTestAlertNotification()
                    showMessage(if (sent) "Notificación de prueba enviada." else "No se pudo mostrar la alerta.")
                }
                else -> {
                    viewModel.setQuakeAlertsEnabled(true)
                    showMessage("Alertas sísmicas activadas (M ≥ 4.5 o cercanas).")
                }
            }
        } else {
            if (pendingAlertTarget == "wind") viewModel.setWindAlertsEnabled(false)
            else if (pendingAlertTarget == "quake") viewModel.setQuakeAlertsEnabled(false)
            showMessage("Permiso de notificaciones denegado. Puedes activarlo en Ajustes.")
        }
    }

    val sendSosNow: (String, LocationFix?) -> Unit = { channel, fix ->
        val msg = IntentHelpers.buildSosMessage(fix)
        if (channel == "whatsapp") {
            if (!IntentHelpers.openWhatsAppSos(context, msg, primarySosContact)) {
                showMessage("WhatsApp no disponible; abriendo SMS de emergencia…")
                if (!IntentHelpers.openSmsSos(context, msg, sosContacts)) {
                    showMessage(context.getString(R.string.error_open_app))
                }
            }
        } else {
            if (!IntentHelpers.openSmsSos(context, msg, sosContacts)) {
                showMessage(context.getString(R.string.error_open_app))
            }
        }
    }

    val acquireAndSendSos: (String) -> Unit = { channel ->
        if (!isAcquiringSosFix) {
            scope.launch {
                isAcquiringSosFix = true
                val freshFix = try {
                    viewModel.acquireFixForSos(timeoutMs = 3500L)
                } finally {
                    isAcquiringSosFix = false
                }
                refreshLocationFlags()
                sendSosNow(channel, freshFix ?: effectiveFix)
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        refreshLocationFlags()
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        val action = pendingGpsAction
        pendingGpsAction = null

        if (granted) {
            val started = viewModel.startGps()
            when (action) {
                "weather" -> {
                    if (started && !viewModel.loadWeatherFromCurrentGps()) {
                        showMessage("GPS activado. Espera unos segundos a que llegue la señal para el clima local.")
                    }
                }
                "sos_whatsapp" -> acquireAndSendSos("whatsapp")
                "sos_sms" -> acquireAndSendSos("sms")
                "upgrade_fine" -> {
                    if (result[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
                        showMessage("Ubicación precisa activada para el enlace de Google Maps.")
                    } else {
                        showMessageWithSettingsAction("Ubicación aproximada activa. Puedes activar 'Precisa' en Ajustes.")
                    }
                }
            }
        } else {
            if (action == "sos_whatsapp") {
                showMessageWithSettingsAction("Ubicación denegada. Enviando SOS sin GPS en vivo.")
                sendSosNow("whatsapp", effectiveFix)
            } else if (action == "sos_sms") {
                showMessageWithSettingsAction("Ubicación denegada. Enviando SMS SOS sin GPS en vivo.")
                sendSosNow("sms", effectiveFix)
            } else {
                showMessageWithSettingsAction(context.getString(R.string.error_location_denied))
            }
        }
    }

    fun requestLocationPermissionOnly() {
        pendingGpsAction = if (hasLocationPermission) "upgrade_fine" else "gps"
        locationPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ),
        )
    }

    fun requestGpsToggle() {
        if (gpsState.active) {
            viewModel.stopGps()
        } else if (viewModel.hasLocationPermission()) {
            viewModel.startGps()
        } else {
            pendingGpsAction = "gps"
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    fun requestGpsWeather() {
        if (viewModel.hasLocationPermission()) {
            if (!viewModel.loadWeatherFromCurrentGps()) {
                viewModel.startGps()
                showMessage("Buscando señal GPS… toca nuevamente cuando aparezcan tus coordenadas.")
            }
        } else {
            pendingGpsAction = "weather"
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    fun toggleQuakeAlerts() {
        if (quakeAlertsEnabled) {
            viewModel.setQuakeAlertsEnabled(false)
            showMessage("Alertas sísmicas silenciadas.")
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !viewModel.hasNotificationPermission()) {
            pendingAlertTarget = "quake"
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.setQuakeAlertsEnabled(true)
            showMessage("Alertas sísmicas activadas (M ≥ 4.5 o cercanas).")
        }
    }

    fun toggleWindAlerts() {
        if (windAlertsEnabled) {
            viewModel.setWindAlertsEnabled(false)
            showMessage("Alertas de viento y riesgo 30-30-30 silenciadas.")
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !viewModel.hasNotificationPermission()) {
            pendingAlertTarget = "wind"
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.setWindAlertsEnabled(true)
            showMessage("Alertas de viento y riesgo 30-30-30 activadas.")
        }
    }

    // Jump to requested tab when user taps an early-warning notification
    LaunchedEffect(requestedTabKey) {
        when (requestedTabKey) {
            com.example.hardware.EarthquakeNotifier.TAB_EMERGENCY -> {
                currentTab = AppTab.EMERGENCY
                onConsumeRequestedTab()
            }
            com.example.hardware.EarthquakeNotifier.TAB_HOME -> {
                currentTab = AppTab.HOME
                onConsumeRequestedTab()
            }
            com.example.hardware.EarthquakeNotifier.TAB_LOG -> {
                currentTab = AppTab.LOG
                onConsumeRequestedTab()
            }
        }
    }

    // Auto-start GPS silently when user opens Emergencies tab and permission is already granted
    LaunchedEffect(currentTab) {
        if (currentTab == AppTab.EMERGENCY) {
            viewModel.ensureGpsStartedIfPermitted()
        }
    }

    // Pause liquid background animations + manage sensors/GPS grace timeout with lifecycle
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    isInForeground = true
                    refreshLocationFlags()
                    viewModel.onAppEnteredForeground()
                }
                Lifecycle.Event.ON_RESUME -> {
                    refreshLocationFlags()
                    if (currentTab == AppTab.EMERGENCY) {
                        viewModel.ensureGpsStartedIfPermitted()
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    isInForeground = false
                    viewModel.onAppEnteredBackground()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val openUrlSafe: (String) -> Unit = { url ->
        if (!IntentHelpers.openUrl(context, url)) {
            showMessage(context.getString(R.string.error_open_app))
        }
    }

    val triggerWhatsAppSos: (LocationFix?) -> Unit = { _ ->
        refreshLocationFlags()
        if (!viewModel.hasLocationPermission()) {
            pendingGpsAction = "sos_whatsapp"
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        } else {
            acquireAndSendSos("whatsapp")
        }
    }

    val triggerSmsSos: (LocationFix?) -> Unit = { _ ->
        refreshLocationFlags()
        if (!viewModel.hasLocationPermission()) {
            pendingGpsAction = "sos_sms"
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        } else {
            acquireAndSendSos("sms")
        }
    }

    val shareShiftReport: () -> Unit = {
        val report = IntentHelpers.buildShiftReport(stationStatuses, radioLogs)
        if (!IntentHelpers.shareText(context, "Resumen de turno — Menque SOS", report)) {
            showMessage(context.getString(R.string.error_open_app))
        }
    }

    val shareCompassHeading: () -> Unit = {
        val deg = compassState.azimuthDegrees
        if (deg != null) {
            val northRef = if (compassState.useTrueNorth && compassState.declinationDegrees != null) {
                "Norte verdadero"
            } else {
                "Norte magnético"
            }
            val coordsLine = effectiveFix?.let { "\nUbicación: ${IntentHelpers.buildGoogleMapsUrl(it)}" }.orEmpty()
            val text = "Rumbo Menque SOS: ${deg.roundToInt()}° ${CompassMath.cardinalFull(deg)} ($northRef)$coordsLine"
            if (!IntentHelpers.shareText(context, "Rumbo — Menque SOS", text)) {
                showMessage(context.getString(R.string.error_open_app))
            }
        }
    }

    val pinSeismicWidget: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val appWidgetManager = context.getSystemService(android.appwidget.AppWidgetManager::class.java)
            val provider = android.content.ComponentName(context, com.example.widget.SeismicSosWidgetReceiver::class.java)
            val supported = appWidgetManager?.isRequestPinAppWidgetSupported == true
            if (supported && appWidgetManager.requestPinAppWidget(provider, null, null)) {
                showMessage("Confirma para fijar el widget SOS y Sismos Chile en tu inicio.")
            } else {
                showMessage("Mantén presionada tu pantalla de inicio > Widgets > Menque SOS.")
            }
        } else {
            showMessage("Mantén presionada tu pantalla de inicio > Widgets > Menque SOS.")
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        val isTwoColumn = maxWidth >= 840.dp

        LiquidBackground(animate = isInForeground)

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.navigationBarsPadding(),
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = palette.navBarBg,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.navigationBarsPadding(),
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = if (tab == AppTab.EMERGENCY) EmergencyRed else NeonButtonContentColor,
                                    selectedTextColor = if (tab == AppTab.EMERGENCY) EmergencyRed else MaterialTheme.colorScheme.primary,
                                    indicatorColor = if (tab == AppTab.EMERGENCY) EmergencyRed.copy(alpha = 0.22f) else MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag(tab.tag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding()),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = palette.navBarBg,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .navigationBarsPadding(),
                    ) {
                        Spacer(Modifier.height(12.dp))
                        Image(
                            painter = painterResource(id = R.drawable.logo_sexta_cia),
                            contentDescription = "Escudo Sexta Compañía Menque",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape),
                        )
                        Spacer(Modifier.height(20.dp))
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = if (tab == AppTab.EMERGENCY) EmergencyRed else NeonButtonContentColor,
                                    selectedTextColor = if (tab == AppTab.EMERGENCY) EmergencyRed else MaterialTheme.colorScheme.primary,
                                    indicatorColor = if (tab == AppTab.EMERGENCY) EmergencyRed.copy(alpha = 0.22f) else MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag(tab.tag),
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .statusBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Header with live connectivity badge
                    Row(
                        modifier = Modifier
                            .widthIn(max = if (isTwoColumn) 980.dp else 620.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_sexta_cia),
                            contentDescription = "Escudo Sexta Compañía Menque",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.app_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (palette.isNightTactical) {
                            GlassSoftBox(
                                shape = CircleShape,
                                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                tintColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.24f),
                                contentPadding = 8.dp,
                                onClick = { showThemeDialog = true },
                                modifier = Modifier.testTag("theme_selector_button"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = themeModeIcon(themeMode),
                                        contentDescription = "Tema nocturno de alto contraste activo",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = if (themeMode == com.example.model.AppThemeMode.AUTO) "Auto·N" else "Noct.",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        } else {
                            IconButton(
                                onClick = { showThemeDialog = true },
                                modifier = Modifier.testTag("theme_selector_button"),
                            ) {
                                Icon(
                                    imageVector = themeModeIcon(themeMode),
                                    contentDescription = "Cambiar tema (${themeMode.label})",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        GlassSoftBox(
                            shape = CircleShape,
                            borderColor = (if (isOnline) MaterialTheme.colorScheme.primary else WarningAmber).copy(alpha = 0.5f),
                            tintColor = (if (isOnline) MaterialTheme.colorScheme.primary else WarningAmber).copy(alpha = 0.14f),
                            contentPadding = 8.dp,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 4.dp),
                            ) {
                                Icon(
                                    imageVector = if (isOnline) Icons.Filled.Wifi else Icons.Filled.WifiOff,
                                    contentDescription = if (isOnline) "En línea" else "Sin conexión",
                                    tint = if (isOnline) MaterialTheme.colorScheme.primary else WarningAmber,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = if (isOnline) "En línea" else "Caché",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isOnline) MaterialTheme.colorScheme.primary else WarningAmber,
                                )
                            }
                        }
                    }

                    Crossfade(
                        targetState = currentTab,
                        label = "tab_content",
                        modifier = Modifier.weight(1f),
                    ) { tab ->
                        LazyColumn(
                            modifier = Modifier
                                .widthIn(max = if (isTwoColumn) 980.dp else 620.dp)
                                .fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            when (tab) {
                                AppTab.HOME -> {
                                    item(key = "clock") {
                                        LiveClockCard()
                                    }
                                    item(key = "search") {
                                        SearchBarCard(
                                            onSearch = { q ->
                                                if (!IntentHelpers.searchWeb(context, q)) {
                                                    showMessage(context.getString(R.string.error_open_app))
                                                }
                                            },
                                        )
                                    }
                                    item(key = "dial_grid") {
                                        EmergencyDialGridCard(
                                            onSelectService = { pendingCallService = it },
                                        )
                                    }
                                    item(key = "quick_access") {
                                        QuickAccessGrid(onOpenUrl = openUrlSafe)
                                    }
                                    item(key = "compass_quick") {
                                        CompassQuickEntryCard(
                                            compassState = compassState,
                                            onOpenCompass = {
                                                viewModel.startCompassIfNeeded()
                                                currentTab = AppTab.TOOLS
                                            },
                                        )
                                    }
                                    if (isTwoColumn) {
                                        item(key = "live_row") {
                                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                                WeatherCard(
                                                    selectedCityId = selectedCityId,
                                                    weatherState = weatherState,
                                                    onSelectCity = viewModel::selectCity,
                                                    onUseGpsWeather = ::requestGpsWeather,
                                                    onRetry = viewModel::refreshWeather,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                EarthquakeCard(
                                                    quakeState = quakeState,
                                                    alertsEnabled = quakeAlertsEnabled,
                                                    referenceLabel = viewModel.referenceLocationLabel(),
                                                    onToggleAlerts = ::toggleQuakeAlerts,
                                                    onRefresh = viewModel::refreshEarthquakes,
                                                    onOpenUrl = openUrlSafe,
                                                    onPinSeismicWidget = pinSeismicWidget,
                                                    referenceLat = effectiveFix?.latitude ?: -36.6177,
                                                    referenceLon = effectiveFix?.longitude ?: -72.9559,
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                        }
                                    } else {
                                        item(key = "weather") {
                                            WeatherCard(
                                                selectedCityId = selectedCityId,
                                                weatherState = weatherState,
                                                onSelectCity = viewModel::selectCity,
                                                onUseGpsWeather = ::requestGpsWeather,
                                                onRetry = viewModel::refreshWeather,
                                            )
                                        }
                                        item(key = "quakes") {
                                            EarthquakeCard(
                                                quakeState = quakeState,
                                                alertsEnabled = quakeAlertsEnabled,
                                                referenceLabel = viewModel.referenceLocationLabel(),
                                                onToggleAlerts = ::toggleQuakeAlerts,
                                                onRefresh = viewModel::refreshEarthquakes,
                                                onOpenUrl = openUrlSafe,
                                                onPinSeismicWidget = pinSeismicWidget,
                                                referenceLat = effectiveFix?.latitude ?: -36.6177,
                                                referenceLon = effectiveFix?.longitude ?: -72.9559,
                                            )
                                        }
                                    }
                                }

                                AppTab.EMERGENCY -> {
                                    item(key = "quick_signals") {
                                        QuickSignalsStrip(
                                            flashlightState = flashlightState,
                                            sirenState = sirenState,
                                            onToggleBlink = viewModel::toggleFlashlightBlink,
                                            onToggleSosMorse = viewModel::toggleFlashlightSos,
                                            onToggleSiren = viewModel::toggleSiren,
                                        )
                                    }
                                    item(key = "sos_gps") {
                                        SosAndGpsCard(
                                            gpsState = gpsState,
                                            effectiveFix = effectiveFix,
                                            contacts = sosContacts,
                                            hasLocationPermission = hasLocationPermission,
                                            hasFineLocationPermission = hasFineLocationPermission,
                                            isSystemLocationEnabled = isSystemLocationEnabled,
                                            isAcquiringSosFix = isAcquiringSosFix,
                                            onRequestLocationPermission = ::requestLocationPermissionOnly,
                                            onOpenAppSettings = {
                                                if (!IntentHelpers.openAppSettings(context)) {
                                                    showMessage(context.getString(R.string.error_open_app))
                                                }
                                            },
                                            onOpenLocationSettings = {
                                                if (!IntentHelpers.openLocationSettings(context)) {
                                                    showMessage(context.getString(R.string.error_open_app))
                                                }
                                            },
                                            onToggleGps = ::requestGpsToggle,
                                            onTriggerWhatsApp = triggerWhatsAppSos,
                                            onTriggerSms = triggerSmsSos,
                                            onCopyCoords = { text ->
                                                val ok = IntentHelpers.copyToClipboard(context, "Ubicación SOS", text)
                                                showMessage(
                                                    if (ok) "Coordenadas copiadas al portapapeles."
                                                    else context.getString(R.string.error_clipboard),
                                                )
                                            },
                                            onOpenMaps = { fix ->
                                                if (!IntentHelpers.openMaps(context, fix)) {
                                                    showMessage(context.getString(R.string.error_open_app))
                                                }
                                            },
                                        )
                                    }
                                    item(key = "sos_contacts") {
                                        EmergencyContactsCard(
                                            contacts = sosContacts,
                                            onAddContact = { name, phone ->
                                                viewModel.addSosContact(name, phone) { ok ->
                                                    showMessage(
                                                        if (ok) "Contacto SOS agregado."
                                                        else "Ingresa un número válido (mín. 7 dígitos).",
                                                    )
                                                }
                                            },
                                            onRemoveContact = { id ->
                                                viewModel.removeSosContact(id)
                                                showMessage("Contacto SOS eliminado.")
                                            },
                                            onSetPrimary = { id ->
                                                viewModel.setPrimarySosContact(id)
                                                showMessage("Contacto principal actualizado.")
                                            },
                                            onCallContact = { number ->
                                                if (!IntentHelpers.dialEmergency(context, number)) {
                                                    showMessage(context.getString(R.string.error_open_app))
                                                }
                                            },
                                            onWhatsAppContact = { target ->
                                                val msg = IntentHelpers.buildSosMessage(effectiveFix)
                                                if (!IntentHelpers.openWhatsAppSos(context, msg, target)) {
                                                    showMessage(context.getString(R.string.error_open_app))
                                                }
                                            },
                                        )
                                    }
                                    item(key = "bg_alerts_em") {
                                        BackgroundAlertsCard(
                                            quakeAlertsEnabled = quakeAlertsEnabled,
                                            windAlertsEnabled = windAlertsEnabled,
                                            lastBgCheckInfo = lastBgCheckInfo,
                                            onToggleQuakeAlerts = ::toggleQuakeAlerts,
                                            onToggleWindAlerts = ::toggleWindAlerts,
                                            onCheckNow = {
                                                viewModel.runImmediateAlertCheck()
                                                showMessage("Revisión en segundo plano (WorkManager) iniciada…")
                                            },
                                            onSendTestAlert = {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !viewModel.hasNotificationPermission()) {
                                                    pendingAlertTarget = "test"
                                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                } else {
                                                    val sent = viewModel.sendTestAlertNotification()
                                                    showMessage(
                                                        if (sent) "Alerta temprana de prueba enviada."
                                                        else "Activa las notificaciones en Ajustes para recibir alertas.",
                                                    )
                                                }
                                            },
                                        )
                                    }
                                    item(key = "directory") {
                                        EmergencyDirectoryCard(
                                            onSelectService = { pendingCallService = it },
                                        )
                                    }
                                    item(key = "quakes_em") {
                                        EarthquakeCard(
                                            quakeState = quakeState,
                                            alertsEnabled = quakeAlertsEnabled,
                                            referenceLabel = viewModel.referenceLocationLabel(),
                                            onToggleAlerts = ::toggleQuakeAlerts,
                                            onRefresh = viewModel::refreshEarthquakes,
                                            onOpenUrl = openUrlSafe,
                                            onPinSeismicWidget = pinSeismicWidget,
                                            referenceLat = effectiveFix?.latitude ?: -36.6177,
                                            referenceLon = effectiveFix?.longitude ?: -72.9559,
                                        )
                                    }
                                }

                                AppTab.TOOLS -> {
                                    item(key = "field_signals") {
                                        FieldSignalsCard(
                                            flashlightState = flashlightState,
                                            sirenState = sirenState,
                                            onToggleSteady = viewModel::toggleFlashlightSteady,
                                            onToggleBlink = viewModel::toggleFlashlightBlink,
                                            onBlinkHzChange = viewModel::setFlashlightBlinkHz,
                                            onToggleSosMorse = viewModel::toggleFlashlightSos,
                                            onTurnOffFlashlight = viewModel::turnOffFlashlight,
                                            onToggleSiren = viewModel::toggleSiren,
                                            onToggleWhistle = viewModel::toggleWhistle,
                                            onStopSiren = viewModel::stopSiren,
                                            onSirenVolumeChange = viewModel::setSirenVolume,
                                            onPinWidget = {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                                    val appWidgetManager = context.getSystemService(android.appwidget.AppWidgetManager::class.java)
                                                    val provider = android.content.ComponentName(context, com.example.widget.EmergencyWidgetReceiver::class.java)
                                                    val supported = appWidgetManager?.isRequestPinAppWidgetSupported == true
                                                    if (supported && appWidgetManager.requestPinAppWidget(provider, null, null)) {
                                                        showMessage("Confirma para fijar el widget SOS y Estrobo en tu inicio.")
                                                    } else {
                                                        showMessage("Mantén presionada tu pantalla de inicio > Widgets > Menque SOS.")
                                                    }
                                                } else {
                                                    showMessage("Mantén presionada tu pantalla de inicio > Widgets > Menque SOS.")
                                                }
                                            },
                                        )
                                    }
                                    if (isTwoColumn) {
                                        item(key = "tools_row") {
                                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                                CompassCard(
                                                    compassState = compassState,
                                                    onToggleCompass = viewModel::toggleCompass,
                                                    onToggleNorthMode = viewModel::toggleCompassNorthMode,
                                                    onToggleBearingLock = viewModel::toggleCompassBearingLock,
                                                    onShareHeading = shareCompassHeading,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                AmbientMusicCard(
                                                    audioState = audioState,
                                                    onTogglePlay = viewModel::togglePlayPause,
                                                    onPrevious = viewModel::previousTrack,
                                                    onNext = viewModel::nextTrack,
                                                    onSelectTrack = viewModel::selectTrack,
                                                    onVolumeChange = viewModel::setVolume,
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                        }
                                    } else {
                                        item(key = "compass") {
                                            CompassCard(
                                                compassState = compassState,
                                                onToggleCompass = viewModel::toggleCompass,
                                                onToggleNorthMode = viewModel::toggleCompassNorthMode,
                                                onToggleBearingLock = viewModel::toggleCompassBearingLock,
                                                onShareHeading = shareCompassHeading,
                                            )
                                        }
                                        item(key = "music") {
                                            AmbientMusicCard(
                                                audioState = audioState,
                                                onTogglePlay = viewModel::togglePlayPause,
                                                onPrevious = viewModel::previousTrack,
                                                onNext = viewModel::nextTrack,
                                                onSelectTrack = viewModel::selectTrack,
                                                onVolumeChange = viewModel::setVolume,
                                            )
                                        }
                                    }
                                    item(key = "note") {
                                        QuickNoteCard(
                                            savedNote = quickNote,
                                            statusMessage = noteStatus,
                                            onSave = viewModel::saveNote,
                                        )
                                    }
                                }

                                AppTab.LOG -> {
                                    if (isTwoColumn) {
                                        item(key = "ops_row") {
                                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                                FireStationsCard(
                                                    stationStatuses = stationStatuses,
                                                    onCycleStation = viewModel::cycleStation,
                                                    onShareShiftReport = shareShiftReport,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                RadioCodesCard(
                                                    logs = radioLogs,
                                                    currentFix = effectiveFix,
                                                    onRequestGpsForAddress = ::requestGpsToggle,
                                                    onRegisterCode = viewModel::registerRadioCode,
                                                    onDeleteLog = viewModel::deleteRadioLog,
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                        }
                                    } else {
                                        item(key = "stations") {
                                            FireStationsCard(
                                                stationStatuses = stationStatuses,
                                                onCycleStation = viewModel::cycleStation,
                                                onShareShiftReport = shareShiftReport,
                                            )
                                        }
                                        item(key = "radio_codes") {
                                            RadioCodesCard(
                                                logs = radioLogs,
                                                currentFix = effectiveFix,
                                                onRequestGpsForAddress = ::requestGpsToggle,
                                                onRegisterCode = viewModel::registerRadioCode,
                                                onDeleteLog = viewModel::deleteRadioLog,
                                            )
                                        }
                                    }
                                    item(key = "zello_integration") {
                                        ZelloIntegrationCard(
                                            alerts = zelloAlerts,
                                            filterKeywords = zelloFilterKeywords,
                                            workConfig = zelloWorkConfig,
                                            workState = zelloWorkState,
                                            currentFix = effectiveFix,
                                            onSaveFilterKeywords = viewModel::setZelloFilterKeywords,
                                            onClearAlerts = viewModel::clearZelloAlerts,
                                            onConnectWork = viewModel::connectZelloWork,
                                            onDisconnectWork = viewModel::disconnectZelloWork,
                                            onSendWorkMessage = viewModel::sendZelloWorkMessage,
                                            onShareReportToZello = {
                                                val report = IntentHelpers.buildShiftReport(stationStatuses, radioLogs)
                                                if (!ZelloHelpers.shareTextToZello(context, report)) {
                                                    showMessage(context.getString(R.string.error_open_app))
                                                }
                                            },
                                            onFeedback = ::showMessage,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        pendingCallService?.let { service ->
            EmergencyCallDialog(
                service = service,
                onDismiss = { pendingCallService = null },
                onConfirmCall = { number ->
                    pendingCallService = null
                    if (!IntentHelpers.dialEmergency(context, number)) {
                        showMessage(context.getString(R.string.error_open_app))
                    }
                },
            )
        }

        if (showThemeDialog) {
            ThemeSelectorDialog(
                currentMode = themeMode,
                isNightHour = isNightHour,
                onSelectMode = { mode ->
                    viewModel.setThemeMode(mode)
                    showMessage("Tema cambiado a ${mode.label}.")
                },
                onDismiss = { showThemeDialog = false },
            )
        }
    }
}
