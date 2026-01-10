package com.jerkly.detector.processing

/**
 * Processes jerk in each direction separately
 */
class DirectionalJerkProcessor(
    private val smoothingAlpha: Double = 0.2
) {
    private var prevVertical: Double = 0.0
    private var prevLongitudinal: Double = 0.0
    private var prevLateral: Double = 0.0
    private var prevTimestampNs: Long = 0L
    private var isInitialized: Boolean = false

    /**
     * Process acceleration components and return jerk in each direction
     */
    fun process(
        vertical: Float,
        longitudinal: Float,
        lateral: Float,
        timestampNs: Long
    ): DirectionalJerk {
        if (!isInitialized) {
            prevVertical = vertical.toDouble()
            prevLongitudinal = longitudinal.toDouble()
            prevLateral = lateral.toDouble()
            prevTimestampNs = timestampNs
            isInitialized = true
            return DirectionalJerk(0.0, 0.0, 0.0)
        }

        val dtNs = timestampNs - prevTimestampNs
        val dtSeconds = dtNs / 1_000_000_000.0

        // Apply smoothing
        val vSmooth = prevVertical + smoothingAlpha * (vertical.toDouble() - prevVertical)
        val lSmooth = prevLongitudinal + smoothingAlpha * (longitudinal.toDouble() - prevLongitudinal)
        val latSmooth = prevLateral + smoothingAlpha * (lateral.toDouble() - prevLateral)

        // Calculate jerk: d(accel)/dt
        val jerkVertical = if (dtSeconds > 0.0) {
            (vSmooth - prevVertical) / dtSeconds
        } else 0.0

        val jerkLongitudinal = if (dtSeconds > 0.0) {
            (lSmooth - prevLongitudinal) / dtSeconds
        } else 0.0

        val jerkLateral = if (dtSeconds > 0.0) {
            (latSmooth - prevLateral) / dtSeconds
        } else 0.0

        prevVertical = vSmooth
        prevLongitudinal = lSmooth
        prevLateral = latSmooth
        prevTimestampNs = timestampNs

        return DirectionalJerk(jerkVertical, jerkLongitudinal, jerkLateral)
    }

    fun reset() {
        prevVertical = 0.0
        prevLongitudinal = 0.0
        prevLateral = 0.0
        prevTimestampNs = 0L
        isInitialized = false
    }
}

data class DirectionalJerk(
    val vertical: Double,      // m/s³ (positive = up, negative = down)
    val longitudinal: Double,  // m/s³ (positive = forward, negative = backward)
    val lateral: Double        // m/s³ (positive = right, negative = left)
)

