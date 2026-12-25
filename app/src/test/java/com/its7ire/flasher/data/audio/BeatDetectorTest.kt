package com.its7ire.flasher.data.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BeatDetectorTest {

    @Test
    fun silence_producesZeroLevelAndNoBeats() {
        val detector = BeatDetector()
        val silence = ShortArray(512)
        val sample = detector.processFrame(silence)
        assertEquals(0f, sample.level, 0.001f)
        assertFalse(sample.isBeat)
    }

    @Test
    fun suddenLoudSpike_triggersBeatOnceUntilDrop() {
        val detector = BeatDetector()
        val silence = ShortArray(512)
        val kick = ShortArray(512) { i -> if (i % 2 == 0) 20_000 else -20_000 }

        assertFalse(detector.processFrame(silence).isBeat)
        assertTrue(detector.processFrame(kick).isBeat)
        // Held loud frame should NOT fire a second beat immediately.
        assertFalse(detector.processFrame(kick).isBeat)
    }
}
