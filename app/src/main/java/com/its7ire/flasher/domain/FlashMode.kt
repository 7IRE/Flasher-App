package com.its7ire.flasher.domain

import kotlin.math.roundToLong

enum class OutputTarget {
    TORCH,
    SCREEN,
    BOTH
}

enum class MicSyncPalette {
    NEON,
    BASS_WARM,
    RAINBOW,
    SINGLE_COLOR
}

data class TimedStep(
    val isOn: Boolean,
    val durationMs: Long
)

data class StrobePreset(
    val label: String,
    val frequencyHz: Float
)

data class MorseConfig(
    val message: String = "SOS",
    val wpm: Int = 10,
    val farnsworthEnabled: Boolean = false,
    val farnsworthExtraMultiplier: Float = 2.0f,
    val loop: Boolean = true,
    val loopPauseMs: Long = 3_000L,
    val target: OutputTarget = OutputTarget.TORCH,
    val screenColorArgb: Int = 0xFFFFFFFF.toInt(),
    val audioSidetoneEnabled: Boolean = false,
    val hapticEnabled: Boolean = false
)

data class MicSyncConfig(
    val target: OutputTarget = OutputTarget.BOTH,
    val sensitivity: Float = 0.6f,
    val threshold: Float = 0.25f,
    val smoothing: Float = 0.35f,
    val palette: MicSyncPalette = MicSyncPalette.NEON
)

data class ScreenRgbConfig(
    val effect: ScreenRgbEffect = ScreenRgbEffect.SOLID,
    val useKelvin: Boolean = false,
    val kelvin: Float = 4_500f,
    val tint: Float = 0f,
    val primaryColorArgb: Int = 0xFF4DA3FF.toInt(),
    val secondaryColorArgb: Int = 0xFFFF6B6B.toInt(),
    val splitPosition: Float = 0.5f,
    val splitVertical: Boolean = false,
    val brightness: Float = 1.0f
)

/**
 * Single source of truth for flashlight and synchronized screen operating modes.
 */
sealed interface FlashMode {
    data object Off : FlashMode

    data class Steady(
        val strengthLevel: Int? = null
    ) : FlashMode

    data class Strobe(
        val frequencyHz: Float = DEFAULT_FREQUENCY_HZ,
        val dutyCycle: Float = DEFAULT_DUTY_CYCLE
    ) : FlashMode {
        val safeFrequencyHz: Float
            get() = frequencyHz.coerceIn(MIN_FREQUENCY_HZ, MAX_FREQUENCY_HZ)

        val safeDutyCycle: Float
            get() = dutyCycle.coerceIn(MIN_DUTY_CYCLE, MAX_DUTY_CYCLE)

        val bpm: Int
            get() = (safeFrequencyHz * 60f).roundToLong().toInt()

        val cyclePeriodMs: Long
            get() = (1_000f / safeFrequencyHz).roundToLong().coerceAtLeast(MIN_HALF_CYCLE_MS * 2)

        fun onDurationMs(): Long {
            val raw = (cyclePeriodMs * safeDutyCycle).roundToLong()
            return raw.coerceIn(MIN_HALF_CYCLE_MS, cyclePeriodMs - MIN_HALF_CYCLE_MS)
        }

        fun offDurationMs(): Long {
            return (cyclePeriodMs - onDurationMs()).coerceAtLeast(MIN_HALF_CYCLE_MS)
        }

        fun toSteps(): List<TimedStep> = listOf(
            TimedStep(isOn = true, durationMs = onDurationMs()),
            TimedStep(isOn = false, durationMs = offDurationMs())
        )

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

    data class Morse(
        val config: MorseConfig = MorseConfig()
    ) : FlashMode

    data class MicSync(
        val config: MicSyncConfig = MicSyncConfig()
    ) : FlashMode

    data class Custom(
        val steps: List<TimedStep> = CustomPattern.defaultSteps,
        val loop: Boolean = true
    ) : FlashMode

    companion object {
        val strobePresets: List<StrobePreset> = listOf(
            StrobePreset(label = "Slow", frequencyHz = 0.5f),
            StrobePreset(label = "Pulse", frequencyHz = 1.0f),
            StrobePreset(label = "Medium", frequencyHz = 2.5f),
            StrobePreset(label = "Fast", frequencyHz = 5.0f),
            StrobePreset(label = "Max", frequencyHz = 8.0f)
        )

        val autoOffOptionsMs: List<Long?> = listOf(
            null,
            60_000L,
            5 * 60_000L,
            15 * 60_000L,
            30 * 60_000L
        )
    }
}
