package com.its7ire.flasher.domain

import com.its7ire.flasher.data.audio.MicSyncSample
import com.its7ire.flasher.data.morse.MorseSymbolStep
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Single source of truth connecting the foreground service, torch/audio callbacks, preferences, and UI.
 */
class FlasherStateRepository(
    initialPrefs: UserPrefs = UserPrefs(),
    initialPresets: List<SavedPreset> = emptyList()
) {
    private val _state = MutableStateFlow(
        FlasherState(
            userPrefs = initialPrefs,
            savedPresets = initialPresets
        )
    )
    val state: StateFlow<FlasherState> = _state.asStateFlow()

    fun setActiveMode(mode: FlashMode) {
        _state.update { current ->
            val updatedStrobeHz = if (mode is FlashMode.Strobe) mode.safeFrequencyHz else current.selectedStrobeHz
            val updatedDuty = if (mode is FlashMode.Strobe) mode.safeDutyCycle else current.selectedStrobeDuty
            val updatedStrength = if (mode is FlashMode.Steady && mode.strengthLevel != null) {
                mode.strengthLevel.coerceIn(1, current.maxStrengthLevel.coerceAtLeast(1))
            } else {
                current.steadyStrengthLevel
            }
            val updatedMorse = if (mode is FlashMode.Morse) mode.config else current.morseConfig
            val updatedMic = if (mode is FlashMode.MicSync) mode.config else current.micSyncConfig

            current.copy(
                activeMode = mode,
                selectedStrobeHz = updatedStrobeHz,
                selectedStrobeDuty = updatedDuty,
                steadyStrengthLevel = updatedStrength,
                morseConfig = updatedMorse,
                micSyncConfig = updatedMic
            )
        }
    }

    fun setSelectedTab(tab: UiModeTab) {
        _state.update { it.copy(selectedTab = tab) }
    }

    fun setSelectedStrobeHz(frequencyHz: Float) {
        val clamped = frequencyHz.coerceIn(
            FlashMode.Strobe.MIN_FREQUENCY_HZ,
            FlashMode.Strobe.MAX_FREQUENCY_HZ
        )
        _state.update { it.copy(selectedStrobeHz = clamped) }
    }

    fun setSelectedStrobeDuty(dutyCycle: Float) {
        val clamped = dutyCycle.coerceIn(
            FlashMode.Strobe.MIN_DUTY_CYCLE,
            FlashMode.Strobe.MAX_DUTY_CYCLE
        )
        _state.update { it.copy(selectedStrobeDuty = clamped) }
    }

    fun setFlashCapabilities(hasFlashUnit: Boolean, maxStrengthLevel: Int) {
        val safeMax = maxStrengthLevel.coerceAtLeast(1)
        _state.update {
            it.copy(
                hasFlashUnit = hasFlashUnit,
                maxStrengthLevel = safeMax,
                steadyStrengthLevel = it.steadyStrengthLevel.coerceIn(1, safeMax)
            )
        }
    }

    fun setSteadyStrengthLevel(level: Int) {
        _state.update {
            it.copy(steadyStrengthLevel = level.coerceIn(1, it.maxStrengthLevel.coerceAtLeast(1)))
        }
    }

    fun setTorchLit(isLit: Boolean) {
        _state.update { it.copy(isTorchLit = isLit) }
    }

    fun setServiceRunning(running: Boolean) {
        _state.update { it.copy(isServiceRunning = running) }
    }

    fun setHardwareState(hardwareState: TorchHardwareState) {
        _state.update { it.copy(hardwareState = hardwareState) }
    }

    fun setAutoOff(durationMs: Long?, remainingMs: Long?) {
        _state.update { it.copy(autoOffDurationMs = durationMs, autoOffRemainingMs = remainingMs) }
    }

    fun setAutoOffDuration(durationMs: Long?) {
        _state.update {
            it.copy(
                autoOffDurationMs = durationMs?.takeIf { value -> value > 0L },
                autoOffRemainingMs = null
            )
        }
    }

    fun setNightVisionActive(active: Boolean) {
        _state.update { it.copy(isNightVisionActive = active) }
    }

    fun setNightVisionBrightness(brightness: Float) {
        _state.update { it.copy(nightVisionBrightness = brightness.coerceIn(0.05f, 0.5f)) }
    }

    fun setScreenRgbFullscreen(active: Boolean) {
        _state.update { it.copy(isScreenRgbFullscreen = active) }
    }

    fun updateScreenRgbConfig(transform: (ScreenRgbConfig) -> ScreenRgbConfig) {
        _state.update { it.copy(screenRgbConfig = transform(it.screenRgbConfig)) }
    }

    fun updateMorseConfig(transform: (MorseConfig) -> MorseConfig) {
        _state.update { it.copy(morseConfig = transform(it.morseConfig)) }
    }

    fun setMorseProgress(step: MorseSymbolStep?, screenLit: Boolean) {
        _state.update { it.copy(morseActiveStep = step, morseScreenLit = screenLit) }
    }

    fun updateMicSyncConfig(transform: (MicSyncConfig) -> MicSyncConfig) {
        _state.update { it.copy(micSyncConfig = transform(it.micSyncConfig)) }
    }

    fun setMicSyncSample(sample: MicSyncSample) {
        _state.update { it.copy(micSyncSample = sample) }
    }

    fun setCustomSteps(steps: List<TimedStep>) {
        _state.update { it.copy(customSteps = CustomPattern.sanitize(steps)) }
    }

    fun setCustomLoop(loop: Boolean) {
        _state.update { it.copy(customLoop = loop) }
    }

    fun setSavedPresets(presets: List<SavedPreset>) {
        _state.update { it.copy(savedPresets = presets) }
    }

    fun setControlLocked(locked: Boolean) {
        _state.update { it.copy(isControlLocked = locked) }
    }

    fun updateUserPrefs(transform: (UserPrefs) -> UserPrefs) {
        _state.update { it.copy(userPrefs = transform(it.userPrefs)) }
    }

    fun setError(message: String?) {
        _state.update { it.copy(lastError = message) }
    }

    fun clearError() {
        _state.update { it.copy(lastError = null) }
    }

    fun markStopped() {
        _state.update {
            it.copy(
                activeMode = FlashMode.Off,
                isServiceRunning = false,
                autoOffRemainingMs = null,
                morseActiveStep = null,
                morseScreenLit = false,
                micSyncSample = MicSyncSample()
            )
        }
    }
}
