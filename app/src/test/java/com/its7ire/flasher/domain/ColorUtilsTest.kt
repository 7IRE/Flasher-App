package com.its7ire.flasher.domain

import org.junit.Assert.assertEquals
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
}
