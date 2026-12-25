package com.its7ire.flasher.domain

/**
 * Lightweight user-saved preset persisted locally via JSON in SharedPreferences.
 */
data class SavedPreset(
    val id: String,
    val name: String,
    val kind: PresetKind,
    val strobeHz: Float = FlashMode.Strobe.DEFAULT_FREQUENCY_HZ,
    val strobeDuty: Float = FlashMode.Strobe.DEFAULT_DUTY_CYCLE,
    val morseMessage: String = "SOS",
    val morseWpm: Int = 10,
    val rgbEffect: ScreenRgbEffect = ScreenRgbEffect.SOLID,
    val rgbColorArgb: Int = 0xFF4DA3FF.toInt(),
    val rgbSecondaryColorArgb: Int = 0xFFFF6B6B.toInt(),
    val rgbKelvin: Float = 4_500f
)

enum class PresetKind {
    STEADY,
    STROBE,
    MORSE,
    SCREEN_RGB,
    MIC_SYNC
}

interface PresetRepository {
    fun loadAll(): List<SavedPreset>
    fun save(preset: SavedPreset): List<SavedPreset>
    fun delete(id: String): List<SavedPreset>
}
