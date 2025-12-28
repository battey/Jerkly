package com.jerkly.detector.processing

import com.jerkly.detector.sensors.SensorSample

/**
 * Processes sensor samples to compute jerk and maintain rolling RMS
 */
class MotionProcessor(
    private val smoothingAlpha: Double = 0.2,
    private val rmsWindowSize: Int = 500 // ~10s at 50Hz
) {
    private var prevASmooth: Double = 0.0
    private var prevTimestampNs: Long = 0L
    private var isInitialized: Boolean = false
    private val rollingRms = RollingRms(rmsWindowSize)

    /**
     * Process a sensor sample and return jerk magnitude and RMS
     */
    fun process(sample: SensorSample): JerkResult {
        val aMag = sample.aMag
        val timestampNs = sample.timestampNs

        if (!isInitialized) {
            prevASmooth = aMag
            prevTimestampNs = timestampNs
            isInitialized = true
            return JerkResult(jerkMag = 0.0, jerkRms = 0.0)
        }

        // Apply exponential smoothing
        val aSmooth = prevASmooth + smoothingAlpha * (aMag - prevASmooth)

        // Calculate jerk: d(aSmooth)/dt
        val dtNs = timestampNs - prevTimestampNs
        val dtSeconds = dtNs / 1_000_000_000.0

        val jerkMag = if (dtSeconds > 0.0) {
            (aSmooth - prevASmooth) / dtSeconds
        } else {
            0.0
        }

        // Update rolling RMS
        val jerkRms = rollingRms.add(kotlin.math.abs(jerkMag))

        // Update state
        prevASmooth = aSmooth
        prevTimestampNs = timestampNs

        return JerkResult(jerkMag = jerkMag, jerkRms = jerkRms)
    }

    /**
     * Reset processor state
     */
    fun reset() {
        prevASmooth = 0.0
        prevTimestampNs = 0L
        isInitialized = false
        rollingRms.reset()
    }
}

/**
 * Result from motion processing
 */
data class JerkResult(
    val jerkMag: Double,
    val jerkRms: Double
)

