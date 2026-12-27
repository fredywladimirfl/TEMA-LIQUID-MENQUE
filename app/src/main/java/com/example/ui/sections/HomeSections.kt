package com.example.ui.sections

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GpsOff
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hardware.GpsState
import com.example.model.EMERGENCY_SERVICES
import com.example.model.EmergencyContact
import com.example.model.EmergencyService
import com.example.model.LocationFix
import com.example.model.QUICK_ACCESS_ITEMS
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassSoftBox
import com.example.ui.components.NeonButtonContentColor
import com.example.ui.components.emergencyIconFor
import com.example.ui.components.neonGradientBrush
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.EmergencyRedDark
import com.example.ui.theme.LocalLiquidPalette
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WhatsAppGreen
import com.example.util.IntentHelpers
import com.example.util.TimeFormatters
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SearchBarCard(
    onSearch: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = CircleShape,
        contentPadding = 6.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("search_input"),
                decorationBox = { innerTextField ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Buscar en la web…",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        innerTextField()
                    }
                },
            )
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .background(neonGradientBrush())
                    .testTag("search_button"),
                contentAlignment = Alignment.Center,
            ) {
                Button(
                    onClick = { onSearch(query) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = NeonButtonContentColor,
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Buscar", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun QuickAccessGrid(
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Accesos rápidos",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        val rows = remember { QUICK_ACCESS_ITEMS.chunked(3) }
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowItems.forEach { item ->
                    GlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_access_${item.id}"),
                        shape = RoundedCornerShape(22.dp),
                        contentPadding = 12.dp,
                        onClick = { onOpenUrl(item.url) },
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .background(item.accentColor.copy(alpha = 0.16f), RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = quickAccessIcon(item.id),
                                    contentDescription = item.label,
                                    tint = item.accentColor,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun quickAccessIcon(id: String): ImageVector = when (id) {
    "whatsapp" -> Icons.AutoMirrored.Filled.Chat
    "youtube" -> Icons.Filled.PlayCircle
    "instagram" -> Icons.Filled.Share
    "facebook" -> Icons.Filled.Public
    "google" -> Icons.Filled.Search
    else -> Icons.Filled.Map
}

@Composable
fun EmergencyDialGridCard(
    onSelectService: (EmergencyService) -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = null,
                    tint = EmergencyRed,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = "EMERGENCIAS",
                    style = MaterialTheme.typography.titleLarge,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            EMERGENCY_SERVICES.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    pair.forEach { service ->
                        val accent = Color(service.accentHex)
                        val tint = Color(service.tintHex)
                        GlassSoftBox(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("emergency_tile_${service.number}"),
                            shape = RoundedCornerShape(22.dp),
                            borderColor = accent.copy(alpha = 0.45f),
                            tintColor = tint,
                            contentPadding = 14.dp,
                            onClick = { onSelectService(service) },
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .background(tint, RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = emergencyIconFor(service.number),
                                        contentDescription = service.name,
                                        tint = accent,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                                Text(
                                    text = service.number,
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 26.sp,
                                    color = accent,
                                )
                                Text(
                                    text = service.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "Al tocar un número te pediremos confirmación antes de abrir el marcador.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun EmergencyContactsCard(
    contacts: List<EmergencyContact>,
    onAddContact: (name: String, phone: String) -> Unit,
    onRemoveContact: (Long) -> Unit,
    onSetPrimary: (Long) -> Unit,
    onCallContact: (String) -> Unit,
    onWhatsAppContact: (EmergencyContact) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLiquidPalette.current
    var nameDraft by remember { mutableStateOf("") }
    var phoneDraft by remember { mutableStateOf("") }
    val validPhone = phoneDraft.filter { it.isDigit() }.length >= 7

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Filled.ContactPhone, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                Text(
                    text = "Contactos SOS de confianza",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${contacts.size}",
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = "El SMS SOS se envía a todos tus contactos con enlace directo a Google Maps. WhatsApp usa el contacto principal (estrella).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Existing contacts list
            if (contacts.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    contacts.forEach { contact ->
                        GlassSoftBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sos_contact_row_${contact.id}"),
                            shape = RoundedCornerShape(18.dp),
                            borderColor = if (contact.isPrimary) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f) else palette.softBorder,
                            tintColor = if (contact.isPrimary) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else null,
                            contentPadding = 10.dp,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                IconButton(
                                    onClick = { onSetPrimary(contact.id) },
                                    modifier = Modifier.testTag("sos_primary_button_${contact.id}"),
                                ) {
                                    Icon(
                                        imageVector = if (contact.isPrimary) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                        contentDescription = if (contact.isPrimary) "Contacto principal" else "Marcar como principal",
                                        tint = if (contact.isPrimary) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = contact.name.ifBlank { "Contacto SOS" },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (contact.isPrimary) "${contact.phone} · Principal" else contact.phone,
                                        fontFamily = MonoFontFamily,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                                IconButton(
                                    onClick = { onWhatsAppContact(contact) },
                                    modifier = Modifier.testTag("sos_whatsapp_contact_${contact.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Chat,
                                        contentDescription = "Enviar SOS por WhatsApp",
                                        tint = WhatsAppGreen,
                                    )
                                }
                                IconButton(
                                    onClick = { onCallContact(contact.digitsOnly) },
                                    modifier = Modifier.testTag("sos_call_contact_${contact.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Call,
                                        contentDescription = "Llamar contacto",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveContact(contact.id) },
                                    modifier = Modifier.testTag("sos_delete_contact_${contact.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Eliminar contacto",
                                        tint = EmergencyRed.copy(alpha = 0.85f),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Add new contact form
            OutlinedTextField(
                value = nameDraft,
                onValueChange = { if (it.length <= 60) nameDraft = it },
                placeholder = { Text("Nombre (ej.: Familia, Central 6ta)", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = palette.softBorder,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f),
                    cursorColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sos_contact_name_input"),
            )

            OutlinedTextField(
                value = phoneDraft,
                onValueChange = { if (it.length <= 24) phoneDraft = it },
                placeholder = { Text("Teléfono con código (ej.: 56912345678)", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = palette.softBorder,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f),
                    cursorColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sos_contact_phone_input"),
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .background(
                        if (validPhone) neonGradientBrush()
                        else Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f),
                            ),
                        ),
                    ),
            ) {
                Button(
                    onClick = {
                        onAddContact(nameDraft, phoneDraft)
                        nameDraft = ""
                        phoneDraft = ""
                    },
                    enabled = validPhone,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = if (validPhone) NeonButtonContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledContainerColor = Color.Transparent,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("add_sos_contact_button"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Agregar contacto SOS", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun EmergencyDirectoryCard(
    onSelectService: (EmergencyService) -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Call,
                    contentDescription = null,
                    tint = EmergencyRed,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "Directorio de emergencias",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            EMERGENCY_SERVICES.forEach { service ->
                val accent = Color(service.accentHex)
                val tint = Color(service.tintHex)
                GlassSoftBox(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = 12.dp,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(tint, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = emergencyIconFor(service.number),
                                contentDescription = service.name,
                                tint = accent,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${service.number} · ${service.name}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = service.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(
                            onClick = { onSelectService(service) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = Color(0xFF1A0505),
                            ),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("directory_call_${service.number}"),
                        ) {
                            Text("Llamar", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SosAndGpsCard(
    gpsState: GpsState,
    effectiveFix: LocationFix?,
    contacts: List<EmergencyContact>,
    hasLocationPermission: Boolean,
    hasFineLocationPermission: Boolean,
    isSystemLocationEnabled: Boolean,
    isAcquiringSosFix: Boolean,
    onRequestLocationPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onToggleGps: () -> Unit,
    onTriggerWhatsApp: (LocationFix?) -> Unit,
    onTriggerSms: (LocationFix?) -> Unit,
    onCopyCoords: (String) -> Unit,
    onOpenMaps: (LocationFix) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val holdProgress = remember { Animatable(0f) }
    var sosTriggered by remember { mutableStateOf(false) }

    val latestFix by rememberUpdatedState(effectiveFix)
    val coordsSummary = IntentHelpers.formatCoordinates(effectiveFix)
    val primaryContact = contacts.firstOrNull { it.isPrimary } ?: contacts.firstOrNull()
    val validCount = contacts.count { it.isConfigured }

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = EmergencyRed,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Botón SOS",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                if (primaryContact != null && validCount > 0) {
                    val smsLabel = if (validCount == 1) "1 contacto" else "$validCount contactos"
                    Text(
                        text = "WhatsApp → ${primaryContact.name.ifBlank { primaryContact.phone }} · SMS → $smsLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(152.dp)
                        .testTag("sos_hold_button")
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    sosTriggered = false
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val job = scope.launch {
                                        holdProgress.snapTo(0f)
                                        holdProgress.animateTo(
                                            targetValue = 1f,
                                            animationSpec = tween(durationMillis = 2000, easing = LinearEasing),
                                        )
                                        if (holdProgress.value >= 0.99f) {
                                            sosTriggered = true
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onTriggerWhatsApp(latestFix)
                                        }
                                    }
                                    val released = tryAwaitRelease()
                                    if (released || !sosTriggered) {
                                        job.cancel()
                                        if (!sosTriggered) {
                                            scope.launch { holdProgress.animateTo(0f, tween(180)) }
                                        }
                                    }
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 10.dp.toPx()
                        drawCircle(
                            color = EmergencyRed.copy(alpha = 0.25f),
                            radius = size.minDimension / 2f - strokePx / 2f,
                            style = Stroke(width = strokePx),
                        )
                        if (holdProgress.value > 0f) {
                            drawArc(
                                color = Color.White,
                                startAngle = -90f,
                                sweepAngle = 360f * holdProgress.value,
                                useCenter = false,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round),
                            )
                        }
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFFF8A8A), Color(0xFFE01F1F), EmergencyRedDark),
                                radius = size.minDimension * 0.5f,
                            ),
                            radius = size.minDimension / 2f - strokePx - 4.dp.toPx(),
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "SOS",
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 30.sp,
                            letterSpacing = 3.sp,
                            color = Color.White,
                        )
                        if (holdProgress.value > 0.02f && !sosTriggered) {
                            Text(
                                text = "${(holdProgress.value * 100).roundToInt()}%",
                                fontFamily = MonoFontFamily,
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.9f),
                            )
                        }
                    }
                }

                Text(
                    text = when {
                        isAcquiringSosFix -> "Obteniendo tu ubicación exacta en tiempo real para Google Maps…"
                        sosTriggered && hasLocationPermission -> "Alerta SOS abierta con enlace de Google Maps."
                        sosTriggered -> "Alerta SOS enviada sin GPS en vivo."
                        holdProgress.value > 0.02f -> "Mantén presionado… ${(holdProgress.value * 100).roundToInt()}%"
                        !hasLocationPermission -> "Mantén 2s: pediremos permiso de ubicación para adjuntar Google Maps."
                        else -> "Mantén presionado 2 segundos para enviar tu ubicación por WhatsApp."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isAcquiringSosFix) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                if (isAcquiringSosFix) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("sos_acquiring_gps_row"),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Buscando señal GPS para el enlace…",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                // Real-time location permission banner for SOS + Google Maps link
                if (!hasLocationPermission) {
                    GlassSoftBox(
                        shape = RoundedCornerShape(18.dp),
                        borderColor = WarningAmber.copy(alpha = 0.6f),
                        tintColor = WarningAmber.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sos_location_permission_banner"),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOff,
                                    contentDescription = null,
                                    tint = WarningAmber,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = "Activa la ubicación para incluir tu enlace exacto de Google Maps en el SOS.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = onRequestLocationPermission,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = WarningAmber,
                                        contentColor = Color(0xFF1A1200),
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("sos_request_location_button"),
                                ) {
                                    Icon(Icons.Filled.GpsFixed, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Permitir GPS", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                }
                                GlassSoftBox(
                                    shape = CircleShape,
                                    onClick = onOpenAppSettings,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("sos_location_settings_button"),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .padding(horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(Icons.Filled.Settings, contentDescription = "Abrir ajustes de la app", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                                        Text("Ajustes", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }
                    }
                } else if (!isSystemLocationEnabled) {
                    GlassSoftBox(
                        shape = RoundedCornerShape(18.dp),
                        borderColor = WarningAmber.copy(alpha = 0.6f),
                        tintColor = WarningAmber.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.GpsOff, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(20.dp))
                            Text(
                                text = "El GPS del sistema está desactivado.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            GlassSoftBox(
                                shape = CircleShape,
                                onClick = onOpenLocationSettings,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(
                                    text = "Activar",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = WarningAmber,
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                )
                            }
                        }
                    }
                } else if (!hasFineLocationPermission) {
                    GlassSoftBox(
                        shape = RoundedCornerShape(18.dp),
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                        tintColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.GpsFixed, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Solo ubicación aproximada. Activa 'Precisa' para Maps exacto.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            GlassSoftBox(
                                shape = CircleShape,
                                onClick = onRequestLocationPermission,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(
                                    text = "Precisa",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                )
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Button(
                        onClick = { onTriggerWhatsApp(latestFix) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("sos_whatsapp_button"),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppGreen,
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("WhatsApp", style = MaterialTheme.typography.labelLarge)
                    }

                    GlassSoftBox(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("sos_sms_button"),
                        shape = CircleShape,
                        onClick = { onTriggerSms(latestFix) },
                    ) {
                        Row(
                            modifier = Modifier.align(Alignment.Center),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Message,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "SMS SOS",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Navigation,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Ubicación GPS en vivo",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GlassSoftBox(modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("Latitud", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = effectiveFix?.let { String.format(Locale.US, "%.6f", it.latitude) } ?: "—",
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    GlassSoftBox(modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("Longitud", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = effectiveFix?.let { String.format(Locale.US, "%.6f", it.longitude) } ?: "—",
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                val gpsMeta = when {
                    effectiveFix?.isLastKnownCache == true ->
                        "Última ubicación guardada (${TimeFormatters.formatRelativeTime(effectiveFix.timestampMillis)}) · ${gpsState.statusMessage}"
                    effectiveFix != null ->
                        "Precisión ±${effectiveFix.accuracyMeters.roundToInt()} m · ${gpsState.statusMessage}"
                    else -> gpsState.statusMessage
                }
                Text(
                    text = gpsMeta,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (effectiveFix?.isLastKnownCache == true) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .background(
                                if (gpsState.active) Brush.horizontalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    ),
                                )
                                else neonGradientBrush(),
                            ),
                    ) {
                        Button(
                            onClick = onToggleGps,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = if (gpsState.active) MaterialTheme.colorScheme.onSurface else NeonButtonContentColor,
                            ),
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("gps_toggle_button"),
                        ) {
                            Icon(
                                imageVector = if (gpsState.active) Icons.Filled.GpsOff else Icons.Filled.GpsFixed,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (gpsState.active) "Apagar GPS" else "Activar GPS",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                            )
                        }
                    }

                    GlassSoftBox(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("copy_coords_button"),
                        shape = CircleShape,
                        onClick = { onCopyCoords(coordsSummary) },
                    ) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copiar ubicación", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text("Copiar", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }

                effectiveFix?.let { fix ->
                    val mapsUrl = IntentHelpers.buildGoogleMapsUrl(fix)
                    Text(
                        text = mapsUrl,
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    GlassSoftBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_maps_button"),
                        shape = CircleShape,
                        onClick = { onOpenMaps(fix) },
                    ) {
                        Row(
                            modifier = Modifier.align(Alignment.Center),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Filled.Map, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                            Text("Ver ubicación en Maps", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}
