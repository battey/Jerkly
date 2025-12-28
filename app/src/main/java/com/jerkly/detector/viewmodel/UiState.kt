package com.jerkly.detector.viewmodel

import com.jerkly.detector.processing.Event
import com.jerkly.detector.processing.EventType

/**
 * UI state for the trip screen
 */
data class UiState(
    val isRunning: Boolean = false,
    val score: Double = 100.0,
    val smoothness: Double = 1.0, // 0.0 to 1.0
    val elapsedSeconds: Long = 0L,
    val eventCounts: Map<EventType, Int> = emptyMap(),
    val recentEvents: List<Event> = emptyList(),
    val tripStartTimestampNs: Long = 0L,
    val sensitivity: Double = 5.0, // Sensitivity level (1-10, default 5=medium)
    val averageAcceleration: Double = 0.0 // Average acceleration magnitude (m/s²)
) {
    companion object {
        fun initial() = UiState()
    }
}

