package com.jerkly.detector.processing

/**
 * Manages trip statistics: score based on continuous jerk RMS
 * No discrete event counting - purely continuous smoothness measurement
 */
class TripStats {
    private var startTimestampNs: Long = 0L
    private val recentJerkSamples = mutableListOf<Pair<Long, Double>>() // timestamp, jerk magnitude
    private val maxRecentSamples = 20
    
    // Track acceleration for average calculation
    private var totalAccelMag: Double = 0.0
    private var accelSampleCount: Int = 0

    /**
     * Start a new trip
     */
    fun startTrip(timestampNs: Long) {
        startTimestampNs = timestampNs
        recentJerkSamples.clear()
        totalAccelMag = 0.0
        accelSampleCount = 0
    }

    /**
     * Record a jerk sample for visualization (not used for scoring)
     */
    fun recordJerkSample(timestampNs: Long, jerkMag: Double) {
        // Only keep notable jerks (above a threshold) for visualization
        val absJerk = kotlin.math.abs(jerkMag)
        if (absJerk > 10.0) { // Only show jerks above 10 m/s³ for visualization
            recentJerkSamples.add(Pair(timestampNs, absJerk))
            if (recentJerkSamples.size > maxRecentSamples) {
                recentJerkSamples.removeAt(0)
            }
        }
    }
    
    /**
     * Record an acceleration sample for average calculation
     */
    fun recordAcceleration(accelMag: Double) {
        totalAccelMag += accelMag
        accelSampleCount++
    }
    
    /**
     * Get average acceleration magnitude over the trip (m/s²)
     */
    fun getAverageAcceleration(): Double {
        if (accelSampleCount == 0) return 0.0
        return totalAccelMag / accelSampleCount
    }

    /**
     * Calculate score based purely on continuous jerk RMS
     * Score reflects overall smoothness, not discrete events
     * 
     * @param jerkRms Current rolling RMS of jerk magnitude
     * @param sensitivity Sensitivity multiplier (1-10): higher = more strict scoring
     */
    fun calculateScore(currentTimestampNs: Long, jerkRms: Double, sensitivity: Double): Double {
        if (startTimestampNs == 0L) return 100.0

        val elapsedSeconds = getElapsedSeconds(currentTimestampNs)
        if (elapsedSeconds == 0L) return 100.0

        // Normalize sensitivity: 1-10 maps to 0.5-2.0 multiplier
        // Lower sensitivity (1) = more lenient scoring
        // Higher sensitivity (10) = stricter scoring
        val sensitivityMultiplier = 0.5 + (sensitivity - 1.0) * (1.5 / 9.0) // Maps 1->0.5, 10->2.0

        // Score based on jerk RMS
        // Reference: jerk RMS of 20.0 m/s³ = baseline (10x less sensitive than before)
        // Formula: score = 100 * exp(-jerkRms * sensitivityMultiplier / referenceJerk)
        val referenceJerk = 20.0 // m/s³ - baseline for smooth driving (increased from 2.0)
        val normalizedJerk = jerkRms * sensitivityMultiplier / referenceJerk
        
        // Exponential decay: smooth driving (low jerk) = high score
        // jerkRms=0 → score=100
        // At medium sensitivity (5, multiplier=1.25): jerkRms≈11 m/s³ → score≈50 (requires vigorous shaking)
        // jerkRms=20.0, sensitivity=1 (multiplier=0.5) → score≈61
        // jerkRms=20.0, sensitivity=10 (multiplier=2.0) → score≈37
        val score = 100.0 * kotlin.math.exp(-normalizedJerk)

        return score.coerceIn(0.0, 100.0)
    }

    /**
     * Get current score (clamped to 0..100)
     */
    fun getScore(currentTimestampNs: Long, jerkRms: Double, sensitivity: Double): Double {
        return calculateScore(currentTimestampNs, jerkRms, sensitivity)
    }

    /**
     * Get elapsed time in seconds
     */
    fun getElapsedSeconds(currentTimestampNs: Long): Long {
        if (startTimestampNs == 0L) return 0L
        return (currentTimestampNs - startTimestampNs) / 1_000_000_000L
    }

    /**
     * Get recent jerk samples for visualization
     */
    fun getRecentJerkSamples(): List<Pair<Long, Double>> = recentJerkSamples.toList()

    /**
     * Get trip start timestamp in nanoseconds
     */
    fun getStartTimestampNs(): Long = startTimestampNs

    /**
     * Reset stats
     */
    fun reset() {
        startTimestampNs = 0L
        recentJerkSamples.clear()
        totalAccelMag = 0.0
        accelSampleCount = 0
    }
}

