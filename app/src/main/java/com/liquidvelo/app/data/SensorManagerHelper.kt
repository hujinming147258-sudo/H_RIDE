package com.liquidvelo.app.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.sqrt

data class GForceData(
    val gX: Float = 0f,
    val gY: Float = 0f,
    val gZ: Float = 1f,
    val totalG: Float = 1f,
    val peakG: Float = 1f,
    val isStationary: Boolean = true,
    val baroAltitudeM: Double? = null
)

class SensorManagerHelper(context: Context) : SensorEventListener {
    private val sensorManager: SensorManager? =
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val barometer: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_PRESSURE)

    private val _gForceFlow = MutableStateFlow(GForceData())
    val gForceFlow: StateFlow<GForceData> = _gForceFlow.asStateFlow()

    private var peakGRecorded: Float = 1.0f
    private val gravityStandard: Float = 9.80665f
    private var filteredGx: Float = 0f
    private var filteredGy: Float = 0f
    private var filteredGz: Float = 1.0f
    private var filteredTotalG: Float = 1.0f
    private var smoothedDynamicDeviation: Float = 0f
    private var smoothedPressureHpa: Float? = null
    private var currentBaroAlt: Double? = null

    fun startListening() {
        peakGRecorded = 1.0f
        smoothedDynamicDeviation = 0f
        accelerometer?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        barometer?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    fun stopListening() {
        try {
            sensorManager?.unregisterListener(this)
        } catch (t: Throwable) {
            t.printStackTrace()
        }
    }

    fun resetPeak() {
        peakGRecorded = 1.0f
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                val gx = event.values[0] / gravityStandard
                val gy = event.values[1] / gravityStandard
                val gz = event.values[2] / gravityStandard
                val totalG = sqrt(gx * gx + gy * gy + gz * gz)

                filteredGx += (gx - filteredGx) * 0.4f
                filteredGy += (gy - filteredGy) * 0.4f
                filteredGz += (gz - filteredGz) * 0.4f
                filteredTotalG += if (totalG > filteredTotalG) {
                    (totalG - filteredTotalG) * 0.85f
                } else {
                    (totalG - filteredTotalG) * 0.32f
                }

                val deviation = abs(totalG - 1.0f)
                smoothedDynamicDeviation += (deviation - smoothedDynamicDeviation) * 0.1f

                if (totalG > peakGRecorded) {
                    peakGRecorded = totalG
                }

                _gForceFlow.value = GForceData(
                    gX = filteredGx,
                    gY = filteredGy,
                    gZ = filteredGz,
                    totalG = filteredTotalG,
                    peakG = peakGRecorded,
                    isStationary = smoothedDynamicDeviation < 0.015f,
                    baroAltitudeM = currentBaroAlt
                )
            }

            Sensor.TYPE_PRESSURE -> {
                val rawHpa = event.values[0]
                if (rawHpa !in 300.0f..1100.0f) return
                val smoothed = smoothedPressureHpa?.let { prev ->
                    prev + (rawHpa - prev) * 0.12f
                } ?: rawHpa
                smoothedPressureHpa = smoothed
                currentBaroAlt = SensorManager.getAltitude(SensorManager.PRESSURE_STANDARD_ATMOSPHERE, smoothed).toDouble()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
