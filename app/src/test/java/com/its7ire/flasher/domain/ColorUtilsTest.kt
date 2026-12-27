package com.its7ire.flasher.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorUtilsTest {

    @Test
    fun kelvinToArgb_warmIsRedderThanCool() {
        val warm = ColorUtils.kelvinToArgb(2_200f)
        val cool = ColorUtils.kelvinToArgb(8_500f)

        assertTrue(ColorUtils.red(warm) > ColorUtils.blue(warm))
        assertTrue(ColorUtils.blue(cool) >= ColorUtils.red(cool))
    }

    @Test
    fun hsvToArgb_primaryAxesMatchExpectedRgb() {
        val red = ColorUtils.hsvToArgb(0f, 1f, 1f)
        assertEquals(255, ColorUtils.red(red))
        assertEquals(0, ColorUtils.green(red))
        assertEquals(0, ColorUtils.blue(red))

        val green = ColorUtils.hsvToArgb(120f, 1f, 1f)
        assertEquals(0, ColorUtils.red(green))
        assertEquals(255, ColorUtils.green(green))
        assertEquals(0, ColorUtils.blue(green))

        val blue = ColorUtils.hsvToArgb(240f, 1f, 1f)
        assertEquals(0, ColorUtils.red(blue))
        assertEquals(0, ColorUtils.green(blue))
        assertEquals(255, ColorUtils.blue(blue))
    }

    @Test
    fun argbToHsv_roundTripsPrimaryAndCustomColors() {
        val cases = listOf(0f, 35f, 120f, 210f, 300f)
        for (expectedHue in cases) {
            val argb = ColorUtils.hsvToArgb(expectedHue, 0.8f, 1.0f)
            val (h, s, v) = ColorUtils.argbToHsv(argb)
            assertEquals(expectedHue, h, 1.0f)
            assertEquals(0.8f, s, 0.02f)
            assertEquals(1.0f, v, 0.02f)
        }
    }

    @Test
    fun parseHexColor_handlesShortFullAlphaAndInvalidInputs() {
        assertEquals(0xFFFF6600.toInt(), ColorUtils.parseHexColor("#F60"))
        assertEquals(0xFFFF6B35.toInt(), ColorUtils.parseHexColor("#ff6b35"))
        assertEquals(0xFF4FDBC8.toInt(), ColorUtils.parseHexColor("4fdbc8"))
        assertEquals(0x80112233.toInt(), ColorUtils.parseHexColor("#80112233"))
        assertEquals(0xFF00AAFF.toInt(), ColorUtils.parseHexColor("  #0af  "))

        assertNull(ColorUtils.parseHexColor(""))
        assertNull(ColorUtils.parseHexColor("#12"))
        assertNull(ColorUtils.parseHexColor("#12345"))
        assertNull(ColorUtils.parseHexColor("#GGGGGG"))
        assertNull(ColorUtils.parseHexColor("not-a-color"))
    }

    @Test
    fun toHexString_formatsUppercaseRgb() {
        assertEquals("#FF6B35", ColorUtils.toHexString(0xFFFF6B35.toInt()))
        assertEquals("#000000", ColorUtils.toHexString(0xFF000000.toInt()))
        assertEquals("#4FDBC8", ColorUtils.toHexString(0x804FDBC8.toInt()))
    }
}
