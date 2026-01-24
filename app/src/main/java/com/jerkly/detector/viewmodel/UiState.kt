package com.jerkly.detector.viewmodel

import com.jerkly.detector.processing.PhoneOrientation
import com.jerkly.detector.processing.TopJerkTracker

/**
 * Measurement mode for jerk tracking
 */
enum class MeasurementMode {
    /** Track top 10 jerks across entire trip */
    TRIP,
    /** Track top 10 jerks from the last 60 seconds only */
    CONTINUOUS
}

/**
 * UI state for the trip screen
 */
data class UiState(
    val isRunning: Boolean = false,
    val elapsedSeconds: Long = 0L,
    val tripStartTimestampNs: Long = 0L,
    val topVerticalJerks: List<TopJerkTracker.JerkEvent> = emptyList(),
    val topLongitudinalJerks: List<TopJerkTracker.JerkEvent> = emptyList(),
    val topLateralJerks: List<TopJerkTracker.JerkEvent> = emptyList(),
    val isGravityCalibrated: Boolean = false,
    val phoneOrientation: PhoneOrientation = PhoneOrientation.VERTICAL,
    val measurementMode: MeasurementMode = MeasurementMode.TRIP,
    val isSystemStable: Boolean = false,
    val steadyStateMessage: String? = null
) {
    companion object {
        fun initial() = UiState()
    }
}
