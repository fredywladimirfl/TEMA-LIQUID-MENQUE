package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.format.DateUtils
import com.example.data.local.RadioCodeLogEntity
import com.example.model.EmergencyContact
import com.example.model.FIRE_STATIONS
import com.example.model.LocationFix
import com.example.model.StationStatus
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object IntentHelpers {
    fun buildGoogleMapsUrl(fix: LocationFix): String {
        val lat = String.format(Locale.US, "%.6f", fix.latitude)
        val lng = String.format(Locale.US, "%.6f", fix.longitude)
        return "https://maps.google.com/?q=$lat,$lng"
    }

    fun buildSosMessage(fix: LocationFix?): String = if (fix != null) {
        val acc = kotlin.math.round(fix.accuracyMeters).toInt()
        val ageSuffix = if (fix.isLastKnownCache) " [última conocida]" else ""
        "SOS EMERGENCIA — Necesito ayuda urgente.\n" +
            "Ubicación$ageSuffix (±$acc m):\n" +
            buildGoogleMapsUrl(fix)
    } else {
        "SOS EMERGENCIA — Necesito ayuda urgente. Aún no tengo señal GPS; por favor contáctame de inmediato."
    }

    fun formatCoordinates(fix: LocationFix?): String = if (fix != null) {
        val lat = String.format(Locale.US, "%.6f", fix.latitude)
        val lng = String.format(Locale.US, "%.6f", fix.longitude)
        val acc = kotlin.math.round(fix.accuracyMeters).toInt()
        "$lat, $lng (±$acc m)"
    } else {
        "Sin ubicación GPS todavía"
    }

    fun formatShortCoords(fix: LocationFix): String {
        val lat = String.format(Locale.US, "%.6f", fix.latitude)
        val lng = String.format(Locale.US, "%.6f", fix.longitude)
        return "$lat, $lng"
    }

    fun buildShiftReport(
        stationStatuses: Map<String, StationStatus>,
        radioLogs: List<RadioCodeLogEntity>,
    ): String {
        val timestamp = TimeFormatters.formatShortDateTime(System.currentTimeMillis())
        val sb = StringBuilder()
        sb.appendLine("📋 Resumen de turno — Menque SOS ($timestamp)")
        sb.appendLine()
        sb.appendLine("🚒 Estado de cuarteles:")
        FIRE_STATIONS.forEach { station ->
            val st = stationStatuses[station.id] ?: StationStatus.OPERATIVO
            sb.appendLine("• ${station.name}: ${st.label}")
        }
        if (radioLogs.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("📻 Últimas claves registradas:")
            radioLogs.take(5).forEach { log ->
                val time = TimeFormatters.formatShortDateTime(log.createdAtMillis)
                val desc = log.description.ifEmpty { "Sin descripción" }
                val addr = log.address.ifEmpty { "Sin dirección" }
                sb.appendLine("• ${log.code} | $desc | $addr ($time)")
            }
        }
        return sb.toString().trim()
    }

    fun dialEmergency(context: Context, number: String): Boolean = launchSafe(
        context,
        Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")),
    )

    fun openWhatsAppSos(
        context: Context,
        message: String,
        contact: EmergencyContact? = null,
    ): Boolean {
        val encoded = URLEncoder.encode(message, StandardCharsets.UTF_8.name())
        val phone = contact?.takeIf { it.isConfigured }?.digitsOnly.orEmpty()
        val url = if (phone.isNotEmpty()) {
            "https://wa.me/$phone?text=$encoded"
        } else {
            "https://wa.me/?text=$encoded"
        }
        return launchSafe(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    fun buildSmsRecipientsUri(contacts: List<EmergencyContact>): String {
        val numbers = contacts
            .filter { it.isConfigured }
            .map { it.digitsOnly }
            .distinct()
        return "smsto:${numbers.joinToString(";")}"
    }

    fun openSmsSos(
        context: Context,
        message: String,
        contacts: List<EmergencyContact>,
    ): Boolean {
        val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse(buildSmsRecipientsUri(contacts))).apply {
            putExtra("sms_body", message)
        }
        return launchSafe(context, smsIntent)
    }

    fun openSmsSos(
        context: Context,
        message: String,
        contact: EmergencyContact? = null,
    ): Boolean = openSmsSos(context, message, listOfNotNull(contact))

    fun shareText(context: Context, title: String, text: String): Boolean {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, title)
        return launchSafe(context, chooser)
    }

    fun openMaps(context: Context, fix: LocationFix): Boolean {
        val lat = String.format(Locale.US, "%.6f", fix.latitude)
        val lng = String.format(Locale.US, "%.6f", fix.longitude)
        val geo = Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lng?q=$lat,$lng(Ubicación+SOS)"))
        return launchSafe(context, geo) || launchSafe(
            context,
            Intent(Intent.ACTION_VIEW, Uri.parse("https://maps.google.com/?q=$lat,$lng")),
        )
    }

    fun openUrl(context: Context, url: String): Boolean = launchSafe(
        context,
        Intent(Intent.ACTION_VIEW, Uri.parse(url)),
    )

    fun searchWeb(context: Context, query: String): Boolean {
        val trimmed = query.trim()
        val url = if (trimmed.isEmpty()) {
            "https://www.google.com/"
        } else {
            val encoded = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.name())
            "https://www.google.com/search?q=$encoded"
        }
        return openUrl(context, url)
    }

    fun copyToClipboard(context: Context, label: String, text: String): Boolean = runCatching {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        true
    }.getOrDefault(false)

    fun openAppSettings(context: Context): Boolean = launchSafe(
        context,
        Intent(
            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ),
    )

    fun openLocationSettings(context: Context): Boolean = launchSafe(
        context,
        Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS),
    )

    private fun launchSafe(context: Context, intent: Intent): Boolean = runCatching {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    }.getOrDefault(false)
}

object TimeFormatters {
    private val chileLocale = Locale("es", "CL")
    val chileTimeZone: java.util.TimeZone = java.util.TimeZone.getTimeZone("America/Santiago")

    private fun formatWithChileTz(pattern: String, millis: Long): String {
        val sdf = SimpleDateFormat(pattern, chileLocale)
        sdf.timeZone = chileTimeZone
        return sdf.format(Date(millis))
    }

    fun currentChileHour(millis: Long = System.currentTimeMillis()): Int {
        val cal = java.util.Calendar.getInstance(chileTimeZone)
        cal.timeInMillis = millis
        return cal.get(java.util.Calendar.HOUR_OF_DAY)
    }

    fun formatChileUtcOffset(millis: Long = System.currentTimeMillis()): String {
        val hours = chileTimeZone.getOffset(millis) / (60 * 60 * 1000)
        return if (hours >= 0) "UTC+$hours" else "UTC$hours"
    }

    fun formatClockHm(millis: Long): String = formatWithChileTz("HH:mm", millis)

    fun formatClockSec(millis: Long): String = formatWithChileTz("ss", millis)

    fun formatFullDate(millis: Long): String {
        val raw = formatWithChileTz("EEEE d 'de' MMMM 'de' yyyy", millis)
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(chileLocale) else it.toString() }
    }

    fun formatShortDateTime(millis: Long): String = formatWithChileTz("d MMM, HH:mm", millis)

    fun formatRelativeTime(millis: Long): String =
        DateUtils.getRelativeTimeSpanString(
            millis,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS,
            DateUtils.FORMAT_ABBREV_RELATIVE,
        ).toString()

    fun formatTimeHms(millis: Long): String = formatWithChileTz("HH:mm:ss", millis)
}
