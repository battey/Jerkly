package com.jerkly.detector.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jerkly.detector.processing.CoordinateTransformer
import com.jerkly.detector.processing.DirectionalJerkProcessor
import com.jerkly.detector.processing.PhoneOrientation
import com.jerkly.detector.processing.SteadyStateDetector
import com.jerkly.detector.processing.TopJerkTracker
import com.jerkly.detector.sensors.SensorRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TripViewModel(application: Application) : AndroidViewModel(application) {
    private val sensorRepository = SensorRepository(application)
    private val coordinateTransformer = CoordinateTransformer()
    private val directionalJerkProcessor = DirectionalJerkProcessor()
    private val topJerkTracker = TopJerkTracker()
    private val steadyStateDetector = SteadyStateDetector()

    private val _uiState = MutableStateFlow(UiState.initial())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private var processingJob: Job? = null
    private var lastUpdateTimestamp: Long = 0L
    private val uiUpdateThrottleMs = 100L // 10Hz
    private var hasStartedRecording: Boolean = false
    private var isSystemStable: Boolean = false

    /**
     * Set phone orientation for coordinate transformation
     */
    fun setPhoneOrientation(orientation: PhoneOrientation) {
        coordinateTransformer.orientation = orientation
        _uiState.update { it.copy(phoneOrientation = orientation) }
    }

    /**
     * Set measurement mode (Trip or Continuous)
     */
    fun setMeasurementMode(mode: MeasurementMode) {
        topJerkTracker.mode = mode
        _uiState.update { it.copy(measurementMode = mode) }
    }

    /**
     * Start trip monitoring
     */
    fun startTrip() {
        if (_uiState.value.isRunning) return

        // Reset all processors
        coordinateTransformer.updateGravity(0f, 0f, 0f) // Reset
        directionalJerkProcessor.reset()
        topJerkTracker.reset()
        steadyStateDetector.reset()
        hasStartedRecording = false
        isSystemStable = false

        val startTime = System.nanoTime()
        lastUpdateTimestamp = startTime

        _uiState.update { 
            it.copy(
                isRunning = true, 
                tripStartTimestampNs = startTime,
                topVerticalJerks = emptyList(),
                topLongitudinalJerks = emptyList(),
                topLateralJerks = emptyList(),
                isSystemStable = false,
                steadyStateMessage = "Calibrating sensors..."
            ) 
        }

        // Start processing sensor flow
        processingJob = viewModelScope.launch {
            sensorRepository.getSensorFlow().collect { sensorData ->
                processSample(sensorData)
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
     * Process a sensor sample
     */
    private fun processSample(sensorData: SensorRepository.SensorData) {
        // Update gravity
        coordinateTransformer.updateGravity(
            sensorData.gravityX,
            sensorData.gravityY,
            sensorData.gravityZ
        )

        // Transform acceleration to car coordinates
        val (vertical, longitudinal, lateral) = coordinateTransformer.transformAcceleration(
            sensorData.sample.ax.toFloat(),
            sensorData.sample.ay.toFloat(),
            sensorData.sample.az.toFloat()
        )

        // Use current time for consistent timestamp reference (System.nanoTime())
        val currentTimeNs = System.nanoTime()

        // Calculate jerk in each direction
        val jerk = directionalJerkProcessor.process(
            vertical,
            longitudinal,
            lateral,
            currentTimeNs
        )

        // Only record jerks after gravity is calibrated AND system is stable
        if (coordinateTransformer.isCalibrated()) {
            if (!hasStartedRecording) {
                // First calibrated sample: reset jerk processor to avoid transition spike
                directionalJerkProcessor.reset()
                hasStartedRecording = true
            } else if (!isSystemStable) {
                // Check for steady state using variance-based detection
                isSystemStable = steadyStateDetector.addSample(jerk)
                if (isSystemStable) {
                    // System just became stable - reset jerk processor to start fresh
                    directionalJerkProcessor.reset()
                }
            } else {
                // System is stable - now recording
                topJerkTracker.recordJerk(jerk, currentTimeNs)
                
                // Prune old events in continuous mode
                topJerkTracker.pruneOldEvents(currentTimeNs)
            }
        }

        // Throttle UI updates
        val timeSinceLastUpdate = (currentTimeNs - lastUpdateTimestamp) / 1_000_000L
        if (timeSinceLastUpdate >= uiUpdateThrottleMs) {
            updateUiState(currentTimeNs)
            lastUpdateTimestamp = currentTimeNs
        }
    }

    /**
     * Update UI state from current trip stats
     */
    private fun updateUiState(currentTimestampNs: Long) {
        val elapsedSeconds = if (_uiState.value.tripStartTimestampNs > 0) {
            (currentTimestampNs - _uiState.value.tripStartTimestampNs) / 1_000_000_000L
        } else 0L

        // Determine status message based on current state
        val statusMessage = when {
            !coordinateTransformer.isCalibrated() -> "Calibrating sensors..."
            !isSystemStable -> steadyStateDetector.getStatusMessage()
            else -> null
        }

        _uiState.update { state ->
            state.copy(
                elapsedSeconds = elapsedSeconds,
                topVerticalJerks = topJerkTracker.getTopVertical(),
                topLongitudinalJerks = topJerkTracker.getTopLongitudinal(),
                topLateralJerks = topJerkTracker.getTopLateral(),
                isGravityCalibrated = coordinateTransformer.isCalibrated(),
                isSystemStable = isSystemStable,
                steadyStateMessage = statusMessage
            )
        }
    }
}
