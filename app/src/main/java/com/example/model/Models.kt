package com.example.model

import androidx.compose.ui.graphics.Color
import com.squareup.moshi.JsonClass
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class CityOption(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
)

val CHILE_CITIES = listOf(
    CityOption("tome", "Tomé", -36.6177, -72.9559),
    CityOption("dichato", "Dichato", -36.5489, -72.9317),
    CityOption("concepcion", "Concepción", -36.8201, -73.0444),
    CityOption("santiago", "Santiago", -33.4489, -70.6693),
)

data class EmergencyService(
    val number: String,
    val name: String,
    val description: String,
    val accentHex: Long,
    val tintHex: Long,
)

val EMERGENCY_SERVICES = listOf(
    EmergencyService(
        number = "132",
        name = "Bomberos",
        description = "Incendios, rescates y emergencias de bomberos.",
        accentHex = 0xFFFF5D5D,
        tintHex = 0x38FF3C3C,
    ),
    EmergencyService(
        number = "130",
        name = "CONAF",
        description = "Incendios forestales y emergencias en zonas rurales.",
        accentHex = 0xFF2BFF9A,
        tintHex = 0x2E2BFF9A,
    ),
    EmergencyService(
        number = "133",
        name = "Carabineros",
        description = "Emergencias policiales y seguridad pública.",
        accentHex = 0xFF22C8FF,
        tintHex = 0x3322C8FF,
    ),
    EmergencyService(
        number = "131",
        name = "SAMU",
        description = "Ambulancias y emergencias médicas.",
        accentHex = 0xFFFF7A7A,
        tintHex = 0x38FF3C3C,
    ),
)

data class FireStationInfo(
    val id: String,
    val name: String,
    val sector: String,
)

val FIRE_STATIONS = listOf(
    FireStationInfo("1ra", "1ra Compañía", "Centro Tomé"),
    FireStationInfo("2da", "2da Compañía", "Tomé"),
    FireStationInfo("4ta-bellavista", "4ta Bellavista", "Bellavista"),
    FireStationInfo("5ta-tome-alto", "5ta Tomé Alto", "Tomé Alto"),
    FireStationInfo("6ta-menque", "6ta Menque", "Menque"),
    FireStationInfo("7ma-dichato", "7ma Dichato", "Dichato"),
    FireStationInfo("8va-rafael", "8va Rafael", "Rafael"),
)

enum class StationStatus(val label: String, val color: Color) {
    OPERATIVO("Operativo", Color(0xFF2BFF9A)),
    EN_SERVICIO("En servicio", Color(0xFFFFD166)),
    FUERA_DE_SERVICIO("Fuera de servicio", Color(0xFFFF5D5D));

    fun next(): StationStatus = when (this) {
        OPERATIVO -> EN_SERVICIO
        EN_SERVICIO -> FUERA_DE_SERVICIO
        FUERA_DE_SERVICIO -> OPERATIVO
    }

    companion object {
        fun fromStored(value: String): StationStatus =
            entries.firstOrNull { it.name == value || it.label == value } ?: OPERATIVO
    }
}

data class RadioCodeInfo(
    val code: String,
    val hint: String,
)

val RADIO_CODES = listOf(
    RadioCodeInfo("10-0", "Incendio estructural"),
    RadioCodeInfo("10-1", "Incendio de vehículo"),
    RadioCodeInfo("10-2", "Incendio de pastizal / forestal"),
    RadioCodeInfo("10-3", "Rescate de emergencia"),
    RadioCodeInfo("10-4", "Accidente vehicular"),
    RadioCodeInfo("10-6", "Escape de gas / HazMat"),
    RadioCodeInfo("10-7", "Salvamento eléctrico / otros"),
    RadioCodeInfo("10-8", "Apoyo / servicio menor"),
    RadioCodeInfo("10-9", "Apoyo a otro cuerpo"),
    RadioCodeInfo("10-10", "Rebrote / incendio secundario"),
)

enum class WaveShape { SINE, TRIANGLE }

data class AmbientTrack(
    val id: String,
    val title: String,
    val detail: String,
    val frequenciesHz: List<Double>,
    val waveShape: WaveShape,
    val durationSec: Int = 60,
)

val AMBIENT_TRACKS = listOf(
    AmbientTrack("marea", "Marea de neón", "Ambiente · acorde mayor", listOf(261.63, 329.63, 392.0, 523.25), WaveShape.SINE, 60),
    AmbientTrack("corriente", "Corriente eléctrica", "Ambiente · pulso suave", listOf(220.0, 277.18, 329.63, 440.0), WaveShape.TRIANGLE, 60),
    AmbientTrack("gota", "Gota de cristal", "Ambiente · arpegio lento", listOf(293.66, 369.99, 440.0, 587.33), WaveShape.SINE, 60),
    AmbientTrack("abismo", "Abismo azul", "Ambiente · grave y cálido", listOf(174.61, 220.0, 261.63, 349.23), WaveShape.TRIANGLE, 60),
)

data class QuickAccessItem(
    val id: String,
    val label: String,
    val url: String,
    val accentColor: Color,
)

val QUICK_ACCESS_ITEMS = listOf(
    QuickAccessItem("whatsapp", "WhatsApp", "https://wa.me/", Color(0xFF2BFF9A)),
    QuickAccessItem("youtube", "YouTube", "https://www.youtube.com/", Color(0xFFFF5D73)),
    QuickAccessItem("instagram", "Instagram", "https://www.instagram.com/", Color(0xFFFF8AE2)),
    QuickAccessItem("facebook", "Facebook", "https://www.facebook.com/", Color(0xFF22C8FF)),
    QuickAccessItem("google", "Google", "https://www.google.com/", Color(0xFFFFD166)),
    QuickAccessItem("maps", "Maps", "https://maps.google.com/", Color(0xFF7CFFCB)),
)

@JsonClass(generateAdapter = true)
data class HourlyForecast(
    val label: String,
    val tempC: Int,
    val weatherCode: Int,
)

@JsonClass(generateAdapter = true)
data class WeatherSnapshot(
    val locationName: String,
    val tempC: Int,
    val conditionLabel: String,
    val weatherCode: Int,
    val windKmh: Int,
    val humidityPct: Int,
    val maxTempC: Int,
    val minTempC: Int,
    val hourly: List<HourlyForecast>,
    val updatedAtMillis: Long,
    val isFromCache: Boolean = false,
)

enum class FireRiskLevel(val label: String, val advice: String, val color: Color) {
    BAJO("Bajo", "Condiciones favorables; mantén precaución básica.", Color(0xFF2BFF9A)),
    MODERADO("Moderado", "Evita quemas y vigila restos de brasas o chispas.", Color(0xFF22C8FF)),
    ALTO("Alto", "Viento o sequedad elevados. Riesgo de propagación rápida.", Color(0xFFFFD166)),
    EXTREMO("Extremo", "Regla 30-30-30 crítica. Ante humo llama de inmediato al 130 o 132.", Color(0xFFFF5D5D)),
}

/**
 * Estimates wildfire weather risk using real Open-Meteo temperature, humidity, and wind speed
 * inspired by Chile/CONAF 30-30-30 operational thresholds.
 */
fun computeFireRisk(weather: WeatherSnapshot): FireRiskLevel {
    var score = 0
    when {
        weather.tempC >= 30 -> score += 3
        weather.tempC >= 24 -> score += 2
        weather.tempC >= 18 -> score += 1
    }
    when {
        weather.humidityPct <= 30 -> score += 3
        weather.humidityPct <= 45 -> score += 2
        weather.humidityPct <= 60 -> score += 1
    }
    when {
        weather.windKmh >= 30 -> score += 3
        weather.windKmh >= 20 -> score += 2
        weather.windKmh >= 12 -> score += 1
    }
    return when {
        score >= 7 -> FireRiskLevel.EXTREMO
        score >= 5 -> FireRiskLevel.ALTO
        score >= 3 -> FireRiskLevel.MODERADO
        else -> FireRiskLevel.BAJO
    }
}

data class EarthquakeEvent(
    val id: String,
    val magnitude: Double,
    val place: String,
    val depthKm: Double,
    val timeMillis: Long,
    val detailUrl: String?,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val distanceKm: Double? = null,
    val isFromCache: Boolean = false,
)

data class LocationFix(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val timestampMillis: Long,
    val isLastKnownCache: Boolean = false,
)

data class EmergencyContact(
    val id: Long = 0L,
    val name: String = "",
    val phone: String = "",
    val isPrimary: Boolean = false,
) {
    val isConfigured: Boolean get() = phone.filter { it.isDigit() }.length >= 7
    val digitsOnly: String get() = phone.filter { it.isDigit() }
}

enum class AppThemeMode(val label: String, val shortHint: String) {
    AUTO("Auto", "Nocturno 20:00–07:00 · alto contraste"),
    LIGHT("Claro", "Alta visibilidad diurna"),
    DARK("Oscuro", "Océano líquido neón"),
    NIGHT_TACTICAL("Nocturno", "Alto contraste · OLED negro, rojo y ámbar");

    companion object {
        fun fromStored(value: String?): AppThemeMode =
            entries.firstOrNull { it.name == value } ?: AUTO
    }
}

fun isNightEmergencyHour(hourOfDay: Int): Boolean = hourOfDay >= 20 || hourOfDay < 7

fun resolveEffectiveThemeMode(
    stored: AppThemeMode,
    isNightHour: Boolean,
    systemDark: Boolean,
): AppThemeMode = when (stored) {
    AppThemeMode.AUTO -> when {
        isNightHour -> AppThemeMode.NIGHT_TACTICAL
        systemDark -> AppThemeMode.DARK
        else -> AppThemeMode.LIGHT
    }
    else -> stored
}

sealed interface LoadState<out T> {
    data object Idle : LoadState<Nothing>
    data object Loading : LoadState<Nothing>
    data class Success<T>(val data: T) : LoadState<T>
    data class Error(val message: String) : LoadState<Nothing>
}

fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val earthRadiusKm = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLon / 2) * sin(dLon / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return earthRadiusKm * c
}

fun cardinalDirection(degrees: Float): String {
    val normalized = ((degrees % 360f) + 360f) % 360f
    val points = arrayOf("N", "NE", "E", "SE", "S", "SO", "O", "NO")
    val index = kotlin.math.round(normalized / 45f).toInt() % 8
    return points[index]
}

fun formatDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val m = safe / 60
    val s = safe % 60
    return "$m:${s.toString().padStart(2, '0')}"
}

fun weatherCodeToSpanish(code: Int): String = when (code) {
    0 -> "Despejado"
    1 -> "Mayormente despejado"
    2 -> "Parcialmente nublado"
    3 -> "Nublado"
    45, 48 -> "Niebla"
    51, 53, 55 -> "Llovizna"
    56, 57 -> "Llovizna helada"
    61, 63, 65 -> "Lluvia"
    66, 67 -> "Lluvia helada"
    71, 73, 75, 77 -> "Nieve"
    80, 81, 82 -> "Chubascos"
    85, 86 -> "Chubascos de nieve"
    95 -> "Tormenta"
    96, 99 -> "Tormenta con granizo"
    else -> "Variable"
}

fun seismicIntensityLabel(magnitude: Double): String = when {
    magnitude >= 6.5 -> "Mayor"
    magnitude >= 5.5 -> "Fuerte"
    magnitude >= 4.5 -> "Moderado"
    magnitude >= 3.5 -> "Menor"
    else -> "Leve"
}

fun depthClassification(depthKm: Double): String = when {
    depthKm < 70.0 -> "Superficial"
    depthKm <= 300.0 -> "Intermedio"
    else -> "Profundo"
}
