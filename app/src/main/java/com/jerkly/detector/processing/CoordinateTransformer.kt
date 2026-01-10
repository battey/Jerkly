package com.jerkly.detector.processing

import kotlin.math.*

/**
 * Transforms acceleration from phone coordinates to car coordinates
 * Uses gravity to identify vertical axis
 */
class CoordinateTransformer {
    private var gravityX = 0f
    private var gravityY = 0f
    private var gravityZ = 0f
    
    // Current phone orientation
    var orientation: PhoneOrientation = PhoneOrientation.VERTICAL
    
    // Car coordinate system:
    // - Vertical: Up/Down (gravity-aligned)
    // - Longitudinal: Forward/Backward (car's forward direction)
    // - Lateral: Left/Right (car's sideways direction)
    
    /**
     * Update gravity vector (from TYPE_GRAVITY sensor)
     */
    fun updateGravity(gx: Float, gy: Float, gz: Float) {
        // Apply low-pass filter for stability
        val alpha = 0.8f
        gravityX = alpha * gravityX + (1 - alpha) * gx
        gravityY = alpha * gravityY + (1 - alpha) * gy
        gravityZ = alpha * gravityZ + (1 - alpha) * gz
    }
    
    /**
     * Transform acceleration from phone coordinates to car coordinates
     * Returns: (vertical, longitudinal, lateral) in m/s²
     */
    fun transformAcceleration(ax: Float, ay: Float, az: Float): Triple<Float, Float, Float> {
        // Normalize gravity vector
        val gravityMag = sqrt(gravityX * gravityX + gravityY * gravityY + gravityZ * gravityZ)
        if (gravityMag < 0.1f) {
            // Gravity not calibrated yet, return phone coordinates
            return Triple(az, ax, ay) // Default assumption
        }
        
        val gxNorm = gravityX / gravityMag
        val gyNorm = gravityY / gravityMag
        val gzNorm = gravityZ / gravityMag
        
        // Vertical component: projection onto gravity vector
        val vertical = ax * gxNorm + ay * gyNorm + az * gzNorm
        
        // For longitudinal/lateral, we need to project onto plane perpendicular to gravity
        // Remove vertical component from acceleration
        val axHorizontal = ax - vertical * gxNorm
        val ayHorizontal = ay - vertical * gyNorm
        val azHorizontal = az - vertical * gzNorm
        
        // The axis mapping depends on phone orientation:
        // Both orientations assume portrait mode with top of phone pointing forward
        val (longitudinal, lateral) = when (orientation) {
            PhoneOrientation.VERTICAL -> {
                // Phone screen facing driver, top pointing forward
                // Phone Y-axis points forward, but mounted such that -Y is forward direction
                // X-axis is lateral (perpendicular to forward)
                Pair(-ayHorizontal, axHorizontal)
            }
            PhoneOrientation.HORIZONTAL -> {
                // Phone flat (screen up), top pointing forward
                // Phone Y-axis points forward (+Y is forward direction)
                // X-axis is lateral (right side of phone)
                Pair(ayHorizontal, axHorizontal)
            }
        }
        
        return Triple(vertical, longitudinal, lateral)
    }
    
    /**
     * Check if gravity is calibrated (has valid reading)
     */
    fun isCalibrated(): Boolean {
        val gravityMag = sqrt(gravityX * gravityX + gravityY * gravityY + gravityZ * gravityZ)
        return gravityMag > 9.0f // Should be ~9.8 m/s²
    }
}

