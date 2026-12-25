package com.its7ire.flasher.domain

/**
 * Computes strobe frequency in Hz from repeated user taps without requiring microphone permission.
 * Automatically resets the tap history after [resetAfterIdleMs] of inactivity.
 */
class TapTempoCalculator(
    private val maxSamples: Int = 5,
    private val resetAfterIdleMs: Long = 2_500L,
    private val minHz: Float = FlashMode.Strobe.MIN_FREQUENCY_HZ,
    private val maxHz: Float = FlashMode.Strobe.MAX_FREQUENCY_HZ
) {
    private val tapTimestamps = ArrayDeque<Long>()

    /**
     * Records a tap at [timestampMs] and returns the computed frequency in Hz,
     * or `null` if fewer than 2 taps exist in the current burst.
     */
    fun recordTap(timestampMs: Long): Float? {
        val last = tapTimestamps.lastOrNull()
        if (last != null && (timestampMs - last > resetAfterIdleMs || timestampMs < last)) {
            tapTimestamps.clear()
        }

        tapTimestamps.addLast(timestampMs)
        while (tapTimestamps.size > maxSamples) {
            tapTimestamps.removeFirst()
        }

        if (tapTimestamps.size < 2) return null

        var totalIntervalMs = 0L
        for (i in 1 until tapTimestamps.size) {
            totalIntervalMs += tapTimestamps[i] - tapTimestamps[i - 1]
        }
        val avgIntervalMs = totalIntervalMs.toFloat() / (tapTimestamps.size - 1)
        if (avgIntervalMs <= 0f) return null

        return (1_000f / avgIntervalMs).coerceIn(minHz, maxHz)
    }

    fun reset() {
        tapTimestamps.clear()
    }
}
