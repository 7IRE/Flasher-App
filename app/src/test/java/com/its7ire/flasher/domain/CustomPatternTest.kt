package com.its7ire.flasher.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomPatternTest {

    @Test
    fun sanitize_clampsDurationsAndLimitsStepCount() {
        val input = (1..40).map { i -> TimedStep(isOn = i % 2 == 1, durationMs = if (i == 1) 5L else 50_000L) }
        val sanitized = CustomPattern.sanitize(input)

        assertEquals(CustomPattern.MAX_STEPS, sanitized.size)
        assertEquals(CustomPattern.MIN_STEP_DURATION_MS, sanitized.first().durationMs)
        assertEquals(CustomPattern.MAX_STEP_DURATION_MS, sanitized.last().durationMs)
    }

    @Test
    fun encodeAndDecode_roundTripsCleanly() {
        val steps = listOf(
            TimedStep(isOn = true, durationMs = 150L),
            TimedStep(isOn = false, durationMs = 300L),
            TimedStep(isOn = true, durationMs = 600L)
        )
        val encoded = CustomPattern.encode(steps)
        assertEquals("1:150,0:300,1:600", encoded)
        assertEquals(steps, CustomPattern.decode(encoded))
    }

    @Test
    fun decode_ignoresMalformedTokens() {
        assertTrue(CustomPattern.decode("").isEmpty())
        assertEquals(
            listOf(TimedStep(isOn = true, durationMs = 200L)),
            CustomPattern.decode("bad,2:100,1:200,0:nope")
        )
    }
}
