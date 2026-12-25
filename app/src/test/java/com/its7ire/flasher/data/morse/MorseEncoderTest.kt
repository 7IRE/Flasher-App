package com.its7ire.flasher.data.morse

import com.its7ire.flasher.domain.MorseConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MorseEncoderTest {

    @Test
    fun encodeToPreview_sosMatchesStandardPattern() {
        val preview = MorseEncoder.encodeToPreview("sos")
        assertEquals("... --- ...", preview.morseText)
        assertTrue(preview.unsupportedChars.isEmpty())
        assertEquals(3, preview.validCharCount)
    }

    @Test
    fun encodeToPreview_flagsUnsupportedCharacters() {
        val preview = MorseEncoder.encodeToPreview("HI~#")
        assertEquals(".... ..", preview.morseText)
        assertEquals(setOf('~', '#'), preview.unsupportedChars)
        assertEquals(2, preview.validCharCount)
    }

    @Test
    fun compile_sosUsesExactStandardTimingRatios() {
        val steps = MorseEncoder.compile(MorseConfig(message = "SOS", wpm = 10))
        val unit = 120L // 1200 / 10 WPM

        val onDurations = steps.filter { it.isOn }.map { it.durationMs }
        assertEquals(
            listOf(unit, unit, unit, unit * 3, unit * 3, unit * 3, unit, unit, unit),
            onDurations
        )

        val offDurations = steps.filterNot { it.isOn }.map { it.durationMs }
        assertEquals(
            listOf(unit, unit, unit * 3, unit, unit, unit * 3, unit, unit),
            offDurations
        )
    }

    @Test
    fun compile_farnsworthScalesOnlyGaps() {
        val base = MorseEncoder.compile(MorseConfig(message = "A B", wpm = 10, farnsworthEnabled = false))
        val farn = MorseEncoder.compile(
            MorseConfig(message = "A B", wpm = 10, farnsworthEnabled = true, farnsworthExtraMultiplier = 2.0f)
        )

        assertEquals(base.filter { it.isOn }.map { it.durationMs }, farn.filter { it.isOn }.map { it.durationMs })
        val baseWordGap = base.first { it.character == ' ' }.durationMs
        val farnWordGap = farn.first { it.character == ' ' }.durationMs
        assertEquals(baseWordGap * 2, farnWordGap)
    }

    @Test
    fun compile_emptyOrWhitespaceReturnsEmpty() {
        assertTrue(MorseEncoder.compile(MorseConfig(message = "   ")).isEmpty())
    }
}
