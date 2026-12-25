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

    const val EXTRA_MODE_TYPE = "com.its7ire.flasher.extra.MODE_TYPE"
    const val EXTRA_STROBE_HZ = "com.its7ire.flasher.extra.STROBE_HZ"
    const val EXTRA_STROBE_DUTY = "com.its7ire.flasher.extra.STROBE_DUTY"
    const val EXTRA_AUTO_OFF_MS = "com.its7ire.flasher.extra.AUTO_OFF_MS"

    const val MODE_STEADY = "steady"
    const val MODE_STROBE = "strobe"

    const val WAKE_LOCK_TAG = "Flasher::StrobeWakeLock"
    const val MAX_WAKE_LOCK_TIMEOUT_MS = 60 * 60 * 1_000L // 1 hour safety cap

    fun Intent.putFlashMode(mode: FlashMode): Intent = apply {
        when (mode) {
            FlashMode.Off -> removeExtra(EXTRA_MODE_TYPE)
            FlashMode.Steady -> putExtra(EXTRA_MODE_TYPE, MODE_STEADY)
            is FlashMode.Strobe -> {
                putExtra(EXTRA_MODE_TYPE, MODE_STROBE)
                putExtra(EXTRA_STROBE_HZ, mode.safeFrequencyHz)
                putExtra(EXTRA_STROBE_DUTY, mode.safeDutyCycle)
            }
        }
    }

    fun Intent.readFlashMode(): FlashMode? {
        return when (getStringExtra(EXTRA_MODE_TYPE)) {
            MODE_STEADY -> FlashMode.Steady
            MODE_STROBE -> {
                val hz = getFloatExtra(EXTRA_STROBE_HZ, FlashMode.Strobe.DEFAULT_FREQUENCY_HZ)
                val duty = getFloatExtra(EXTRA_STROBE_DUTY, FlashMode.Strobe.DEFAULT_DUTY_CYCLE)
                FlashMode.Strobe(frequencyHz = hz, dutyCycle = duty)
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
