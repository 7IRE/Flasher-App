package com.its7ire.flasher.data.audio

import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Snapshot emitted by the real-time audio analyzer (RAM-only, zero persistence).
 */
data class MicSyncSample(
    val level: Float = 0f,
    val lowEnergy: Float = 0f,
    val midEnergy: Float = 0f,
    val highEnergy: Float = 0f,
    val isBeat: Boolean = false
)

/**
 * Lightweight, zero-dependency PCM energy + adaptive onset/beat detector.
 * Uses simple single-pole IIR filters to split bass/mid/high energy without FFT allocations.
 */
class BeatDetector(
    private val noiseFloorAlpha: Float = 0.08f,
    private val lowPassAlpha: Float = 0.12f,
    private val midPassAlpha: Float = 0.45f
) {
    private var adaptiveFloor = 0.01f
    private var lowState = 0f
    private var midState = 0f
    private var smoothedLevel = 0f
    private var prevAboveThreshold = false

    fun processFrame(
        samples: ShortArray,
        length: Int = samples.size,
        sensitivity: Float = 0.6f,
        threshold: Float = 0.25f,
        smoothing: Float = 0.35f
    ): MicSyncSample {
        if (length <= 0) return MicSyncSample()

        val gain = 1f + sensitivity.coerceIn(0f, 1f) * 4f
        var sumSq = 0.0
        var lowSumSq = 0.0
        var midSumSq = 0.0
        var highSumSq = 0.0

        for (i in 0 until length) {
            val s = samples[i] / 32_768f
            sumSq += (s * s)

            lowState += lowPassAlpha * (s - lowState)
            midState += midPassAlpha * (s - midState)
            val low = lowState
            val mid = midState - lowState
            val high = s - midState

            lowSumSq += (low * low)
            midSumSq += (mid * mid)
            highSumSq += (high * high)
        }

        val invN = 1.0 / length
        val rawRms = sqrt(sumSq * invN).toFloat()
        val lowRms = (sqrt(lowSumSq * invN).toFloat() * gain * 1.4f).coerceIn(0f, 1f)
        val midRms = (sqrt(midSumSq * invN).toFloat() * gain * 1.8f).coerceIn(0f, 1f)
        val highRms = (sqrt(highSumSq * invN).toFloat() * gain * 2.2f).coerceIn(0f, 1f)

        val scaledLevel = (rawRms * gain).coerceIn(0f, 1f)

        // Adaptive noise floor tracks ambient loudness so steady hum doesn't stay stuck ON.
        adaptiveFloor = if (rawRms < adaptiveFloor) {
            adaptiveFloor * 0.7f + rawRms * 0.3f
        } else {
            adaptiveFloor * (1f - noiseFloorAlpha) + rawRms * noiseFloorAlpha
        }

        val decayAlpha = (1f - smoothing.coerceIn(0f, 0.9f)).coerceIn(0.1f, 1f)
        smoothedLevel = if (scaledLevel > smoothedLevel) {
            scaledLevel
        } else {
            smoothedLevel * (1f - decayAlpha) + scaledLevel * decayAlpha
        }

        val dynamicGate = ((adaptiveFloor * gain) * 1.35f + threshold.coerceIn(0.05f, 0.9f) * 0.55f)
            .coerceIn(0.08f, 0.95f)
        val isAbove = scaledLevel >= dynamicGate && rawRms > 0.008f
        val isBeat = isAbove && !prevAboveThreshold && abs(scaledLevel - adaptiveFloor * gain) > 0.04f
        prevAboveThreshold = isAbove

        return MicSyncSample(
            level = smoothedLevel,
            lowEnergy = lowRms,
            midEnergy = midRms,
            highEnergy = highRms,
            isBeat = isBeat
        )
    }

    fun reset() {
        adaptiveFloor = 0.01f
        lowState = 0f
        midState = 0f
        smoothedLevel = 0f
        prevAboveThreshold = false
    }
}
