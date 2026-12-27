package com.example.hardware

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import com.example.model.LocationFix
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class CompassState(
    val active: Boolean = false,
    val available: Boolean = true,
    val hasAccelerometer: Boolean = false,
    val hasMagnetometer: Boolean = false,
    val sensorSource: String = "Magnetómetro + Acelerómetro",
    val magneticAzimuthDegrees: Float? = null,
    val azimuthDegrees: Float? = null,
    val declinationDegrees: Float? = null,
    val useTrueNorth: Boolean = true,
    val pitchDegrees: Float? = null,
    val rollDegrees: Float? = null,
    val magneticFieldUt: Float? = null,
    val magneticInterference: Boolean = false,
    val sensorAccuracy: Int = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM,
    val lockedBearingDegrees: Float? = null,
    val statusMessage: String = "Sensores apagados.",
)

/**
 * Pure math helpers for digital compass calculations and unit testing.
 */
object CompassMath {
    const val MIN_EARTH_FIELD_UT = 15f
    const val MAX_EARTH_FIELD_UT = 75f
    const val LEVEL_TOLERANCE_DEG = 10f
    const val ON_BEARING_TOLERANCE_DEG = 5f

    fun normalizeDegrees(deg: Float): Float {
        val m = deg % 360f
        return if (m < 0f) m + 360f else m
    }

    /** Signed shortest angular difference from [fromDeg] to [toDeg] in [-180, 180]. */
    fun shortestAngleDelta(fromDeg: Float, toDeg: Float): Float {
        var delta = normalizeDegrees(toDeg) - normalizeDegrees(fromDeg)
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        return delta
    }

    fun computeVectorMagnitude(x: Float, y: Float, z: Float): Float =
        sqrt(x * x + y * y + z * z)

    fun isMagneticInterference(fieldUt: Float): Boolean =
        fieldUt < MIN_EARTH_FIELD_UT || fieldUt > MAX_EARTH_FIELD_UT

    fun isLevel(pitchDeg: Float, rollDeg: Float): Boolean =
        abs(pitchDeg) <= LEVEL_TOLERANCE_DEG && abs(rollDeg) <= LEVEL_TOLERANCE_DEG

    fun applyDeclination(magneticDeg: Float, declinationDeg: Float?, useTrueNorth: Boolean): Float {
        val raw = if (useTrueNorth && declinationDeg != null) magneticDeg + declinationDeg else magneticDeg
        return normalizeDegrees(raw)
    }

    fun cardinalShort(degrees: Float): String {
        val points = arrayOf("N", "NE", "E", "SE", "S", "SO", "O", "NO")
        val index = (normalizeDegrees(degrees) / 45f).roundToInt() % 8
        return points[index]
    }

    fun cardinalFull(degrees: Float): String {
        val names = arrayOf(
            "Norte",
            "Noreste",
            "Este",
            "Sureste",
            "Sur",
            "Suroeste",
            "Oeste",
            "Noroeste",
        )
        val index = (normalizeDegrees(degrees) / 45f).roundToInt() % 8
        return names[index]
    }

    fun accuracyLabelEs(accuracy: Int): String = when (accuracy) {
        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> "Alta"
        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> "Media"
        SensorManager.SENSOR_STATUS_ACCURACY_LOW -> "Baja"
        SensorManager.SENSOR_STATUS_UNRELIABLE -> "Calibrar"
        else -> "Sin datos"
    }

    fun bearingGuidance(currentDeg: Float, targetDeg: Float): String {
        val delta = shortestAngleDelta(currentDeg, targetDeg)
        val absDelta = abs(delta).roundToInt()
        return when {
            abs(delta) <= ON_BEARING_TOLERANCE_DEG -> "En rumbo (±${absDelta}°)"
            delta > 0f -> "Gira $absDelta° a la derecha →"
            else -> "← Gira $absDelta° a la izquierda"
        }
    }
}

/**
 * Digital emergency compass powered by real Android accelerometer and magnetometer
 * sensors (with rotation-vector fallback on devices missing either raw sensor).
 * Uses DisplayManager for screen rotation remapping, GeomagneticField for optional
 * True North declination, and low-pass filtering for rock-steady readings.
 */
class CompassSensorManager(context: Context) : SensorEventListener {
    private val appContext = context.applicationContext
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val displayManager = appContext.getSystemService(DisplayManager::class.java)

    private val accelerometerSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometerSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    private val rotationVectorSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    private val hasRawPair = accelerometerSensor != null && magnetometerSensor != null

    private val rotationMatrix = FloatArray(9)
    private val remappedMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)

    private var hasGravity = false
    private var hasGeomagnetic = false
    private var smoothedMagneticAzimuth: Float? = null
    private var smoothedPitch: Float? = null
    private var smoothedRoll: Float? = null
    private var currentFieldUt: Float? = null
    private var currentDeclination: Float? = null
    private var useTrueNorth: Boolean = true
    private var lockedBearing: Float? = null
    private var currentAccuracy: Int = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM

    private val _state = MutableStateFlow(
        CompassState(
            available = hasRawPair || rotationVectorSensor != null,
            hasAccelerometer = accelerometerSensor != null,
            hasMagnetometer = magnetometerSensor != null,
            sensorSource = if (hasRawPair) "Magnetómetro + Acelerómetro" else "Vector de rotación",
        ),
    )
    val state: StateFlow<CompassState> = _state.asStateFlow()

    fun updateLocation(fix: LocationFix?) {
        currentDeclination = if (fix != null) {
            runCatching {
                GeomagneticField(
                    fix.latitude.toFloat(),
                    fix.longitude.toFloat(),
                    0f,
                    System.currentTimeMillis(),
                ).declination
            }.getOrNull()
        } else {
            null
        }
        val currentMag = smoothedMagneticAzimuth
        val updatedDisplay = currentMag?.let {
            CompassMath.applyDeclination(it, currentDeclination, useTrueNorth)
        }
        _state.value = _state.value.copy(
            declinationDegrees = currentDeclination,
            azimuthDegrees = updatedDisplay ?: _state.value.azimuthDegrees,
        )
    }

    fun toggleNorthReference() {
        useTrueNorth = !useTrueNorth
        val currentMag = smoothedMagneticAzimuth
        val updatedDisplay = currentMag?.let {
            CompassMath.applyDeclination(it, currentDeclination, useTrueNorth)
        }
        _state.value = _state.value.copy(
            useTrueNorth = useTrueNorth,
            azimuthDegrees = updatedDisplay ?: _state.value.azimuthDegrees,
        )
    }

    fun toggleBearingLock() {
        if (lockedBearing != null) {
            lockedBearing = null
        } else {
            val current = _state.value.azimuthDegrees ?: return
            lockedBearing = CompassMath.normalizeDegrees(current)
        }
        _state.value = _state.value.copy(lockedBearingDegrees = lockedBearing)
    }

    fun clearBearingLock() {
        lockedBearing = null
        _state.value = _state.value.copy(lockedBearingDegrees = null)
    }

    fun start() {
        if (_state.value.active) return
        smoothedMagneticAzimuth = null
        smoothedPitch = null
        smoothedRoll = null
        currentFieldUt = null
        hasGravity = false
        hasGeomagnetic = false

        when {
            hasRawPair -> {
                sensorManager.registerListener(this, accelerometerSensor, SensorManager.SENSOR_DELAY_UI)
                sensorManager.registerListener(this, magnetometerSensor, SensorManager.SENSOR_DELAY_UI)
                _state.value = CompassState(
                    active = true,
                    available = true,
                    hasAccelerometer = true,
                    hasMagnetometer = true,
                    sensorSource = "Magnetómetro + Acelerómetro",
                    declinationDegrees = currentDeclination,
                    useTrueNorth = useTrueNorth,
                    lockedBearingDegrees = lockedBearing,
                    sensorAccuracy = currentAccuracy,
                    statusMessage = "Esperando lectura del magnetómetro y acelerómetro…",
                )
            }
            rotationVectorSensor != null -> {
                sensorManager.registerListener(this, rotationVectorSensor, SensorManager.SENSOR_DELAY_UI)
                if (magnetometerSensor != null) {
                    sensorManager.registerListener(this, magnetometerSensor, SensorManager.SENSOR_DELAY_UI)
                }
                _state.value = CompassState(
                    active = true,
                    available = true,
                    hasAccelerometer = accelerometerSensor != null,
                    hasMagnetometer = magnetometerSensor != null,
                    sensorSource = "Vector de rotación",
                    declinationDegrees = currentDeclination,
                    useTrueNorth = useTrueNorth,
                    lockedBearingDegrees = lockedBearing,
                    sensorAccuracy = currentAccuracy,
                    statusMessage = "Esperando lectura del sensor de orientación…",
                )
            }
            else -> {
                _state.value = CompassState(
                    active = false,
                    available = false,
                    hasAccelerometer = accelerometerSensor != null,
                    hasMagnetometer = magnetometerSensor != null,
                    sensorSource = "Sin sensores compatibles",
                    statusMessage = "Este dispositivo no dispone de magnetómetro ni acelerómetro compatible.",
                )
            }
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
        smoothedMagneticAzimuth = null
        smoothedPitch = null
        smoothedRoll = null
        currentFieldUt = null
        hasGravity = false
        hasGeomagnetic = false
        _state.value = _state.value.copy(
            active = false,
            magneticAzimuthDegrees = null,
            azimuthDegrees = null,
            pitchDegrees = null,
            rollDegrees = null,
            magneticFieldUt = null,
            magneticInterference = false,
            statusMessage = if (_state.value.available) {
                "Sensores apagados."
            } else {
                "Este dispositivo no dispone de magnetómetro ni acelerómetro compatible."
            },
        )
    }

    override fun onSensorChanged(event: SensorEvent) {
        val vectorAlpha = 0.22f
        val matrixReady = when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                lowPassFilter(event.values, gravity, hasGravity, vectorAlpha)
                hasGravity = true
                hasGeomagnetic && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                lowPassFilter(event.values, geomagnetic, hasGeomagnetic, vectorAlpha)
                hasGeomagnetic = true
                currentFieldUt = CompassMath.computeVectorMagnitude(
                    event.values[0],
                    event.values[1],
                    event.values[2],
                )
                if (hasRawPair) {
                    hasGravity && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)
                } else {
                    false
                }
            }
            Sensor.TYPE_ROTATION_VECTOR -> {
                if (!hasRawPair) {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    true
                } else {
                    false
                }
            }
            else -> false
        }

        if (!matrixReady) return

        val displayRotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
        val (axisX, axisY) = when (displayRotation) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
        }

        SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remappedMatrix)
        SensorManager.getOrientation(remappedMatrix, orientationAngles)

        val rawMagDeg = CompassMath.normalizeDegrees(Math.toDegrees(orientationAngles[0].toDouble()).toFloat())
        val rawPitchDeg = Math.toDegrees(orientationAngles[1].toDouble()).toFloat()
        val rawRollDeg = Math.toDegrees(orientationAngles[2].toDouble()).toFloat()

        val prevMag = smoothedMagneticAzimuth
        val filteredMag = if (prevMag == null) {
            rawMagDeg
        } else {
            val delta = CompassMath.shortestAngleDelta(prevMag, rawMagDeg)
            if (abs(delta) < 0.35f) prevMag else CompassMath.normalizeDegrees(prevMag + delta * 0.2f)
        }
        smoothedMagneticAzimuth = filteredMag

        val filteredPitch = smoothedPitch?.let { it + (rawPitchDeg - it) * 0.2f } ?: rawPitchDeg
        val filteredRoll = smoothedRoll?.let { it + (rawRollDeg - it) * 0.2f } ?: rawRollDeg
        smoothedPitch = filteredPitch
        smoothedRoll = filteredRoll

        val displayedAzimuth = CompassMath.applyDeclination(filteredMag, currentDeclination, useTrueNorth)
        val fieldUt = currentFieldUt
        val interference = fieldUt != null && CompassMath.isMagneticInterference(fieldUt)
        val needsCalib = currentAccuracy == SensorManager.SENSOR_STATUS_UNRELIABLE ||
            currentAccuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW

        val status = when {
            interference -> "Interferencia magnética detectada (${fieldUt?.roundToInt()} μT). Aléjate de metal o radios."
            needsCalib -> "Precisión baja: mueve el dispositivo en forma de 8 para calibrar."
            !CompassMath.isLevel(filteredPitch, filteredRoll) -> "Mantén el dispositivo horizontal para mayor precisión."
            else -> "Sensores activos. Apunta la parte superior hacia tu referencia."
        }

        _state.value = CompassState(
            active = true,
            available = true,
            hasAccelerometer = accelerometerSensor != null,
            hasMagnetometer = magnetometerSensor != null,
            sensorSource = if (hasRawPair) "Magnetómetro + Acelerómetro" else "Vector de rotación",
            magneticAzimuthDegrees = filteredMag,
            azimuthDegrees = displayedAzimuth,
            declinationDegrees = currentDeclination,
            useTrueNorth = useTrueNorth,
            pitchDegrees = filteredPitch,
            rollDegrees = filteredRoll,
            magneticFieldUt = fieldUt,
            magneticInterference = interference,
            sensorAccuracy = currentAccuracy,
            lockedBearingDegrees = lockedBearing,
            statusMessage = status,
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD || sensor?.type == Sensor.TYPE_ROTATION_VECTOR) {
            currentAccuracy = accuracy
            if (!_state.value.active) return
            val updatedMsg = if (
                accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE ||
                accuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW
            ) {
                "Precisión baja: mueve el dispositivo en forma de 8 para calibrar."
            } else {
                _state.value.statusMessage
            }
            _state.value = _state.value.copy(
                sensorAccuracy = accuracy,
                statusMessage = updatedMsg,
            )
        }
    }

    private fun lowPassFilter(input: FloatArray, output: FloatArray, initialized: Boolean, alpha: Float) {
        val count = input.size.coerceAtMost(output.size)
        for (i in 0 until count) {
            output[i] = if (!initialized) input[i] else output[i] + alpha * (input[i] - output[i])
        }
    }
}
