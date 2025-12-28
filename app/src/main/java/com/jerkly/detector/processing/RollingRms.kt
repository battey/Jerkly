package com.jerkly.detector.processing

import kotlin.math.sqrt

/**
 * Efficient rolling RMS calculator using a ring buffer
 * Maintains a window of recent values and computes RMS
 */
class RollingRms(private val windowSize: Int) {
    private val buffer = DoubleArray(windowSize)
    private var index = 0
    private var count = 0
    private var sumSquares = 0.0

    /**
     * Add a new value to the buffer and return updated RMS
     */
    fun add(value: Double): Double {
        val oldValue = buffer[index]
        buffer[index] = value

        sumSquares -= oldValue * oldValue
        sumSquares += value * value

        index = (index + 1) % windowSize
        if (count < windowSize) {
            count++
        }

        return rms()
    }

    /**
     * Get current RMS value
     */
    fun rms(): Double {
        if (count == 0) return 0.0
        return sqrt(sumSquares / count)
    }

    /**
     * Reset the buffer
     */
    fun reset() {
        buffer.fill(0.0)
        index = 0
        count = 0
        sumSquares = 0.0
    }
}

