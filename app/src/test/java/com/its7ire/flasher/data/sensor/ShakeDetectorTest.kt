package com.its7ire.flasher.data.sensor

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShakeDetectorTest {

    private val strongAccel = 30f // ~3.06 g

    @Test
    fun restingOrSingleShake_doesNotTrigger() {
        val detector = ShakeDetector()
        assertFalse(detector.onAcceleration(0f, 9.81f, 0f, 0L))
        assertFalse(detector.onAcceleration(strongAccel, 0f, 0f, 100L))
    }

    @Test
    fun doubleShakeWithinWindow_triggersOnceAndDebounces() {
        val detector = ShakeDetector()
        assertFalse(detector.onAcceleration(strongAccel, 0f, 0f, 100L))
        assertTrue(detector.onAcceleration(strongAccel, 0f, 0f, 380L))
        // Immediate follow-up shakes ignored by debounce window.
        assertFalse(detector.onAcceleration(strongAccel, 0f, 0f, 600L))
        assertFalse(detector.onAcceleration(strongAccel, 0f, 0f, 900L))
    }

    @Test
    fun secondShakeAfterWindowExpired_startsNewGesture() {
        val detector = ShakeDetector()
        assertFalse(detector.onAcceleration(strongAccel, 0f, 0f, 0L))
        assertFalse(detector.onAcceleration(strongAccel, 0f, 0f, 1_500L))
        assertTrue(detector.onAcceleration(strongAccel, 0f, 0f, 1_800L))
    }
}
