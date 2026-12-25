package com.its7ire.flasher.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FlashModeTest {

    @Test
    fun strobe_clampsFrequencyAndDutyCycle() {
        val tooFast = FlashMode.Strobe(frequencyHz = 100f, dutyCycle = 0.99f)
        assertEquals(FlashMode.Strobe.MAX_FREQUENCY_HZ, tooFast.safeFrequencyHz)
        assertEquals(FlashMode.Strobe.MAX_DUTY_CYCLE, tooFast.safeDutyCycle)

        val tooSlow = FlashMode.Strobe(frequencyHz = 0.01f, dutyCycle = 0.0f)
        assertEquals(FlashMode.Strobe.MIN_FREQUENCY_HZ, tooSlow.safeFrequencyHz)
        assertEquals(FlashMode.Strobe.MIN_DUTY_CYCLE, tooSlow.safeDutyCycle)
    }

    @Test
    fun strobe_enforcesMinimumHalfCycleHardwareFloor() {
        val extreme = FlashMode.Strobe(frequencyHz = 10f, dutyCycle = 0.1f)
        assertEquals(100L, extreme.cyclePeriodMs)
        assertTrue(extreme.onDurationMs() >= FlashMode.Strobe.MIN_HALF_CYCLE_MS)
        assertTrue(extreme.offDurationMs() >= FlashMode.Strobe.MIN_HALF_CYCLE_MS)
        assertEquals(100L, extreme.onDurationMs() + extreme.offDurationMs())
    }

    @Test
    fun strobe_computesSymmetricDurationsAndBpm() {
        val strobe = FlashMode.Strobe(frequencyHz = 2.0f, dutyCycle = 0.5f)
        assertEquals(500L, strobe.cyclePeriodMs)
        assertEquals(120, strobe.bpm)
        assertEquals(250L, strobe.onDurationMs())
        assertEquals(250L, strobe.offDurationMs())
        val steps = strobe.toSteps()
        assertEquals(2, steps.size)
        assertTrue(steps[0].isOn)
        assertEquals(250L, steps[0].durationMs)
        assertFalse(steps[1].isOn)
        assertEquals(250L, steps[1].durationMs)
    }

    @Test
    fun strobe_flagsPhotosensitiveRiskAboveThreeHertz() {
        assertFalse(FlashMode.Strobe(frequencyHz = 2.5f).isPhotosensitiveRisk)
        assertFalse(FlashMode.Strobe(frequencyHz = 3.0f).isPhotosensitiveRisk)
        assertTrue(FlashMode.Strobe(frequencyHz = 3.1f).isPhotosensitiveRisk)
        assertTrue(FlashMode.Strobe(frequencyHz = 10.0f).isPhotosensitiveRisk)
    }

    @Test
    fun strobePresets_coverExpectedRangeInOrder() {
        val presets = FlashMode.strobePresets
        assertEquals(5, presets.size)
        assertEquals(0.5f, presets.first().frequencyHz)
        assertEquals(8.0f, presets.last().frequencyHz)
    }
}
