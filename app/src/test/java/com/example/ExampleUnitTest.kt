package com.example

import com.example.data.remote.NetworkModule
import com.example.hardware.CompassMath
import com.example.hardware.EarthquakeNotifier
import com.example.hardware.FlashlightController
import com.example.hardware.TorchMode
import com.example.hardware.ZelloWorkClient
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import com.example.ui.sections.ChileMapProjection
import com.example.widget.EmergencyWidgetState
import com.example.widget.SeismicSosWidgetFormatter
import com.example.model.AppThemeMode
import com.example.model.EarthquakeEvent
import com.example.model.EmergencyContact
import com.example.model.FireRiskLevel
import com.example.model.LocationFix
import com.example.model.StationStatus
import com.example.model.WeatherSnapshot
import com.example.model.computeFireRisk
import com.example.model.depthClassification
import com.example.model.haversineKm
import com.example.model.isNightEmergencyHour
import com.example.model.resolveEffectiveThemeMode
import com.example.model.seismicIntensityLabel
import com.example.util.IntentHelpers
import com.example.util.TimeFormatters
import com.example.util.ZelloHelpers
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun fireRiskDetectsExtremeConditions() {
        val hotWindyDry = WeatherSnapshot(
            locationName = "Tomé",
            tempC = 32,
            conditionLabel = "Despejado",
            weatherCode = 0,
            windKmh = 35,
            humidityPct = 24,
            maxTempC = 34,
            minTempC = 14,
            hourly = emptyList(),
            updatedAtMillis = 0L,
        )
        assertEquals(FireRiskLevel.EXTREMO, computeFireRisk(hotWindyDry))
    }

    @Test
    fun fireRiskDetectsLowConditions() {
        val coolHumidCalm = WeatherSnapshot(
            locationName = "Dichato",
            tempC = 12,
            conditionLabel = "Nublado",
            weatherCode = 3,
            windKmh = 8,
            humidityPct = 82,
            maxTempC = 15,
            minTempC = 9,
            hourly = emptyList(),
            updatedAtMillis = 0L,
        )
        assertEquals(FireRiskLevel.BAJO, computeFireRisk(coolHumidCalm))
    }

    @Test
    fun haversineComputesTomeToConcepcionDistance() {
        val km = haversineKm(-36.6177, -72.9559, -36.8201, -73.0444)
        assertTrue("Expected ~24 km, got $km", km in 20.0..28.0)
    }

    @Test
    fun stationStatusCyclesProperly() {
        assertEquals(StationStatus.EN_SERVICIO, StationStatus.OPERATIVO.next())
        assertEquals(StationStatus.FUERA_DE_SERVICIO, StationStatus.EN_SERVICIO.next())
        assertEquals(StationStatus.OPERATIVO, StationStatus.FUERA_DE_SERVICIO.next())
    }

    @Test
    fun emergencyContactSanitizesDigits() {
        val valid = EmergencyContact(name = "Central", phone = "+56 9 1234-5678")
        assertTrue(valid.isConfigured)
        assertEquals("56912345678", valid.digitsOnly)
        assertFalse(EmergencyContact(name = "Vacío", phone = "123").isConfigured)
    }

    @Test
    fun themeModeParsesStoredValuesAndFallsBackToAuto() {
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromStored("LIGHT"))
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromStored("DARK"))
        assertEquals(AppThemeMode.NIGHT_TACTICAL, AppThemeMode.fromStored("NIGHT_TACTICAL"))
        assertEquals(AppThemeMode.AUTO, AppThemeMode.fromStored("AUTO"))
        assertEquals(AppThemeMode.AUTO, AppThemeMode.fromStored(null))
        assertEquals(AppThemeMode.AUTO, AppThemeMode.fromStored("UNKNOWN"))
    }

    @Test
    fun autoThemeSwitchesToNightTacticalBetween20And07() {
        assertFalse(isNightEmergencyHour(19))
        assertTrue(isNightEmergencyHour(20))
        assertTrue(isNightEmergencyHour(23))
        assertTrue(isNightEmergencyHour(0))
        assertTrue(isNightEmergencyHour(6))
        assertFalse(isNightEmergencyHour(7))
        assertFalse(isNightEmergencyHour(14))

        assertEquals(
            AppThemeMode.NIGHT_TACTICAL,
            resolveEffectiveThemeMode(AppThemeMode.AUTO, isNightHour = true, systemDark = false),
        )
        assertEquals(
            AppThemeMode.DARK,
            resolveEffectiveThemeMode(AppThemeMode.AUTO, isNightHour = false, systemDark = true),
        )
        assertEquals(
            AppThemeMode.LIGHT,
            resolveEffectiveThemeMode(AppThemeMode.AUTO, isNightHour = false, systemDark = false),
        )
        assertEquals(
            AppThemeMode.LIGHT,
            resolveEffectiveThemeMode(AppThemeMode.LIGHT, isNightHour = true, systemDark = true),
        )
    }

    @Test
    fun multiRecipientSmsAndGoogleMapsLinkAreBuiltProperly() {
        val contacts = listOf(
            EmergencyContact(1, "Familia", "+56 9 1111 2222", isPrimary = true),
            EmergencyContact(2, "Central", "56933334444"),
            EmergencyContact(3, "Duplicado", "+56911112222"),
            EmergencyContact(4, "Invalido", "123"),
        )
        assertEquals("smsto:56911112222;56933334444", IntentHelpers.buildSmsRecipientsUri(contacts))

        val fix = LocationFix(-36.6177, -72.9559, 12f, 1000L)
        val mapsUrl = IntentHelpers.buildGoogleMapsUrl(fix)
        assertEquals("https://maps.google.com/?q=-36.617700,-72.955900", mapsUrl)
        val msg = IntentHelpers.buildSosMessage(fix)
        assertTrue(msg.contains(mapsUrl))
    }

    @Test
    fun earthquakeSignificanceDetectsStrongOrNearbyQuakes() {
        val strongFar = EarthquakeEvent("q1", 4.6, "Atacama", 35.0, 0L, null, distanceKm = 900.0)
        val moderateClose = EarthquakeEvent("q2", 3.9, "Tomé", 25.0, 0L, null, distanceKm = 40.0)
        val weakClose = EarthquakeEvent("q3", 3.2, "Tomé", 20.0, 0L, null, distanceKm = 15.0)
        val moderateFar = EarthquakeEvent("q4", 4.0, "Iquique", 50.0, 0L, null, distanceKm = 1800.0)

        assertTrue(EarthquakeNotifier.isSignificantEarthquake(strongFar))
        assertTrue(EarthquakeNotifier.isSignificantEarthquake(moderateClose))
        assertFalse(EarthquakeNotifier.isSignificantEarthquake(weakClose))
        assertFalse(EarthquakeNotifier.isSignificantEarthquake(moderateFar))
    }

    @Test
    fun timeFormattersAlwaysUse24HourChileClock() {
        val cal = Calendar.getInstance(TimeFormatters.chileTimeZone)
        cal.set(2026, Calendar.DECEMBER, 25, 20, 45, 9)
        val evening = TimeFormatters.formatClockHm(cal.timeInMillis)
        assertEquals("20:45", evening)
        assertEquals("20:45:09", TimeFormatters.formatTimeHms(cal.timeInMillis))
        assertTrue(TimeFormatters.formatShortDateTime(cal.timeInMillis).endsWith("20:45"))

        cal.set(2026, Calendar.DECEMBER, 25, 0, 5, 0)
        assertEquals("00:05", TimeFormatters.formatClockHm(cal.timeInMillis))

        // Verify UTC instant converts to real Chile summer time (UTC-3)
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        utcCal.set(2026, Calendar.DECEMBER, 25, 16, 30, 0)
        assertEquals("13:30", TimeFormatters.formatClockHm(utcCal.timeInMillis))
        assertEquals(13, TimeFormatters.currentChileHour(utcCal.timeInMillis))
    }

    @Test
    fun zelloHelpersFilterKeywordsAndDetectUrgentDispatches() {
        assertTrue(ZelloHelpers.matchesKeywordFilter("10-0 en Menque", ""))
        assertTrue(ZelloHelpers.matchesKeywordFilter("Despacho 6ta Cía Menque", "6ta, centro"))
        assertFalse(ZelloHelpers.matchesKeywordFilter("Prueba de audio rutinaria", "6ta, 10-0, incendio"))

        assertTrue(ZelloHelpers.isUrgentDispatchText("10-0 Incendio estructural"))
        assertTrue(ZelloHelpers.isUrgentDispatchText("Alerta SOS urgente"))
        assertFalse(ZelloHelpers.isUrgentDispatchText("Buenos días, cambio de turno"))
    }

    @Test
    fun zelloWorkBuildsValidUrls() {
        assertEquals(
            "wss://bomberostome.zellowork.io/ws/Sexta%20Cia",
            ZelloWorkClient.buildWebSocketUrl("bomberostome", "Sexta Cia"),
        )
        assertEquals(
            "wss://custom.example.org/ws/dispatch",
            ZelloWorkClient.buildWebSocketUrl("wss://custom.example.org/ws/dispatch", "ignored"),
        )
    }

    @Test
    fun flashlightBlinkAndSosMorseCadenceAreAccurate() {
        assertEquals(500L, FlashlightController.blinkHalfPeriodMs(1.0f))
        assertEquals(250L, FlashlightController.blinkHalfPeriodMs(2.0f))
        assertEquals(62L, FlashlightController.blinkHalfPeriodMs(8.0f))
        // Clamping beyond bounds
        assertEquals(500L, FlashlightController.blinkHalfPeriodMs(0.2f))
        assertEquals(62L, FlashlightController.blinkHalfPeriodMs(20.0f))

        val seq = FlashlightController.buildSosMorseSequence()
        val litPulses = seq.filter { it.lit }
        assertEquals(9, litPulses.size)
        // S (3 dots = 200ms), O (3 dashes = 600ms), S (3 dots = 200ms)
        assertEquals(listOf(200L, 200L, 200L, 600L, 600L, 600L, 200L, 200L, 200L), litPulses.map { it.durationMs })
        assertEquals((0..8).toList(), litPulses.map { it.symbolIndex })
        assertTrue(seq.last().endOfCycle)
        assertFalse(seq.last().lit)
        assertEquals(1400L, seq.last().durationMs)
    }

    @Test
    fun widgetToggleSwitchesBetweenActiveBeaconAndOff() {
        assertEquals(TorchMode.BLINK, EmergencyWidgetState.nextModeOnToggle(TorchMode.OFF, TorchMode.BLINK))
        assertEquals(TorchMode.OFF, EmergencyWidgetState.nextModeOnToggle(TorchMode.BLINK, TorchMode.BLINK))
        assertEquals(TorchMode.SOS_MORSE, EmergencyWidgetState.nextModeOnToggle(TorchMode.BLINK, TorchMode.SOS_MORSE))
        assertEquals(TorchMode.OFF, EmergencyWidgetState.nextModeOnToggle(TorchMode.SOS_MORSE, TorchMode.SOS_MORSE))
    }

    @Test
    fun moshiCodegenAdapterRoundTripsWeatherWithoutKotlinReflect() {
        val adapter = NetworkModule.moshi.adapter(WeatherSnapshot::class.java)
        val sample = WeatherSnapshot(
            locationName = "Tomé",
            tempC = 21,
            conditionLabel = "Despejado",
            weatherCode = 0,
            windKmh = 18,
            humidityPct = 55,
            maxTempC = 24,
            minTempC = 11,
            hourly = emptyList(),
            updatedAtMillis = 123456L,
        )
        val json = adapter.toJson(sample)
        val restored = adapter.fromJson(json)
        assertEquals(sample, restored)
    }

    @Test
    fun seismicClassifiersLabelMagnitudeAndDepthAccurately() {
        assertEquals("Leve", seismicIntensityLabel(2.8))
        assertEquals("Menor", seismicIntensityLabel(3.9))
        assertEquals("Moderado", seismicIntensityLabel(4.9))
        assertEquals("Fuerte", seismicIntensityLabel(5.8))
        assertEquals("Mayor", seismicIntensityLabel(7.1))

        assertEquals("Superficial", depthClassification(28.0))
        assertEquals("Intermedio", depthClassification(120.0))
        assertEquals("Profundo", depthClassification(450.0))
    }

    @Test
    fun compassMathHandlesWraparoundDeclinationInterferenceAndGuidance() {
        assertEquals(350f, CompassMath.normalizeDegrees(-10f), 0.01f)
        assertEquals(15f, CompassMath.normalizeDegrees(375f), 0.01f)

        // Shortest arc crossing north
        assertEquals(10f, CompassMath.shortestAngleDelta(355f, 5f), 0.01f)
        assertEquals(-10f, CompassMath.shortestAngleDelta(5f, 355f), 0.01f)

        // Declination correction
        assertEquals(5.5f, CompassMath.applyDeclination(0f, 5.5f, useTrueNorth = true), 0.01f)
        assertEquals(0f, CompassMath.applyDeclination(0f, 5.5f, useTrueNorth = false), 0.01f)

        // Magnetic field magnitude & interference bounds (~45 μT normal in Chile)
        val fieldUt = CompassMath.computeVectorMagnitude(25f, 0f, 36f)
        assertTrue(fieldUt in 43f..45f)
        assertFalse(CompassMath.isMagneticInterference(fieldUt))
        assertTrue(CompassMath.isMagneticInterference(95f))
        assertTrue(CompassMath.isMagneticInterference(8f))

        // Level tolerance & cardinal naming
        assertTrue(CompassMath.isLevel(4f, -6f))
        assertFalse(CompassMath.isLevel(18f, 0f))
        assertEquals("Norte", CompassMath.cardinalFull(2f))
        assertEquals("Suroeste", CompassMath.cardinalFull(225f))
        assertEquals("SO", CompassMath.cardinalShort(225f))

        // Bearing guidance
        assertTrue(CompassMath.bearingGuidance(100f, 102f).startsWith("En rumbo"))
        assertTrue(CompassMath.bearingGuidance(10f, 30f).contains("derecha"))
        assertTrue(CompassMath.bearingGuidance(30f, 10f).contains("izquierda"))
    }

    @Test
    fun seismicWidgetFormatterSizesRowsAndBuildsChileAlertSummaries() {
        assertEquals(1, SeismicSosWidgetFormatter.maxVisibleQuakes(110.dp))
        assertEquals(2, SeismicSosWidgetFormatter.maxVisibleQuakes(165.dp))
        assertEquals(3, SeismicSosWidgetFormatter.maxVisibleQuakes(230.dp))
        assertEquals("M 4.8", SeismicSosWidgetFormatter.badgeText(4.82))

        val cal = Calendar.getInstance(TimeFormatters.chileTimeZone).apply {
            set(2026, Calendar.DECEMBER, 27, 16, 4, 0)
        }
        val strong = EarthquakeEvent("e1", 4.8, "35 km W of Tomé", 28.4, cal.timeInMillis, null)
        val minor = EarthquakeEvent("e2", 3.1, "12 km N of Concepción", 18.0, cal.timeInMillis, null)

        val sub = SeismicSosWidgetFormatter.subtitleLine(strong)
        assertTrue(sub.contains("28 km"))
        assertTrue(sub.contains("Moderado"))
        assertTrue(sub.contains("16:04"))

        val (emptyLabel, _) = SeismicSosWidgetFormatter.alertSummary(emptyList())
        assertEquals("Sin datos USGS", emptyLabel)

        val (alertLabel, _) = SeismicSosWidgetFormatter.alertSummary(listOf(minor, strong))
        assertEquals("Alerta M 4.8", alertLabel)

        val (latestLabel, _) = SeismicSosWidgetFormatter.alertSummary(listOf(minor))
        assertEquals("Último M 3.1", latestLabel)
    }

    @Test
    fun nightEmergencyPaletteMeetsHighContrastStandards() {
        fun contrastRatio(fg: androidx.compose.ui.graphics.Color, bg: androidx.compose.ui.graphics.Color): Double {
            fun luminance(c: androidx.compose.ui.graphics.Color): Double {
                fun chan(v: Float): Double {
                    val d = v.toDouble()
                    return if (d <= 0.03928) d / 12.92 else Math.pow((d + 0.055) / 1.055, 2.4)
                }
                return 0.2126 * chan(c.red) + 0.7152 * chan(c.green) + 0.0722 * chan(c.blue)
            }
            val l1 = maxOf(luminance(fg), luminance(bg))
            val l2 = minOf(luminance(fg), luminance(bg))
            return (l1 + 0.05) / (l2 + 0.05)
        }

        val bg = com.example.ui.theme.NightBgMid
        assertTrue("NightInk contrast must be WCAG AAA (>=7:1)", contrastRatio(com.example.ui.theme.NightInk, bg) >= 7.0)
        assertTrue("NightMutedInk contrast must be WCAG AAA (>=7:1)", contrastRatio(com.example.ui.theme.NightMutedInk, bg) >= 7.0)
        assertTrue("NightGold contrast must be WCAG AAA (>=7:1)", contrastRatio(com.example.ui.theme.NightGold, bg) >= 7.0)
        assertTrue("NightCrimson contrast must be AA+ (>=5:1)", contrastRatio(com.example.ui.theme.NightCrimson, bg) >= 5.0)
    }

    @Test
    fun chileMapProjectionMapsEpicentersAndDetectsTaps() {
        // Northern cities sit above southern cities
        val (_, aricaY) = ChileMapProjection.toNormalized(-18.48, -70.31)
        val (_, tomeY) = ChileMapProjection.toNormalized(-36.62, -72.96)
        val (_, puntaArenasY) = ChileMapProjection.toNormalized(-53.16, -70.91)
        assertTrue(aricaY < tomeY && tomeY < puntaArenasY)

        // Marker size grows monotonically with magnitude
        assertTrue(ChileMapProjection.markerRadiusDp(3.0) < ChileMapProjection.markerRadiusDp(4.8))
        assertTrue(ChileMapProjection.markerRadiusDp(4.8) < ChileMapProjection.markerRadiusDp(6.5))

        // panToCenter moves Tomé directly onto viewport center
        val w = 360f
        val h = 400f
        val scale = 3.2f
        val pan = ChileMapProjection.panToCenter(-36.62, -72.96, w, h, scale)
        val centered = ChileMapProjection.toScreenOffset(-36.62, -72.96, w, h, scale, pan)
        assertEquals(w / 2f, centered.x, 0.5f)
        assertEquals(h / 2f, centered.y, 0.5f)

        // Tap hit-testing picks nearest earthquake epicenter
        val tomeQuake = EarthquakeEvent("q1", 4.9, "Tomé", 25.0, 0L, null, latitude = -36.62, longitude = -72.96)
        val northQuake = EarthquakeEvent("q2", 4.1, "Iquique", 40.0, 0L, null, latitude = -20.22, longitude = -70.15)
        val hit = ChileMapProjection.findNearestQuake(
            tap = Offset(centered.x + 5f, centered.y - 4f),
            events = listOf(northQuake, tomeQuake),
            viewportWidth = w,
            viewportHeight = h,
            scale = scale,
            pan = pan,
            maxHitRadiusPx = 40f,
        )
        assertEquals("q1", hit?.id)
    }
}
