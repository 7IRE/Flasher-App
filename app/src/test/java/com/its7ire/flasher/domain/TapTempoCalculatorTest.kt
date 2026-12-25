package com.its7ire.flasher.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TapTempoCalculatorTest {

    @Test
    fun singleTap_returnsNull() {
        val calc = TapTempoCalculator()
        assertNull(calc.recordTap(1_000L))
    }

    @Test
    fun steadyTaps_computeExpectedFrequency() {
        val calc = TapTempoCalculator()
        assertNull(calc.recordTap(0L))
        assertEquals(2.0f, calc.recordTap(500L)!!, 0.01f) // 120 BPM = 2 Hz
        assertEquals(2.0f, calc.recordTap(1_000L)!!, 0.01f)
    }

    @Test
    fun extremeTaps_clampToAllowedRange() {
        val fast = TapTempoCalculator()
        fast.recordTap(0L)
        assertEquals(FlashMode.Strobe.MAX_FREQUENCY_HZ, fast.recordTap(10L)!!, 0.01f)

        val slow = TapTempoCalculator()
        slow.recordTap(0L)
        assertEquals(FlashMode.Strobe.MIN_FREQUENCY_HZ, slow.recordTap(2_400L)!!, 0.01f)
    }

    @Test
    fun idleGap_resetsTapHistory() {
        val calc = TapTempoCalculator(resetAfterIdleMs = 2_500L)
        calc.recordTap(0L)
        calc.recordTap(500L)
        // Gap > 2500ms resets history so next tap is treated as first tap again
        assertNull(calc.recordTap(5_000L))
        assertEquals(1.0f, calc.recordTap(6_000L)!!, 0.01f)
    }
}
