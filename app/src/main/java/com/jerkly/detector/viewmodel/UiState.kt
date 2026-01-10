package com.jerkly.detector.viewmodel

import com.jerkly.detector.processing.PhoneOrientation
import com.jerkly.detector.processing.TopJerkTracker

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
    val phoneOrientation: PhoneOrientation = PhoneOrientation.VERTICAL
) {
    companion object {
        fun initial() = UiState()
    }
}

