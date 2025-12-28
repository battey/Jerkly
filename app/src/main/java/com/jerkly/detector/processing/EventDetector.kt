package com.jerkly.detector.processing

/**
 * Event types detected during trip
 */
enum class EventType {
    JERK
}

/**
 * Detected event with timestamp and severity
 */
data class Event(
    val type: EventType,
    val timestampNs: Long,
    val severity: Double
)

/**
 * Detects jerk spike events based on threshold and cooldown
 */
class EventDetector(
    private val jerkSpikeThreshold: Double = 15.0, // m/s³ (increased from 8.0 to reduce sensitivity)
    private val cooldownNs: Long = 1_500_000_000L // 1.5 seconds
) {
    private var lastEventTimestampNs: Long = 0L

    /**
     * Check if a jerk magnitude constitutes an event
     * Returns Event if detected, null otherwise
     */
    fun detectEvent(jerkMag: Double, timestampNs: Long): Event? {
        return detectEventWithThreshold(jerkMag, timestampNs, jerkSpikeThreshold)
    }

    /**
     * Check if a jerk magnitude constitutes an event with custom threshold
     * Returns Event if detected, null otherwise
     */
    fun detectEventWithThreshold(jerkMag: Double, timestampNs: Long, threshold: Double): Event? {
        val absJerk = kotlin.math.abs(jerkMag)

        if (absJerk > threshold) {
            val timeSinceLastEvent = timestampNs - lastEventTimestampNs

            if (timeSinceLastEvent >= cooldownNs || lastEventTimestampNs == 0L) {
                lastEventTimestampNs = timestampNs
                return Event(
                    type = EventType.JERK,
                    timestampNs = timestampNs,
                    severity = absJerk
                )
            }
        }

        return null
    }

    /**
     * Reset detector state
     */
    fun reset() {
        lastEventTimestampNs = 0L
    }
}
