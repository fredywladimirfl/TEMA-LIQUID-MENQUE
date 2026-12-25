package com.example.hardware

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

data class CompassState(
    val active: Boolean = false,
    val available: Boolean = true,
    val azimuthDegrees: Float? = null,
    val statusMessage: String = "Sensores apagados.",
)

/**
 * Native compass using TYPE_ROTATION_VECTOR (preferred) with fallback to
 * accelerometer + magnetometer. Applies DisplayManager rotation remapping
 * and shortest-arc low-pass smoothing so the needle never jumps at 359 <-> 0.
 */
class CompassSensorManager(context: Context) : SensorEventListener {
    private val appContext = context.applicationContext
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val displayManager = appContext.getSystemService(DisplayManager::class.java)

    private val rotationVectorSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelerometerSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometerSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val rotationMatrix = FloatArray(9)
    private val remappedMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private var hasGravity = false
    private var hasGeomagnetic = false
    private var smoothedAzimuth: Float? = null

    private val _state = MutableStateFlow(
        CompassState(
            available = rotationVectorSensor != null || (accelerometerSensor != null && magnetometerSensor != null),
        ),
    )
    val state: StateFlow<CompassState> = _state.asStateFlow()

    fun start() {
        if (_state.value.active) return
        smoothedAzimuth = null
        hasGravity = false
        hasGeomagnetic = false

        when {
            rotationVectorSensor != null -> {
                sensorManager.registerListener(this, rotationVectorSensor, SensorManager.SENSOR_DELAY_UI)
                _state.value = CompassState(
                    active = true,
                    available = true,
                    azimuthDegrees = null,
                    statusMessage = "Esperando lectura del sensor de orientación…",
                )
            }
            accelerometerSensor != null && magnetometerSensor != null -> {
                sensorManager.registerListener(this, accelerometerSensor, SensorManager.SENSOR_DELAY_UI)
                sensorManager.registerListener(this, magnetometerSensor, SensorManager.SENSOR_DELAY_UI)
                _state.value = CompassState(
                    active = true,
                    available = true,
                    azimuthDegrees = null,
                    statusMessage = "Calibrando brújula (mueve el teléfono en forma de 8)…",
                )
            }
            else -> {
                _state.value = CompassState(
                    active = false,
                    available = false,
                    azimuthDegrees = null,
                    statusMessage = "Este dispositivo no dispone de sensor magnético ni de rotación.",
                )
            }
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
        smoothedAzimuth = null
        _state.value = _state.value.copy(
            active = false,
            azimuthDegrees = null,
            statusMessage = if (_state.value.available) {
                "Sensores apagados."
            } else {
                "Este dispositivo no dispone de sensor magnético ni de rotación."
            },
        )
    }

    override fun onSensorChanged(event: SensorEvent) {
        val matrixReady = when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                true
            }
            Sensor.TYPE_ACCELEROMETER -> {
                System.arraycopy(event.values, 0, gravity, 0, gravity.size.coerceAtMost(event.values.size))
                hasGravity = true
                hasGeomagnetic && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(event.values, 0, geomagnetic, 0, geomagnetic.size.coerceAtMost(event.values.size))
                hasGeomagnetic = true
                hasGravity && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)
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

        val rawDeg = ((Math.toDegrees(orientationAngles[0].toDouble()).toFloat()) + 360f) % 360f
        val prev = smoothedAzimuth
        val filtered = if (prev == null) {
            rawDeg
        } else {
            var delta = rawDeg - prev
            if (delta > 180f) delta -= 360f
            if (delta < -180f) delta += 360f
            if (abs(delta) < 0.35f) prev else ((prev + delta * 0.18f) + 360f) % 360f
        }
        smoothedAzimuth = filtered

        _state.value = CompassState(
            active = true,
            available = true,
            azimuthDegrees = filtered,
            statusMessage = "Sensor activo. Gira el dispositivo para orientarte.",
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        if (!_state.value.active) return
        if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD && accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE) {
            _state.value = _state.value.copy(
                statusMessage = "Precisión baja: mueve el teléfono formando un 8 para calibrar.",
            )
        }
    }
}
