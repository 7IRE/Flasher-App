package com.its7ire.flasher.domain

import kotlin.math.roundToLong

/**
 * Single timed lighting step reusable across Strobe, SOS, Morse, and Custom Sequencer modes.
 */
data class TimedStep(
    val isOn: Boolean,
    val durationMs: Long
)

/**
 * Represents a preset strobe option displayed in the UI.
 */
data class StrobePreset(
    val label: String,
    val frequencyHz: Float
)

/**
 * Single source of truth for flashlight operating modes.
 */
sealed interface FlashMode {
    data object Off : FlashMode
    data object Steady : FlashMode

    data class Strobe(
        val frequencyHz: Float = DEFAULT_FREQUENCY_HZ,
        val dutyCycle: Float = DEFAULT_DUTY_CYCLE
    ) : FlashMode {
        val safeFrequencyHz: Float
            get() = frequencyHz.coerceIn(MIN_FREQUENCY_HZ, MAX_FREQUENCY_HZ)

        val safeDutyCycle: Float
            get() = dutyCycle.coerceIn(MIN_DUTY_CYCLE, MAX_DUTY_CYCLE)

        /**
         * Total cycle period in milliseconds derived from [safeFrequencyHz].
         */
        val cyclePeriodMs: Long
            get() = (1_000f / safeFrequencyHz).roundToLong().coerceAtLeast(MIN_HALF_CYCLE_MS * 2)

        /**
         * LED ON duration in milliseconds, clamped to a safe hardware floor.
         */
        fun onDurationMs(): Long {
            val raw = (cyclePeriodMs * safeDutyCycle).roundToLong()
            return raw.coerceIn(MIN_HALF_CYCLE_MS, cyclePeriodMs - MIN_HALF_CYCLE_MS)
        }

        /**
         * LED OFF duration in milliseconds, clamped to a safe hardware floor.
         */
        fun offDurationMs(): Long {
            return (cyclePeriodMs - onDurationMs()).coerceAtLeast(MIN_HALF_CYCLE_MS)
        }

        /**
         * Builds the repeating ON/OFF step sequence for this strobe configuration.
         */
        fun toSteps(): List<TimedStep> = listOf(
            TimedStep(isOn = true, durationMs = onDurationMs()),
            TimedStep(isOn = false, durationMs = offDurationMs())
        )

        /**
         * Frequencies above 3 Hz carry heightened photosensitive seizure risk.
         */
        val isPhotosensitiveRisk: Boolean
            get() = safeFrequencyHz > PHOTOSENSITIVE_WARNING_HZ

        companion object {
            const val MIN_FREQUENCY_HZ = 0.5f
            const val MAX_FREQUENCY_HZ = 10.0f
            const val DEFAULT_FREQUENCY_HZ = 1.25f
            const val MIN_DUTY_CYCLE = 0.1f
            const val MAX_DUTY_CYCLE = 0.9f
            const val DEFAULT_DUTY_CYCLE = 0.5f
            const val MIN_HALF_CYCLE_MS = 50L
            const val PHOTOSENSITIVE_WARNING_HZ = 3.0f
        }
    }

    companion object {
        /**
         * Presets mirroring legacy V1.0 speeds (1000ms..50ms half-cycles) with explicit Hz labels.
         */
        val strobePresets: List<StrobePreset> = listOf(
            StrobePreset(label = "1", frequencyHz = 0.5f),
            StrobePreset(label = "2", frequencyHz = 0.625f),
            StrobePreset(label = "3", frequencyHz = 1.25f),
            StrobePreset(label = "4", frequencyHz = 2.5f),
            StrobePreset(label = "5", frequencyHz = 5.0f),
            StrobePreset(label = "6", frequencyHz = 10.0f)
        )
    }
}
