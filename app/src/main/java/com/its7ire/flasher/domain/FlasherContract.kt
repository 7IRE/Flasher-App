package com.its7ire.flasher.domain

import android.content.Intent

/**
 * Shared constants and intent encoding helpers between [FlasherController] and [FlasherService].
 */
object FlasherContract {
    const val NOTIFICATION_CHANNEL_ID = "flasher_active_channel"
    const val NOTIFICATION_ID = 1001

    const val ACTION_START = "com.its7ire.flasher.action.START"
    const val ACTION_UPDATE_MODE = "com.its7ire.flasher.action.UPDATE_MODE"
    const val ACTION_STOP = "com.its7ire.flasher.action.STOP"

    // App shortcut launcher actions
    const val SHORTCUT_TORCH = "com.its7ire.flasher.shortcut.TORCH"
    const val SHORTCUT_SOS = "com.its7ire.flasher.shortcut.SOS"
    const val SHORTCUT_RGB = "com.its7ire.flasher.shortcut.RGB"
    const val SHORTCUT_MIC_SYNC = "com.its7ire.flasher.shortcut.MIC_SYNC"

    const val EXTRA_MODE_TYPE = "com.its7ire.flasher.extra.MODE_TYPE"
    const val EXTRA_STRENGTH_LEVEL = "com.its7ire.flasher.extra.STRENGTH_LEVEL"
    const val EXTRA_STROBE_HZ = "com.its7ire.flasher.extra.STROBE_HZ"
    const val EXTRA_STROBE_DUTY = "com.its7ire.flasher.extra.STROBE_DUTY"
    const val EXTRA_AUTO_OFF_MS = "com.its7ire.flasher.extra.AUTO_OFF_MS"

    const val EXTRA_MORSE_MESSAGE = "com.its7ire.flasher.extra.MORSE_MESSAGE"
    const val EXTRA_MORSE_WPM = "com.its7ire.flasher.extra.MORSE_WPM"
    const val EXTRA_MORSE_FARNSWORTH = "com.its7ire.flasher.extra.MORSE_FARNSWORTH"
    const val EXTRA_MORSE_LOOP = "com.its7ire.flasher.extra.MORSE_LOOP"
    const val EXTRA_MORSE_PAUSE_MS = "com.its7ire.flasher.extra.MORSE_PAUSE_MS"
    const val EXTRA_MORSE_TARGET = "com.its7ire.flasher.extra.MORSE_TARGET"
    const val EXTRA_MORSE_COLOR = "com.its7ire.flasher.extra.MORSE_COLOR"
    const val EXTRA_MORSE_TONE = "com.its7ire.flasher.extra.MORSE_TONE"
    const val EXTRA_MORSE_HAPTIC = "com.its7ire.flasher.extra.MORSE_HAPTIC"

    const val EXTRA_MIC_TARGET = "com.its7ire.flasher.extra.MIC_TARGET"
    const val EXTRA_MIC_SENSITIVITY = "com.its7ire.flasher.extra.MIC_SENSITIVITY"
    const val EXTRA_MIC_THRESHOLD = "com.its7ire.flasher.extra.MIC_THRESHOLD"
    const val EXTRA_MIC_SMOOTHING = "com.its7ire.flasher.extra.MIC_SMOOTHING"
    const val EXTRA_MIC_PALETTE = "com.its7ire.flasher.extra.MIC_PALETTE"
    const val EXTRA_CUSTOM_STEPS = "com.its7ire.flasher.extra.CUSTOM_STEPS"
    const val EXTRA_CUSTOM_LOOP = "com.its7ire.flasher.extra.CUSTOM_LOOP"

    const val MODE_STEADY = "steady"
    const val MODE_STROBE = "strobe"
    const val MODE_MORSE = "morse"
    const val MODE_MIC_SYNC = "mic_sync"
    const val MODE_CUSTOM = "custom"

    const val WAKE_LOCK_TAG = "Flasher::StrobeWakeLock"
    const val MAX_WAKE_LOCK_TIMEOUT_MS = 60 * 60 * 1_000L

    fun Intent.putFlashMode(mode: FlashMode): Intent = apply {
        when (mode) {
            FlashMode.Off -> removeExtra(EXTRA_MODE_TYPE)
            is FlashMode.Steady -> {
                putExtra(EXTRA_MODE_TYPE, MODE_STEADY)
                if (mode.strengthLevel != null) {
                    putExtra(EXTRA_STRENGTH_LEVEL, mode.strengthLevel)
                } else {
                    removeExtra(EXTRA_STRENGTH_LEVEL)
                }
            }
            is FlashMode.Strobe -> {
                putExtra(EXTRA_MODE_TYPE, MODE_STROBE)
                putExtra(EXTRA_STROBE_HZ, mode.safeFrequencyHz)
                putExtra(EXTRA_STROBE_DUTY, mode.safeDutyCycle)
            }
            is FlashMode.Morse -> {
                putExtra(EXTRA_MODE_TYPE, MODE_MORSE)
                putExtra(EXTRA_MORSE_MESSAGE, mode.config.message)
                putExtra(EXTRA_MORSE_WPM, mode.config.wpm)
                putExtra(EXTRA_MORSE_FARNSWORTH, mode.config.farnsworthEnabled)
                putExtra(EXTRA_MORSE_LOOP, mode.config.loop)
                putExtra(EXTRA_MORSE_PAUSE_MS, mode.config.loopPauseMs)
                putExtra(EXTRA_MORSE_TARGET, mode.config.target.name)
                putExtra(EXTRA_MORSE_COLOR, mode.config.screenColorArgb)
                putExtra(EXTRA_MORSE_TONE, mode.config.audioSidetoneEnabled)
                putExtra(EXTRA_MORSE_HAPTIC, mode.config.hapticEnabled)
            }
            is FlashMode.MicSync -> {
                putExtra(EXTRA_MODE_TYPE, MODE_MIC_SYNC)
                putExtra(EXTRA_MIC_TARGET, mode.config.target.name)
                putExtra(EXTRA_MIC_SENSITIVITY, mode.config.sensitivity)
                putExtra(EXTRA_MIC_THRESHOLD, mode.config.threshold)
                putExtra(EXTRA_MIC_SMOOTHING, mode.config.smoothing)
                putExtra(EXTRA_MIC_PALETTE, mode.config.palette.name)
            }
            is FlashMode.Custom -> {
                putExtra(EXTRA_MODE_TYPE, MODE_CUSTOM)
                putExtra(EXTRA_CUSTOM_STEPS, CustomPattern.encode(mode.steps))
                putExtra(EXTRA_CUSTOM_LOOP, mode.loop)
            }
        }
    }

    fun Intent.readFlashMode(): FlashMode? {
        return when (getStringExtra(EXTRA_MODE_TYPE)) {
            MODE_STEADY -> {
                val strength = if (hasExtra(EXTRA_STRENGTH_LEVEL)) {
                    getIntExtra(EXTRA_STRENGTH_LEVEL, 1).coerceAtLeast(1)
                } else {
                    null
                }
                FlashMode.Steady(strengthLevel = strength)
            }
            MODE_STROBE -> {
                val hz = getFloatExtra(EXTRA_STROBE_HZ, FlashMode.Strobe.DEFAULT_FREQUENCY_HZ)
                val duty = getFloatExtra(EXTRA_STROBE_DUTY, FlashMode.Strobe.DEFAULT_DUTY_CYCLE)
                FlashMode.Strobe(frequencyHz = hz, dutyCycle = duty)
            }
            MODE_MORSE -> {
                val targetName = getStringExtra(EXTRA_MORSE_TARGET) ?: OutputTarget.TORCH.name
                val target = runCatching { OutputTarget.valueOf(targetName) }
                    .getOrDefault(OutputTarget.TORCH)
                FlashMode.Morse(
                    MorseConfig(
                        message = getStringExtra(EXTRA_MORSE_MESSAGE) ?: "SOS",
                        wpm = getIntExtra(EXTRA_MORSE_WPM, 10),
                        farnsworthEnabled = getBooleanExtra(EXTRA_MORSE_FARNSWORTH, false),
                        loop = getBooleanExtra(EXTRA_MORSE_LOOP, true),
                        loopPauseMs = getLongExtra(EXTRA_MORSE_PAUSE_MS, 3_000L),
                        target = target,
                        screenColorArgb = getIntExtra(EXTRA_MORSE_COLOR, 0xFFFFFFFF.toInt()),
                        audioSidetoneEnabled = getBooleanExtra(EXTRA_MORSE_TONE, false),
                        hapticEnabled = getBooleanExtra(EXTRA_MORSE_HAPTIC, false)
                    )
                )
            }
            MODE_MIC_SYNC -> {
                val targetName = getStringExtra(EXTRA_MIC_TARGET) ?: OutputTarget.BOTH.name
                val target = runCatching { OutputTarget.valueOf(targetName) }
                    .getOrDefault(OutputTarget.BOTH)
                val paletteName = getStringExtra(EXTRA_MIC_PALETTE) ?: MicSyncPalette.NEON.name
                val palette = runCatching { MicSyncPalette.valueOf(paletteName) }
                    .getOrDefault(MicSyncPalette.NEON)
                FlashMode.MicSync(
                    MicSyncConfig(
                        target = target,
                        sensitivity = getFloatExtra(EXTRA_MIC_SENSITIVITY, 0.6f),
                        threshold = getFloatExtra(EXTRA_MIC_THRESHOLD, 0.25f),
                        smoothing = getFloatExtra(EXTRA_MIC_SMOOTHING, 0.35f),
                        palette = palette
                    )
                )
            }
            MODE_CUSTOM -> {
                val steps = CustomPattern.decode(getStringExtra(EXTRA_CUSTOM_STEPS))
                    .ifEmpty { CustomPattern.defaultSteps }
                val loop = getBooleanExtra(EXTRA_CUSTOM_LOOP, true)
                FlashMode.Custom(steps = steps, loop = loop)
            }
            else -> null
        }
    }

    fun Intent.putAutoOffMs(autoOffMs: Long?): Intent = apply {
        if (autoOffMs != null && autoOffMs > 0L) {
            putExtra(EXTRA_AUTO_OFF_MS, autoOffMs)
        } else {
            removeExtra(EXTRA_AUTO_OFF_MS)
        }
    }

    fun Intent.readAutoOffMs(): Long? {
        if (!hasExtra(EXTRA_AUTO_OFF_MS)) return null
        val value = getLongExtra(EXTRA_AUTO_OFF_MS, 0L)
        return value.takeIf { it > 0L }
    }
}
