package com.its7ire.flasher.data.audio

/**
 * Hardware safety gate enforcing a minimum cooldown between rear torch ON pulses
 * so rapid audio beats cannot overheat or stall the camera flash driver.
 */
class TorchCooldownGate(
    private val minCooldownMs: Long = DEFAULT_MIN_COOLDOWN_MS,
    private val maxPulseOnMs: Long = DEFAULT_MAX_PULSE_ON_MS
) {
    private var lastTriggerMs: Long = -minCooldownMs

    fun shouldTrigger(nowMs: Long, isBeat: Boolean): Boolean {
        if (!isBeat) return false
        if (nowMs - lastTriggerMs < minCooldownMs) return false
        lastTriggerMs = nowMs
        return true
    }

    fun shouldTurnOff(nowMs: Long, currentlyOn: Boolean): Boolean {
        if (!currentlyOn) return false
        return nowMs - lastTriggerMs >= maxPulseOnMs
    }

    fun reset() {
        lastTriggerMs = -minCooldownMs
    }

    companion object {
        const val DEFAULT_MIN_COOLDOWN_MS = 80L
        const val DEFAULT_MAX_PULSE_ON_MS = 65L
    }
}
