package com.jerkly.detector.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jerkly.detector.processing.MotionProcessor
import com.jerkly.detector.processing.TripStats
import com.jerkly.detector.sensors.SensorRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TripViewModel(application: Application) : AndroidViewModel(application) {
    private val sensorRepository = SensorRepository(application)
    private val motionProcessor = MotionProcessor()
    private val tripStats = TripStats()

    private val _uiState = MutableStateFlow(UiState.initial())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private var processingJob: Job? = null
    private var lastUpdateTimestamp: Long = 0L
    private val uiUpdateThrottleMs = 100L // 10Hz

    /**
     * Start trip monitoring
     */
    fun startTrip() {
        if (_uiState.value.isRunning) return

        // Reset all processors
        motionProcessor.reset()
        tripStats.reset()

        val startTime = System.nanoTime()
        tripStats.startTrip(startTime)
        lastUpdateTimestamp = startTime

        _uiState.update { it.copy(isRunning = true) }

        // Start processing sensor flow
        processingJob = viewModelScope.launch {
            sensorRepository.getSensorFlow().collect { sample ->
                processSample(sample)
            }
        }
    }

    /**
     * Stop trip monitoring
     */
    fun stopTrip() {
        if (!_uiState.value.isRunning) return

        processingJob?.cancel()
        processingJob = null

        _uiState.update { it.copy(isRunning = false) }
    }

    /**
     * Update sensitivity setting
     */
    fun setSensitivity(sensitivity: Double) {
        _uiState.update { it.copy(sensitivity = sensitivity.coerceIn(1.0, 10.0)) }
    }

    /**
     * Process a sensor sample
     */
    private fun processSample(sample: com.jerkly.detector.sensors.SensorSample) {
        // Process motion to get jerk
        val jerkResult = motionProcessor.process(sample)

        // Throttle UI updates to ~10Hz
        val currentTime = System.nanoTime()
        
        // Record jerk sample for visualization (not used for scoring)
        tripStats.recordJerkSample(currentTime, jerkResult.jerkMag)
        
        // Record acceleration for average calculation
        tripStats.recordAcceleration(sample.aMag)

        val timeSinceLastUpdate = (currentTime - lastUpdateTimestamp) / 1_000_000L
        if (timeSinceLastUpdate >= uiUpdateThrottleMs) {
            // Use System.nanoTime() for elapsed time calculation (consistent with startTimestampNs)
            updateUiState(currentTime, jerkResult.jerkRms)
            lastUpdateTimestamp = currentTime
        }
    }

    /**
     * Update UI state from current trip stats
     */
    private fun updateUiState(currentTimestampNs: Long, jerkRms: Double) {
        val elapsedSeconds = tripStats.getElapsedSeconds(currentTimestampNs)
        val sensitivity = _uiState.value.sensitivity
        val score = tripStats.getScore(currentTimestampNs, jerkRms, sensitivity)

        // Map jerkRms to smoothness (0..1): smoothness = 1 / (1 + jerkRms / 2.0)
        val smoothness = 1.0 / (1.0 + jerkRms / 2.0)

        // Convert recent jerk samples to events for visualization
        val recentJerkSamples = tripStats.getRecentJerkSamples()
        val recentEvents = recentJerkSamples.map { (timestamp, magnitude) ->
            com.jerkly.detector.processing.Event(
                type = com.jerkly.detector.processing.EventType.JERK,
                timestampNs = timestamp,
                severity = magnitude
            )
        }

        val averageAccel = tripStats.getAverageAcceleration()

        _uiState.update { state ->
            state.copy(
                score = score,
                smoothness = smoothness.coerceIn(0.0, 1.0),
                elapsedSeconds = elapsedSeconds,
                eventCounts = emptyMap(), // No event counts in continuous mode
                recentEvents = recentEvents,
                tripStartTimestampNs = tripStats.getStartTimestampNs(),
                averageAcceleration = averageAccel
            )
        }
    }
}

