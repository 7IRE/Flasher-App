package com.its7ire.flasher.data.audio

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TorchCooldownGateTest {

    @Test
    fun shouldTrigger_enforcesMinimumCooldown() {
        val gate = TorchCooldownGate(minCooldownMs = 80L, maxPulseOnMs = 50L)

        assertFalse(gate.shouldTrigger(nowMs = 0L, isBeat = false))
        assertTrue(gate.shouldTrigger(nowMs = 100L, isBeat = true))
        assertFalse(gate.shouldTrigger(nowMs = 140L, isBeat = true))
        assertTrue(gate.shouldTrigger(nowMs = 180L, isBeat = true))
    }

    @Test
    fun shouldTurnOff_firesAfterMaxPulseDuration() {
        val gate = TorchCooldownGate(minCooldownMs = 80L, maxPulseOnMs = 50L)
        assertTrue(gate.shouldTrigger(nowMs = 100L, isBeat = true))
        assertFalse(gate.shouldTurnOff(nowMs = 130L, currentlyOn = true))
        assertTrue(gate.shouldTurnOff(nowMs = 150L, currentlyOn = true))
        assertFalse(gate.shouldTurnOff(nowMs = 200L, currentlyOn = false))
    }
}
