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
 * Repository for sensor data using TYPE_LINEAR_ACCELERATION and TYPE_GRAVITY
 * Emits sensor data with both linear acceleration and gravity
 */
class SensorRepository(private val context: Context) {
    private val sensorManager: SensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val linearAccelSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
    
    private val gravitySensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)

    /**
     * Sensor data containing both linear acceleration sample and gravity vector
     */
    data class SensorData(
        val sample: SensorSample,
        val gravityX: Float,
        val gravityY: Float,
        val gravityZ: Float
    )

    /**
     * Flow of sensor samples with gravity data
     */
    fun getSensorFlow(): Flow<SensorData> = callbackFlow {
        if (linearAccelSensor == null || gravitySensor == null) {
            close()
            return@callbackFlow
        }

        var currentGravity = Triple(0f, 0f, 0f)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                when (event?.sensor?.type) {
                    Sensor.TYPE_LINEAR_ACCELERATION -> {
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
                        
                        val (gx, gy, gz) = currentGravity
                        trySend(SensorData(sample, gx, gy, gz))
                    }
                    Sensor.TYPE_GRAVITY -> {
                        currentGravity = Triple(
                            event.values[0],
                            event.values[1],
                            event.values[2]
                        )
                    }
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
        
        sensorManager.registerListener(
            listener,
            gravitySensor,
            SensorManager.SENSOR_DELAY_GAME
        )

        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }
}

