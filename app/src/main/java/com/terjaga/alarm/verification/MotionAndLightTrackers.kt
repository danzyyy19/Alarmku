package com.terjaga.alarm.verification

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

data class LightReading(
    val lux: Float,
    val targetLux: Float,
    val hasHardwareSensor: Boolean
)

class LightSensorTracker(context: Context) {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val lightSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

    val hasLightSensor: Boolean
        get() = lightSensor != null

    fun observeLight(targetLux: Float = 120f): Flow<LightReading> = callbackFlow {
        val sensor = lightSensor
        if (sensor == null) {
            trySend(LightReading(0f, targetLux, hasHardwareSensor = false))
            awaitClose { }
            return@callbackFlow
        }

        trySend(LightReading(0f, targetLux, hasHardwareSensor = true))

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val lux = event.values.firstOrNull() ?: 0f
                trySend(LightReading(lux, targetLux, hasHardwareSensor = true))
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        awaitClose { sensorManager.unregisterListener(listener) }
    }
}
