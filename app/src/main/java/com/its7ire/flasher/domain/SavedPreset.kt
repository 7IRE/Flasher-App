package com.its7ire.flasher.domain

/**
 * User-saved preset persisted locally via JSON in SharedPreferences.
 */
data class SavedPreset(
    val id: String,
    val name: String,
    val kind: PresetKind,
    val strobeHz: Float = FlashMode.Strobe.DEFAULT_FREQUENCY_HZ,
    val strobeDuty: Float = FlashMode.Strobe.DEFAULT_DUTY_CYCLE,
    val morseMessage: String = "SOS",
    val morseWpm: Int = 10,
    val morseTarget: OutputTarget = OutputTarget.TORCH,
    val rgbEffect: ScreenRgbEffect = ScreenRgbEffect.SOLID,
    val rgbUseKelvin: Boolean = false,
    val rgbColorArgb: Int = 0xFF4DA3FF.toInt(),
    val rgbSecondaryColorArgb: Int = 0xFFFF6B6B.toInt(),
    val rgbKelvin: Float = 4_500f,
    val rgbTint: Float = 0f,
    val rgbSplitPosition: Float = 0.5f,
    val rgbSplitVertical: Boolean = false,
    val rgbBrightness: Float = 1.0f,
    val micTarget: OutputTarget = OutputTarget.BOTH,
    val micSensitivity: Float = 0.6f,
    val micThreshold: Float = 0.25f,
    val micSmoothing: Float = 0.35f,
    val micPalette: MicSyncPalette = MicSyncPalette.NEON,
    val customSteps: List<TimedStep> = emptyList(),
    val customLoop: Boolean = true
)

enum class PresetKind {
    STEADY,
    STROBE,
    MORSE,
    SCREEN_RGB,
    MIC_SYNC,
    SEQUENCE
}

interface PresetRepository {
    fun loadAll(): List<SavedPreset>
    fun save(preset: SavedPreset): List<SavedPreset>
    fun rename(id: String, newName: String): List<SavedPreset>
    fun delete(id: String): List<SavedPreset>
}
