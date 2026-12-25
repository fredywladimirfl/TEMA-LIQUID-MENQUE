package com.example.ui.sections

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sos
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.ZelloAlertEntity
import com.example.hardware.ZelloWorkState
import com.example.hardware.ZelloWorkStatus
import com.example.model.LocationFix
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassSoftBox
import com.example.ui.components.NeonButtonContentColor
import com.example.ui.components.neonGradientBrush
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.LocalLiquidPalette
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WarningAmber
import com.example.util.IntentHelpers
import com.example.util.TimeFormatters
import com.example.util.ZelloHelpers

@Composable
fun ZelloIntegrationCard(
    alerts: List<ZelloAlertEntity>,
    filterKeywords: String,
    workConfig: Triple<String, String, String>,
    workState: ZelloWorkState,
    currentFix: LocationFix?,
    onSaveFilterKeywords: (String) -> Unit,
    onClearAlerts: () -> Unit,
    onConnectWork: (network: String, channel: String, username: String, passwordOrToken: String, useAuthToken: Boolean) -> Unit,
    onDisconnectWork: () -> Unit,
    onSendWorkMessage: (String) -> Boolean,
    onShareReportToZello: () -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val palette = LocalLiquidPalette.current

    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = App Gratis, 1 = Zello Work
    var listenerEnabled by remember { mutableStateOf(ZelloHelpers.isNotificationListenerEnabled(context)) }
    var zelloInstalled by remember { mutableStateOf(ZelloHelpers.isZelloInstalled(context)) }

    // Re-check Notification Listener permission when user returns from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                listenerEnabled = ZelloHelpers.isNotificationListenerEnabled(context)
                zelloInstalled = ZelloHelpers.isZelloInstalled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Card header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Radio,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Integración Zello",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "App gratis (notificaciones + PTT) y Zello Work (WebSocket)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Segmented mode switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ZelloModeChip(
                    label = "Zello App",
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("zello_mode_free"),
                )
                ZelloModeChip(
                    label = "Zello Work",
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("zello_mode_work"),
                )
            }

            if (selectedTab == 0) {
                ZelloFreePanel(
                    listenerEnabled = listenerEnabled,
                    zelloInstalled = zelloInstalled,
                    filterKeywords = filterKeywords,
                    onOpenSettings = {
                        if (!ZelloHelpers.openNotificationListenerSettings(context)) {
                            onFeedback("No se pudo abrir Ajustes de notificaciones.")
                        }
                    },
                    onOpenZello = {
                        if (!ZelloHelpers.openZelloApp(context)) {
                            onFeedback("No se pudo abrir Zello.")
                        }
                    },
                    onShareReportToZello = onShareReportToZello,
                    onSaveFilter = { csv ->
                        onSaveFilterKeywords(csv)
                        onFeedback("Filtro de palabras Zello guardado.")
                    },
                    onFeedback = onFeedback,
                )
            } else {
                ZelloWorkPanel(
                    workConfig = workConfig,
                    workState = workState,
                    currentFix = currentFix,
                    onConnect = onConnectWork,
                    onDisconnect = onDisconnectWork,
                    onSendMessage = onSendWorkMessage,
                    onFeedback = onFeedback,
                )
            }

            HorizontalDivider(color = palette.softBorder)

            // Recent Zello alerts feed
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = null,
                    tint = if (alerts.any { it.isUrgent }) EmergencyRed else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Alertas Zello (${alerts.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (alerts.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            onClearAlerts()
                            onFeedback("Historial de alertas Zello limpiado.")
                        },
                        modifier = Modifier.testTag("zello_clear_alerts"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Limpiar alertas Zello",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            if (alerts.isEmpty()) {
                GlassSoftBox(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Sin mensajes recibidos aún. Activa el acceso a notificaciones para Zello App o conéctate a tu canal de Zello Work.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    alerts.take(8).forEach { alert ->
                        ZelloAlertRow(alert = alert)
                    }
                }
            }
        }
    }
}

@Composable
private fun ZelloFreePanel(
    listenerEnabled: Boolean,
    zelloInstalled: Boolean,
    filterKeywords: String,
    onOpenSettings: () -> Unit,
    onOpenZello: () -> Unit,
    onShareReportToZello: () -> Unit,
    onSaveFilter: (String) -> Unit,
    onFeedback: (String) -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val palette = LocalLiquidPalette.current
    var filterDraft by rememberSaveable { mutableStateOf(filterKeywords) }
    var pttPressed by remember { mutableStateOf(false) }

    LaunchedEffect(filterKeywords) {
        if (filterDraft.isEmpty() && filterKeywords.isNotEmpty()) {
            filterDraft = filterKeywords
        }
    }

    val statusColor = if (listenerEnabled) MaterialTheme.colorScheme.primary else WarningAmber

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Listener + installation status
        GlassSoftBox(
            borderColor = statusColor.copy(alpha = 0.45f),
            tintColor = statusColor.copy(alpha = 0.12f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = if (listenerEnabled) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (listenerEnabled) "Escucha de notificaciones activa" else "Acceso a notificaciones pendiente",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                    )
                    Text(
                        text = if (zelloInstalled) "Zello instalado (com.loudtalks)." else "Zello no detectado; 'Abrir' irá a Play Store.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Open settings button
        GlassSoftBox(
            shape = RoundedCornerShape(16.dp),
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
            onClick = onOpenSettings,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("zello_open_settings"),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (listenerEnabled) "Revisar permiso de notificaciones" else "Activar acceso a notificaciones",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        // Open Zello + Share Report row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GlassSoftBox(
                shape = RoundedCornerShape(16.dp),
                onClick = onOpenZello,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("zello_open_app"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.OpenInNew,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (zelloInstalled) "Abrir Zello" else "Instalar",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
            }
            GlassSoftBox(
                shape = RoundedCornerShape(16.dp),
                onClick = onShareReportToZello,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("zello_share_report"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Enviar turno",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
            }
        }

        // Hold-to-talk PTT broadcast button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    if (pttPressed) EmergencyRed
                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                )
                .border(
                    width = 1.dp,
                    color = if (pttPressed) EmergencyRed else MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(18.dp),
                )
                .pointerInput(zelloInstalled) {
                    detectTapGestures(
                        onPress = {
                            if (!zelloInstalled) {
                                onFeedback("Instala Zello primero para usar el botón PTT.")
                                return@detectTapGestures
                            }
                            pttPressed = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            ZelloHelpers.sendPttDown(context)
                            try {
                                tryAwaitRelease()
                            } finally {
                                ZelloHelpers.sendPttUp(context)
                                pttPressed = false
                            }
                        },
                    )
                }
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("zello_ptt_button"),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Mic,
                    contentDescription = "Mantener presionado para transmitir en Zello",
                    tint = if (pttPressed) Color.White else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = if (pttPressed) "TRANSMITIENDO PTT…" else "Mantén presionado para PTT (Zello)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (pttPressed) Color.White else MaterialTheme.colorScheme.primary,
                )
            }
        }

        // Keyword filter input
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = filterDraft,
                onValueChange = { filterDraft = it },
                label = { Text("Filtro opcional (coma)") },
                placeholder = { Text("ej.: 6ta, Menque, 10-0") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = palette.softBorder,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier.weight(1f),
            )
            GlassSoftBox(
                shape = RoundedCornerShape(14.dp),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                onClick = { onSaveFilter(filterDraft) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("zello_save_filter"),
            ) {
                Text(
                    text = "Guardar",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun ZelloWorkPanel(
    workConfig: Triple<String, String, String>,
    workState: ZelloWorkState,
    currentFix: LocationFix?,
    onConnect: (network: String, channel: String, username: String, passwordOrToken: String, useAuthToken: Boolean) -> Unit,
    onDisconnect: () -> Unit,
    onSendMessage: (String) -> Boolean,
    onFeedback: (String) -> Unit,
) {
    val palette = LocalLiquidPalette.current
    var network by rememberSaveable { mutableStateOf(workConfig.first) }
    var channel by rememberSaveable { mutableStateOf(workConfig.second) }
    var username by rememberSaveable { mutableStateOf(workConfig.third) }
    // Password/token stays strictly in ephemeral UI memory — never persisted to Room or disk
    var secretInput by remember { mutableStateOf("") }
    var useAuthToken by rememberSaveable { mutableStateOf(false) }
    var draftMessage by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(workConfig) {
        if (network.isEmpty() && workConfig.first.isNotEmpty()) network = workConfig.first
        if (channel.isEmpty() && workConfig.second.isNotEmpty()) channel = workConfig.second
        if (username.isEmpty() && workConfig.third.isNotEmpty()) username = workConfig.third
    }

    val statusColor = when (workState.status) {
        ZelloWorkStatus.CONNECTED -> MaterialTheme.colorScheme.primary
        ZelloWorkStatus.CONNECTING -> WarningAmber
        ZelloWorkStatus.ERROR -> EmergencyRed
        ZelloWorkStatus.DISCONNECTED -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = palette.softBorder,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Live status bar
        GlassSoftBox(
            borderColor = statusColor.copy(alpha = 0.45f),
            tintColor = statusColor.copy(alpha = 0.12f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(statusColor),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = buildString {
                            append(workState.status.label)
                            if (workState.status == ZelloWorkStatus.CONNECTED && workState.onlineUsers > 0) {
                                append(" · ${workState.onlineUsers} en línea")
                            }
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                    )
                    Text(
                        text = workState.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (workState.status != ZelloWorkStatus.CONNECTED) {
            OutlinedTextField(
                value = network,
                onValueChange = { network = it },
                label = { Text("Red Zello Work o URL wss://") },
                placeholder = { Text("ej.: bomberostome") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = channel,
                onValueChange = { channel = it },
                label = { Text("Canal") },
                placeholder = { Text("ej.: Despacho Sexta Cía") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Usar token JWT en lugar de usuario/clave",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = useAuthToken,
                    onCheckedChange = { useAuthToken = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = NeonButtonContentColor,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                    ),
                )
            }
            if (!useAuthToken) {
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Usuario") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            OutlinedTextField(
                value = secretInput,
                onValueChange = { secretInput = it },
                label = { Text(if (useAuthToken) "Token JWT (solo en memoria)" else "Contraseña (solo en memoria)") },
                singleLine = true,
                visualTransformation = if (useAuthToken) VisualTransformation.None else PasswordVisualTransformation(),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = "Por seguridad, la contraseña o token no se guarda en el teléfono.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Connect / Disconnect CTA
        val isConnectedOrConnecting =
            workState.status == ZelloWorkStatus.CONNECTED || workState.status == ZelloWorkStatus.CONNECTING

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (isConnectedOrConnecting) EmergencyRed.copy(alpha = 0.18f)
                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                )
                .border(
                    width = 1.dp,
                    color = (if (isConnectedOrConnecting) EmergencyRed else MaterialTheme.colorScheme.primary).copy(alpha = 0.55f),
                    shape = RoundedCornerShape(16.dp),
                )
                .clickable {
                    if (isConnectedOrConnecting) {
                        onDisconnect()
                    } else {
                        if (network.isBlank() || channel.isBlank()) {
                            onFeedback("Completa la red Zello Work y el canal.")
                        } else {
                            onConnect(network, channel, username, secretInput, useAuthToken)
                        }
                    }
                }
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("zello_work_connect"),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = if (isConnectedOrConnecting) Icons.Filled.LinkOff else Icons.Filled.Link,
                    contentDescription = null,
                    tint = if (isConnectedOrConnecting) EmergencyRed else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (isConnectedOrConnecting) "Desconectar" else "Conectar canal",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isConnectedOrConnecting) EmergencyRed else MaterialTheme.colorScheme.primary,
                )
            }
        }

        if (workState.status == ZelloWorkStatus.CONNECTED) {
            GlassSoftBox(
                shape = RoundedCornerShape(16.dp),
                borderColor = EmergencyRed.copy(alpha = 0.55f),
                tintColor = EmergencyRed.copy(alpha = 0.16f),
                onClick = {
                    val sent = onSendMessage(IntentHelpers.buildSosMessage(currentFix))
                    onFeedback(
                        if (sent) "SOS con ubicación enviado al canal Zello Work."
                        else "No se pudo enviar el SOS al canal.",
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("zello_work_send_sos"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Sos,
                        contentDescription = null,
                        tint = EmergencyRed,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Enviar SOS + Maps al canal",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = EmergencyRed,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = draftMessage,
                    onValueChange = { draftMessage = it },
                    label = { Text("Mensaje al canal") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = {
                        val trimmed = draftMessage.trim()
                        if (trimmed.isEmpty()) return@IconButton
                        if (onSendMessage(trimmed)) {
                            draftMessage = ""
                            onFeedback("Mensaje enviado al canal.")
                        } else {
                            onFeedback("No se pudo enviar el mensaje.")
                        }
                    },
                    modifier = Modifier.testTag("zello_work_send_text"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Enviar mensaje a Zello Work",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun ZelloModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLiquidPalette.current
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (selected) Modifier.background(neonGradientBrush())
                else Modifier
                    .background(palette.softBrush)
                    .border(1.dp, palette.softBorder, RoundedCornerShape(16.dp)),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) NeonButtonContentColor else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun ZelloAlertRow(alert: ZelloAlertEntity) {
    val accent = if (alert.isUrgent) EmergencyRed else MaterialTheme.colorScheme.primary
    val sourceBadge = if (alert.source == "WORK_WS") "WORK" else "APP"

    GlassSoftBox(
        shape = RoundedCornerShape(16.dp),
        borderColor = accent.copy(alpha = if (alert.isUrgent) 0.55f else 0.25f),
        tintColor = if (alert.isUrgent) EmergencyRed.copy(alpha = 0.12f) else null,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accent.copy(alpha = 0.18f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = if (alert.isUrgent) "$sourceBadge · URGENTE" else sourceBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                    )
                }
                Text(
                    text = "${alert.sender} · ${alert.channel}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = TimeFormatters.formatRelativeTime(alert.createdAtMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = alert.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
