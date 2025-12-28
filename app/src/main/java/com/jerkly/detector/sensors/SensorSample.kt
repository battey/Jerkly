package com.jerkly.detector.sensors

/**
 * Raw sensor sample from TYPE_LINEAR_ACCELERATION
 * @param timestampNs Timestamp in nanoseconds
 * @param ax Linear acceleration X (m/s²)
 * @param ay Linear acceleration Y (m/s²)
 * @param az Linear acceleration Z (m/s²)
 */
data class SensorSample(
    val timestampNs: Long,
    val ax: Double,
    val ay: Double,
    val az: Double
) {
    /**
     * Computed magnitude: sqrt(ax² + ay² + az²)
     */
    val aMag: Double
        get() = kotlin.math.sqrt(ax * ax + ay * ay + az * az)
}

