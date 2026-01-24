package com.jerkly.detector.processing

import kotlin.math.sqrt

/**
 * Detects when the sensor system has reached a steady state by monitoring
 * jerk variance over a sliding window. Large startup transients (phone pickup,
 * initial sensor noise) will cause high variance that settles as the system stabilizes.
 */
class SteadyStateDetector(
    private val windowSize: Int = 50,
    private val varianceThreshold: Double = 100.0 // m/s³ squared
) {
    private val recentMagnitudes = ArrayDeque<Double>(windowSize)
    private var isStable: Boolean = false
    
    /**
     * Add a jerk sample and update stability status
     * @param jerk The directional jerk measurement
     * @return true if system is now stable
     */
    fun addSample(jerk: DirectionalJerk): Boolean {
        // Calculate total jerk magnitude
        val magnitude = sqrt(
            jerk.vertical * jerk.vertical +
            jerk.longitudinal * jerk.longitudinal +
            jerk.lateral * jerk.lateral
        )
        
        // Add to sliding window
        recentMagnitudes.addLast(magnitude)
        if (recentMagnitudes.size > windowSize) {
            recentMagnitudes.removeFirst()
        }
        
        // Need full window before checking stability
        if (recentMagnitudes.size < windowSize) {
            return false
        }
        
        // Calculate variance
        val variance = calculateVariance()
        isStable = variance < varianceThreshold
        
        return isStable
    }
    
    /**
     * Check if the system has reached steady state
     */
    fun isStable(): Boolean = isStable
    
    /**
     * Get progress towards stability (0.0 to 1.0)
     * Based on samples collected relative to window size
     */
    fun getProgress(): Float {
        return (recentMagnitudes.size.toFloat() / windowSize).coerceIn(0f, 1f)
    }
    
    /**
     * Get a user-friendly status message
     */
    fun getStatusMessage(): String {
        return when {
            recentMagnitudes.size < windowSize -> {
                val percent = (getProgress() * 100).toInt()
                "Stabilizing sensors... $percent%"
            }
            !isStable -> "Waiting for stable readings..."
            else -> "Ready"
        }
    }
    
    private fun calculateVariance(): Double {
        if (recentMagnitudes.isEmpty()) return Double.MAX_VALUE
        
        val mean = recentMagnitudes.average()
        val sumSquaredDiffs = recentMagnitudes.sumOf { (it - mean) * (it - mean) }
        return sumSquaredDiffs / recentMagnitudes.size
    }
    
    /**
     * Reset the detector for a new trip
     */
    fun reset() {
        recentMagnitudes.clear()
        isStable = false
    }
}

