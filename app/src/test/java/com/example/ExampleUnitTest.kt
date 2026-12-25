package com.example

import com.example.data.remote.NetworkModule
import com.example.hardware.EarthquakeNotifier
import com.example.hardware.FlashlightController
import com.example.hardware.TorchMode
import com.example.hardware.ZelloWorkClient
import com.example.widget.EmergencyWidgetState
import com.example.model.AppThemeMode
import com.example.model.EarthquakeEvent
import com.example.model.EmergencyContact
import com.example.model.FireRiskLevel
import com.example.model.LocationFix
import com.example.model.StationStatus
import com.example.model.WeatherSnapshot
import com.example.model.computeFireRisk
import com.example.model.haversineKm
import com.example.model.isNightEmergencyHour
import com.example.model.resolveEffectiveThemeMode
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
        val msg = IntentHelpers.buildSosMessage(fix)
        assertTrue(msg.contains("https://maps.google.com/?q=-36.617700,-72.955900"))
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
}
