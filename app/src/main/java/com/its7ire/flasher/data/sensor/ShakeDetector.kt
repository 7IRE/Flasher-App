package com.its7ire.flasher.data.sensor

import kotlin.math.sqrt

/**
 * Pure-Kotlin double-shake detector (zero Android framework dependency for unit testing).
 * Measures net acceleration magnitude above Earth gravity (~9.81 m/s²).
 */
class ShakeDetector(
    private val shakeThresholdG: Float = 2.3f,
    private val minGapBetweenPeaksMs: Long = 180L,
    private val maxDoubleShakeWindowMs: Long = 750L,
    private val debounceAfterTriggerMs: Long = 1_200L
) {
    private var firstPeakMs: Long = -1L
    private var lastTriggerMs: Long = -debounceAfterTriggerMs

    /**
     * Processes one accelerometer sample `(x, y, z)` in m/s² at [timestampMs].
     * Returns `true` when a valid double-shake gesture completes.
     */
    fun onAcceleration(x: Float, y: Float, z: Float, timestampMs: Long): Boolean {
        val gX = x / GRAVITY_EARTH
        val gY = y / GRAVITY_EARTH
        val gZ = z / GRAVITY_EARTH
        val gForce = sqrt(gX * gX + gY * gY + gZ * gZ)

        if (gForce < shakeThresholdG) return false
        if (timestampMs - lastTriggerMs < debounceAfterTriggerMs) return false

        if (firstPeakMs < 0L || timestampMs - firstPeakMs > maxDoubleShakeWindowMs) {
            firstPeakMs = timestampMs
            return false
        }

        if (timestampMs - firstPeakMs < minGapBetweenPeaksMs) {
            return false
        }

        firstPeakMs = -1L
        lastTriggerMs = timestampMs
        return true
    }

    fun reset() {
        firstPeakMs = -1L
        lastTriggerMs = -debounceAfterTriggerMs
    }

    companion object {
        const val GRAVITY_EARTH = 9.80665f
    }
}
