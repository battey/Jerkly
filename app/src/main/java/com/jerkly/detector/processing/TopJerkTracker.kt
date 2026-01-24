package com.jerkly.detector.processing

import com.jerkly.detector.viewmodel.MeasurementMode

/**
 * Tracks the top 10 largest jerk events in each direction.
 * Supports two modes:
 * - TRIP: Tracks top 10 across entire trip (no time-based pruning)
 * - CONTINUOUS: Tracks top 10 from the last 60 seconds only
 */
class TopJerkTracker {
    private val topVertical = mutableListOf<JerkEvent>()
    private val topLongitudinal = mutableListOf<JerkEvent>()
    private val topLateral = mutableListOf<JerkEvent>()
    private val maxEvents = 10
    
    var mode: MeasurementMode = MeasurementMode.TRIP
    
    companion object {
        /** Window duration for continuous mode (60 seconds in nanoseconds) */
        const val CONTINUOUS_WINDOW_NS = 60_000_000_000L
    }

    data class JerkEvent(
        val timestampNs: Long,
        val magnitude: Double,  // Absolute value of jerk (m/s³)
        val direction: Direction
    )

    enum class Direction {
        VERTICAL,
        LONGITUDINAL,
        LATERAL
    }

    /**
     * Record a jerk event if it's large enough to be in top 10
     */
    fun recordJerk(jerk: DirectionalJerk, timestampNs: Long) {
        // Record vertical jerks
        val absVertical = kotlin.math.abs(jerk.vertical)
        if (absVertical > 0.1) { // Threshold to filter noise
            addEvent(topVertical, JerkEvent(timestampNs, absVertical, Direction.VERTICAL))
        }

        // Record longitudinal jerks
        val absLongitudinal = kotlin.math.abs(jerk.longitudinal)
        if (absLongitudinal > 0.1) {
            addEvent(topLongitudinal, JerkEvent(timestampNs, absLongitudinal, Direction.LONGITUDINAL))
        }

        // Record lateral jerks
        val absLateral = kotlin.math.abs(jerk.lateral)
        if (absLateral > 0.1) {
            addEvent(topLateral, JerkEvent(timestampNs, absLateral, Direction.LATERAL))
        }
    }

    private fun addEvent(list: MutableList<JerkEvent>, event: JerkEvent) {
        list.add(event)
        // Sort by magnitude descending and keep top 10
        list.sortByDescending { it.magnitude }
        if (list.size > maxEvents) {
            list.removeAt(maxEvents)
        }
    }
    
    /**
     * Prune events older than the continuous window.
     * Call this periodically when in CONTINUOUS mode.
     */
    fun pruneOldEvents(currentTimestampNs: Long) {
        if (mode != MeasurementMode.CONTINUOUS) return
        
        val cutoffTime = currentTimestampNs - CONTINUOUS_WINDOW_NS
        topVertical.removeAll { it.timestampNs < cutoffTime }
        topLongitudinal.removeAll { it.timestampNs < cutoffTime }
        topLateral.removeAll { it.timestampNs < cutoffTime }
    }

    fun getTopVertical(): List<JerkEvent> = topVertical.toList()
    fun getTopLongitudinal(): List<JerkEvent> = topLongitudinal.toList()
    fun getTopLateral(): List<JerkEvent> = topLateral.toList()

    fun reset() {
        topVertical.clear()
        topLongitudinal.clear()
        topLateral.clear()
    }
}
