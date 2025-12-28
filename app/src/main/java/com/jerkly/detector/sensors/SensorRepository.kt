package com.jerkly.detector.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Repository for sensor data using TYPE_LINEAR_ACCELERATION
 * Emits raw Flow<SensorSample> without processing
 */
class SensorRepository(private val context: Context) {
    private val sensorManager: SensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val linearAccelSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)

    /**
     * Flow of raw sensor samples
     */
    fun getSensorFlow(): Flow<SensorSample> = callbackFlow {
        if (linearAccelSensor == null) {
            close()
            return@callbackFlow
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event?.sensor?.type == Sensor.TYPE_LINEAR_ACCELERATION) {
                    val ax = event.values[0].toDouble()
                    val ay = event.values[1].toDouble()
                    val az = event.values[2].toDouble()
                    val timestampNs = event.timestamp

                    val sample = SensorSample(
                        timestampNs = timestampNs,
                        ax = ax,
                        ay = ay,
                        az = az
                    )

                    trySend(sample)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                // Ignore accuracy changes
            }
        }

        sensorManager.registerListener(
            listener,
            linearAccelSensor,
            SensorManager.SENSOR_DELAY_GAME // ~50Hz
        )

        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }
}

