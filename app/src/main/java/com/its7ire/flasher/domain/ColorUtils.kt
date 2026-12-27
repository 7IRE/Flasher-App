package com.its7ire.flasher.domain

import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Ambient and photography effects supported by Screen RGB Light.
 */
enum class ScreenRgbEffect {
    SOLID,
    BREATHING,
    RAINBOW,
    CANDLE_FLICKER,
    SIREN,
    DUAL_SPLIT,
    NIGHT_RED
}

/**
 * Color conversion utilities (pure Kotlin, zero Android Color dependencies for unit testing).
 */
object ColorUtils {

    const val MIN_KELVIN = 2_000f
    const val MAX_KELVIN = 9_000f

    /**
     * Converts color temperature in Kelvin (`2000K..9000K`) with optional green/magenta tint
     * (`-1f` green .. `+1f` magenta) into an ARGB 32-bit integer.
     *
     * Based on Tanner Helland's blackbody approximation.
     */
    fun kelvinToArgb(kelvin: Float, tint: Float = 0f): Int {
        val temp = kelvin.coerceIn(MIN_KELVIN, MAX_KELVIN) / 100f
        var red: Double
        var green: Double
        var blue: Double

        if (temp <= 66.0) {
            red = 255.0
            green = 99.4708025861 * ln(temp) - 161.1195681661
            blue = if (temp <= 19.0) {
                0.0
            } else {
                138.5177312231 * ln(temp - 10.0) - 305.0447927307
            }
        } else {
            red = 329.698727446 * (temp - 60.0).pow(-0.1332047592)
            green = 288.1221695283 * (temp - 60.0).pow(-0.0755148492)
            blue = 255.0
        }

        // Apply green (-1) to magenta (+1) tint adjustment.
        val clampedTint = tint.coerceIn(-1f, 1f)
        if (clampedTint < 0f) {
            green += (-clampedTint) * 28.0
        } else if (clampedTint > 0f) {
            red += clampedTint * 18.0
            blue += clampedTint * 24.0
            green -= clampedTint * 16.0
        }

        return packArgb(
            alpha = 255,
            red = red.roundToInt().coerceIn(0, 255),
            green = green.roundToInt().coerceIn(0, 255),
            blue = blue.roundToInt().coerceIn(0, 255)
        )
    }

    /**
     * Converts HSV (`hue` 0..360, `saturation` 0..1, `value` 0..1) into an ARGB 32-bit integer.
     */
    fun hsvToArgb(hue: Float, saturation: Float, value: Float): Int {
        val h = ((hue % 360f) + 360f) % 360f
        val s = saturation.coerceIn(0f, 1f)
        val v = value.coerceIn(0f, 1f)
        val c = v * s
        val x = c * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
        val m = v - c

        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }

        return packArgb(
            alpha = 255,
            red = ((r1 + m) * 255f).roundToInt().coerceIn(0, 255),
            green = ((g1 + m) * 255f).roundToInt().coerceIn(0, 255),
            blue = ((b1 + m) * 255f).roundToInt().coerceIn(0, 255)
        )
    }

    /**
     * Converts an ARGB integer into HSV `(hue 0..360, saturation 0..1, value 0..1)`.
     */
    fun argbToHsv(argb: Int): Triple<Float, Float, Float> {
        val r = red(argb) / 255f
        val g = green(argb) / 255f
        val b = blue(argb) / 255f
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val delta = max - min

        val hue = when {
            delta == 0f -> 0f
            max == r -> 60f * (((g - b) / delta) % 6f)
            max == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }

        val sat = if (max == 0f) 0f else delta / max
        return Triple(hue, sat, max)
    }

    /**
     * Parses `#RGB`, `#RRGGBB`, or `#AARRGGBB` (leading `#` optional). Returns `null` if invalid.
     */
    fun parseHexColor(raw: String): Int? {
        val cleaned = raw.trim().removePrefix("#").uppercase()
        val expanded = when (cleaned.length) {
            3 -> "FF${cleaned[0]}${cleaned[0]}${cleaned[1]}${cleaned[1]}${cleaned[2]}${cleaned[2]}"
            6 -> "FF$cleaned"
            8 -> cleaned
            else -> return null
        }
        return try {
            val parsed = expanded.toLong(16)
            parsed.toInt()
        } catch (_: NumberFormatException) {
            null
        }
    }

    /**
     * Formats an ARGB integer as `#RRGGBB` uppercase.
     */
    fun toHexString(argb: Int): String {
        return "#%02X%02X%02X".format(red(argb), green(argb), blue(argb))
    }

    fun packArgb(alpha: Int, red: Int, green: Int, blue: Int): Int {
        return ((alpha and 0xFF) shl 24) or
            ((red and 0xFF) shl 16) or
            ((green and 0xFF) shl 8) or
            (blue and 0xFF)
    }

    fun red(argb: Int): Int = (argb shr 16) and 0xFF
    fun green(argb: Int): Int = (argb shr 8) and 0xFF
    fun blue(argb: Int): Int = argb and 0xFF
}
