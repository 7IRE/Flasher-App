package com.its7ire.flasher.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.its7ire.flasher.data.morse.MorseEncoder
import com.its7ire.flasher.domain.CustomPattern
import com.its7ire.flasher.domain.FlashMode
import com.its7ire.flasher.domain.FlasherContract
import com.its7ire.flasher.domain.FlasherController
import com.its7ire.flasher.domain.FlasherState
import com.its7ire.flasher.domain.FlasherStateRepository
import com.its7ire.flasher.domain.MicSyncConfig
import com.its7ire.flasher.domain.MorseConfig
import com.its7ire.flasher.domain.OutputTarget
import com.its7ire.flasher.domain.PresetKind
import com.its7ire.flasher.domain.PresetRepository
import com.its7ire.flasher.domain.SavedPreset
import com.its7ire.flasher.domain.ScreenRgbConfig
import com.its7ire.flasher.domain.TapTempoCalculator
import com.its7ire.flasher.domain.ThemeMode
import com.its7ire.flasher.domain.TimedStep
import com.its7ire.flasher.domain.UiModeTab
import com.its7ire.flasher.domain.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * ViewModel exposing shared [FlasherState] and coordinating [FlasherController] commands,
 * preferences, saved presets, Tap Tempo, Morse, Screen RGB, Mic Sync, Control Lock, and safety dialogs.
 */
class FlashViewModel(
    private val stateRepository: FlasherStateRepository,
    private val flasherController: FlasherController,
    private val userPreferences: UserPreferences,
    private val presetRepository: PresetRepository,
    private val tapTempoCalculator: TapTempoCalculator = TapTempoCalculator()
) : ViewModel() {

    val uiState: StateFlow<FlasherState> = stateRepository.state

    private val _pendingPhotosensitiveMode = MutableStateFlow<FlashMode.Strobe?>(null)
    val pendingPhotosensitiveMode: StateFlow<FlashMode.Strobe?> =
        _pendingPhotosensitiveMode.asStateFlow()

    private val _pendingSirenWarning = MutableStateFlow(false)
    val pendingSirenWarning: StateFlow<Boolean> = _pendingSirenWarning.asStateFlow()

    fun handleShortcutAction(action: String?) {
        when (action) {
            FlasherContract.SHORTCUT_TORCH -> {
                stateRepository.setSelectedTab(UiModeTab.STEADY)
                val current = uiState.value
                if (current.isOn && current.activeMode is FlashMode.Steady) {
                    flasherController.stop()
                } else {
                    val mode = FlashMode.Steady(
                        strengthLevel = current.steadyStrengthLevel.takeIf { current.supportsTorchStrength }
                    )
                    dispatchMode(mode)
                }
            }
            FlasherContract.SHORTCUT_SOS -> {
                stateRepository.setSelectedTab(UiModeTab.MORSE)
                val sosConfig = uiState.value.morseConfig.copy(
                    message = "SOS",
                    target = if (uiState.value.hasFlashUnit) OutputTarget.TORCH else OutputTarget.SCREEN,
                    loop = true
                )
                stateRepository.updateMorseConfig { sosConfig }
                dispatchMode(FlashMode.Morse(sosConfig))
            }
            FlasherContract.SHORTCUT_RGB -> {
                stateRepository.setSelectedTab(UiModeTab.SCREEN_RGB)
                stateRepository.setScreenRgbFullscreen(true)
            }
            FlasherContract.SHORTCUT_MIC_SYNC -> {
                stateRepository.setSelectedTab(UiModeTab.MIC_SYNC)
            }
        }
    }

    fun togglePower() {
        val current = uiState.value
        if (current.isControlLocked) return

        if (current.selectedTab == UiModeTab.SCREEN_RGB) {
            if (current.isScreenRgbFullscreen) {
                setScreenRgbFullscreen(false)
            } else if (current.isOn) {
                // Don't leave user thinking the hero button is OFF when another mode is running.
                flasherController.stop()
            } else {
                setScreenRgbFullscreen(true)
            }
            return
        }

        if (current.isOn) {
            flasherController.stop()
            return
        }

        when (current.selectedTab) {
            UiModeTab.STEADY -> startOrUpdateWithSafetyCheck(
                FlashMode.Steady(
                    strengthLevel = current.steadyStrengthLevel.takeIf { current.supportsTorchStrength }
                )
            )
            UiModeTab.STROBE -> startOrUpdateWithSafetyCheck(
                FlashMode.Strobe(
                    frequencyHz = current.selectedStrobeHz,
                    dutyCycle = current.selectedStrobeDuty
                )
            )
            UiModeTab.MORSE -> {
                val preview = MorseEncoder.encodeToPreview(current.morseConfig.message)
                if (preview.validCharCount > 0) {
                    val safeConfig = if (!current.hasFlashUnit) {
                        current.morseConfig.copy(target = OutputTarget.SCREEN)
                    } else {
                        current.morseConfig
                    }
                    dispatchMode(FlashMode.Morse(safeConfig))
                }
            }
            UiModeTab.MIC_SYNC -> {
                val safeConfig = if (!current.hasFlashUnit) {
                    current.micSyncConfig.copy(target = OutputTarget.SCREEN)
                } else {
                    current.micSyncConfig
                }
                dispatchMode(FlashMode.MicSync(safeConfig))
            }
            UiModeTab.SEQUENCE -> {
                val steps = current.customSteps.ifEmpty { CustomPattern.defaultSteps }
                dispatchMode(FlashMode.Custom(steps = steps, loop = current.customLoop))
            }
            UiModeTab.SCREEN_RGB -> Unit
        }
    }

    fun selectTab(tab: UiModeTab, commitLiveModeSwitch: Boolean = true) {
        val current = uiState.value
        if (current.isControlLocked) return
        stateRepository.setSelectedTab(tab)

        // Defer IPC while finger is actively dragging across the dial; commit on release or tap.
        if (!commitLiveModeSwitch) return

        // Live-switch only between non-permission torch modes to avoid surprise mic prompts.
        if (current.isServiceRunning) {
            when (tab) {
                UiModeTab.STEADY -> {
                    val mode = FlashMode.Steady(
                        strengthLevel = current.steadyStrengthLevel.takeIf { current.supportsTorchStrength }
                    )
                    flasherController.updateMode(mode)
                }
                UiModeTab.STROBE -> {
                    val mode = FlashMode.Strobe(
                        frequencyHz = current.selectedStrobeHz,
                        dutyCycle = current.selectedStrobeDuty
                    )
                    startOrUpdateWithSafetyCheck(mode)
                }
                UiModeTab.MORSE,
                UiModeTab.SCREEN_RGB,
                UiModeTab.MIC_SYNC,
                UiModeTab.SEQUENCE -> Unit
            }
        }
    }

    fun setSteadyStrengthLevel(level: Int) {
        if (uiState.value.isControlLocked) return
        stateRepository.setSteadyStrengthLevel(level)
        val current = uiState.value
        if (current.activeMode is FlashMode.Steady && current.isServiceRunning) {
            flasherController.updateMode(FlashMode.Steady(strengthLevel = current.steadyStrengthLevel))
        }
    }

    fun previewStrobeFrequency(frequencyHz: Float) {
        if (uiState.value.isControlLocked) return
        stateRepository.setSelectedStrobeHz(frequencyHz)
    }

    fun commitStrobeFrequency() {
        if (uiState.value.isControlLocked) return
        val current = uiState.value
        if (current.isServiceRunning && current.activeMode is FlashMode.Strobe) {
            startOrUpdateWithSafetyCheck(
                FlashMode.Strobe(
                    frequencyHz = current.selectedStrobeHz,
                    dutyCycle = current.selectedStrobeDuty
                )
            )
        }
    }

    fun setStrobeFrequency(frequencyHz: Float, activateIfOff: Boolean = false) {
        if (uiState.value.isControlLocked) return
        val clamped = frequencyHz.coerceIn(
            FlashMode.Strobe.MIN_FREQUENCY_HZ,
            FlashMode.Strobe.MAX_FREQUENCY_HZ
        )
        stateRepository.setSelectedStrobeHz(clamped)
        val current = uiState.value
        val mode = FlashMode.Strobe(
            frequencyHz = clamped,
            dutyCycle = current.selectedStrobeDuty
        )
        if (current.isServiceRunning && current.activeMode is FlashMode.Strobe) {
            startOrUpdateWithSafetyCheck(mode)
        } else if (activateIfOff) {
            stateRepository.setSelectedTab(UiModeTab.STROBE)
            startOrUpdateWithSafetyCheck(mode)
        }
    }

    fun previewStrobeDutyCycle(dutyCycle: Float) {
        if (uiState.value.isControlLocked) return
        stateRepository.setSelectedStrobeDuty(dutyCycle)
    }

    fun setStrobeDutyCycle(dutyCycle: Float) {
        if (uiState.value.isControlLocked) return
        val clamped = dutyCycle.coerceIn(
            FlashMode.Strobe.MIN_DUTY_CYCLE,
            FlashMode.Strobe.MAX_DUTY_CYCLE
        )
        stateRepository.setSelectedStrobeDuty(clamped)
        val current = uiState.value
        if (current.isServiceRunning && current.activeMode is FlashMode.Strobe) {
            flasherController.updateMode(
                FlashMode.Strobe(
                    frequencyHz = current.selectedStrobeHz,
                    dutyCycle = clamped
                )
            )
        }
    }

    fun recordTapTempo(timestampMs: Long): Float? {
        if (uiState.value.isControlLocked) return null
        val hz = tapTempoCalculator.recordTap(timestampMs) ?: return null
        stateRepository.setSelectedStrobeHz(hz)
        val current = uiState.value
        if (current.isServiceRunning && current.activeMode is FlashMode.Strobe) {
            startOrUpdateWithSafetyCheck(
                FlashMode.Strobe(frequencyHz = hz, dutyCycle = current.selectedStrobeDuty)
            )
        }
        return hz
    }

    // --- Morse Code ---
    fun updateMorseConfig(transform: (MorseConfig) -> MorseConfig) {
        if (uiState.value.isControlLocked) return
        stateRepository.updateMorseConfig { existing ->
            val updated = transform(existing)
            if (!uiState.value.hasFlashUnit) updated.copy(target = OutputTarget.SCREEN) else updated
        }
        val current = uiState.value
        if (current.isServiceRunning && current.activeMode is FlashMode.Morse) {
            val preview = MorseEncoder.encodeToPreview(current.morseConfig.message)
            if (preview.validCharCount > 0) {
                flasherController.updateMode(FlashMode.Morse(current.morseConfig))
            }
        }
    }

    // --- Screen RGB & Night Vision ---
    fun updateScreenRgbConfig(transform: (ScreenRgbConfig) -> ScreenRgbConfig) {
        if (uiState.value.isControlLocked) return
        stateRepository.updateScreenRgbConfig(transform)
    }

    fun setScreenRgbFullscreen(active: Boolean) {
        if (!active && uiState.value.isControlLocked) return
        val isSoundModeContext = uiState.value.selectedTab == UiModeTab.MIC_SYNC ||
            uiState.value.activeMode is FlashMode.MicSync
        if (active &&
            !isSoundModeContext &&
            uiState.value.screenRgbConfig.effect == com.its7ire.flasher.domain.ScreenRgbEffect.SIREN &&
            !uiState.value.userPrefs.photosensitiveWarningAccepted
        ) {
            _pendingSirenWarning.value = true
            return
        }
        stateRepository.setScreenRgbFullscreen(active)
    }

    fun confirmSirenWarning() {
        _pendingSirenWarning.value = false
        userPreferences.setPhotosensitiveWarningAccepted(true)
        stateRepository.updateUserPrefs { it.copy(photosensitiveWarningAccepted = true) }
        stateRepository.setScreenRgbFullscreen(true)
    }

    fun dismissSirenWarning() {
        _pendingSirenWarning.value = false
    }

    fun setNightVisionActive(active: Boolean) {
        if (!active && uiState.value.isControlLocked) return
        stateRepository.setNightVisionActive(active)
    }

    fun setNightVisionBrightness(brightness: Float) {
        stateRepository.setNightVisionBrightness(brightness)
    }

    // --- Mic Sync ---
    fun updateMicSyncConfig(transform: (MicSyncConfig) -> MicSyncConfig) {
        if (uiState.value.isControlLocked) return
        stateRepository.updateMicSyncConfig(transform)
        val current = uiState.value
        if (current.isServiceRunning && current.activeMode is FlashMode.MicSync) {
            flasherController.updateMode(FlashMode.MicSync(current.micSyncConfig))
        }
    }

    // --- Custom Pattern Sequencer ---
    fun addCustomStep(step: TimedStep) {
        if (uiState.value.isControlLocked) return
        val updated = CustomPattern.sanitize(uiState.value.customSteps + step)
        stateRepository.setCustomSteps(updated)
        if (uiState.value.isServiceRunning && uiState.value.activeMode is FlashMode.Custom) {
            flasherController.updateMode(FlashMode.Custom(updated, uiState.value.customLoop))
        }
    }

    fun removeCustomStep(index: Int) {
        if (uiState.value.isControlLocked) return
        val currentSteps = uiState.value.customSteps
        if (index !in currentSteps.indices || currentSteps.size <= 1) return
        val updated = currentSteps.toMutableList().apply { removeAt(index) }
        stateRepository.setCustomSteps(updated)
        if (uiState.value.isServiceRunning && uiState.value.activeMode is FlashMode.Custom) {
            flasherController.updateMode(FlashMode.Custom(updated, uiState.value.customLoop))
        }
    }

    fun resetCustomSteps() {
        if (uiState.value.isControlLocked) return
        stateRepository.setCustomSteps(CustomPattern.defaultSteps)
        if (uiState.value.isServiceRunning && uiState.value.activeMode is FlashMode.Custom) {
            flasherController.updateMode(
                FlashMode.Custom(CustomPattern.defaultSteps, uiState.value.customLoop)
            )
        }
    }

    fun setCustomLoop(loop: Boolean) {
        if (uiState.value.isControlLocked) return
        stateRepository.setCustomLoop(loop)
        if (uiState.value.isServiceRunning && uiState.value.activeMode is FlashMode.Custom) {
            flasherController.updateMode(FlashMode.Custom(uiState.value.customSteps, loop))
        }
    }

    // --- Saved Presets ---
    fun saveCurrentAsPreset(name: String) {
        if (uiState.value.isControlLocked) return
        val trimmed = name.trim().take(32)
        if (trimmed.isEmpty()) return
        val current = uiState.value
        val preset = when (current.selectedTab) {
            UiModeTab.STEADY -> SavedPreset(
                id = UUID.randomUUID().toString(),
                name = trimmed,
                kind = PresetKind.STEADY
            )
            UiModeTab.STROBE -> SavedPreset(
                id = UUID.randomUUID().toString(),
                name = trimmed,
                kind = PresetKind.STROBE,
                strobeHz = current.selectedStrobeHz,
                strobeDuty = current.selectedStrobeDuty
            )
            UiModeTab.MORSE -> SavedPreset(
                id = UUID.randomUUID().toString(),
                name = trimmed,
                kind = PresetKind.MORSE,
                morseMessage = current.morseConfig.message,
                morseWpm = current.morseConfig.wpm,
                morseTarget = current.morseConfig.target
            )
            UiModeTab.SCREEN_RGB -> SavedPreset(
                id = UUID.randomUUID().toString(),
                name = trimmed,
                kind = PresetKind.SCREEN_RGB,
                rgbEffect = current.screenRgbConfig.effect,
                rgbUseKelvin = current.screenRgbConfig.useKelvin,
                rgbColorArgb = current.screenRgbConfig.primaryColorArgb,
                rgbSecondaryColorArgb = current.screenRgbConfig.secondaryColorArgb,
                rgbKelvin = current.screenRgbConfig.kelvin,
                rgbTint = current.screenRgbConfig.tint,
                rgbSplitPosition = current.screenRgbConfig.splitPosition,
                rgbSplitVertical = current.screenRgbConfig.splitVertical,
                rgbBrightness = current.screenRgbConfig.brightness
            )
            UiModeTab.MIC_SYNC -> SavedPreset(
                id = UUID.randomUUID().toString(),
                name = trimmed,
                kind = PresetKind.MIC_SYNC,
                micTarget = current.micSyncConfig.target,
                micSensitivity = current.micSyncConfig.sensitivity,
                micThreshold = current.micSyncConfig.threshold,
                micSmoothing = current.micSyncConfig.smoothing,
                micPalette = current.micSyncConfig.palette
            )
            UiModeTab.SEQUENCE -> SavedPreset(
                id = UUID.randomUUID().toString(),
                name = trimmed,
                kind = PresetKind.SEQUENCE,
                customSteps = current.customSteps,
                customLoop = current.customLoop
            )
        }
        stateRepository.setSavedPresets(presetRepository.save(preset))
    }

    fun applyPreset(preset: SavedPreset) {
        if (uiState.value.isControlLocked) return
        when (preset.kind) {
            PresetKind.STEADY -> {
                stateRepository.setSelectedTab(UiModeTab.STEADY)
                dispatchMode(FlashMode.Steady())
            }
            PresetKind.STROBE -> {
                stateRepository.setSelectedTab(UiModeTab.STROBE)
                stateRepository.setSelectedStrobeHz(preset.strobeHz)
                stateRepository.setSelectedStrobeDuty(preset.strobeDuty)
                startOrUpdateWithSafetyCheck(
                    FlashMode.Strobe(frequencyHz = preset.strobeHz, dutyCycle = preset.strobeDuty)
                )
            }
            PresetKind.MORSE -> {
                stateRepository.setSelectedTab(UiModeTab.MORSE)
                val safeTarget = if (!uiState.value.hasFlashUnit) OutputTarget.SCREEN else preset.morseTarget
                val updated = uiState.value.morseConfig.copy(
                    message = preset.morseMessage,
                    wpm = preset.morseWpm,
                    target = safeTarget
                )
                stateRepository.updateMorseConfig { updated }
                dispatchMode(FlashMode.Morse(updated))
            }
            PresetKind.SCREEN_RGB -> {
                stateRepository.setSelectedTab(UiModeTab.SCREEN_RGB)
                stateRepository.updateScreenRgbConfig {
                    it.copy(
                        effect = preset.rgbEffect,
                        useKelvin = preset.rgbUseKelvin,
                        primaryColorArgb = preset.rgbColorArgb,
                        secondaryColorArgb = preset.rgbSecondaryColorArgb,
                        kelvin = preset.rgbKelvin,
                        tint = preset.rgbTint,
                        splitPosition = preset.rgbSplitPosition,
                        splitVertical = preset.rgbSplitVertical,
                        brightness = preset.rgbBrightness
                    )
                }
                stateRepository.setScreenRgbFullscreen(true)
            }
            PresetKind.MIC_SYNC -> {
                stateRepository.setSelectedTab(UiModeTab.MIC_SYNC)
                val safeTarget = if (!uiState.value.hasFlashUnit) OutputTarget.SCREEN else preset.micTarget
                stateRepository.updateMicSyncConfig {
                    it.copy(
                        target = safeTarget,
                        sensitivity = preset.micSensitivity,
                        threshold = preset.micThreshold,
                        smoothing = preset.micSmoothing,
                        palette = preset.micPalette
                    )
                }
            }
            PresetKind.SEQUENCE -> {
                stateRepository.setSelectedTab(UiModeTab.SEQUENCE)
                val steps = preset.customSteps.ifEmpty { CustomPattern.defaultSteps }
                stateRepository.setCustomSteps(steps)
                stateRepository.setCustomLoop(preset.customLoop)
                dispatchMode(FlashMode.Custom(steps = steps, loop = preset.customLoop))
            }
        }
    }

    fun renamePreset(id: String, newName: String) {
        if (uiState.value.isControlLocked) return
        val trimmed = newName.trim().take(32)
        if (trimmed.isEmpty()) return
        stateRepository.setSavedPresets(presetRepository.rename(id, trimmed))
    }

    fun deletePreset(id: String) {
        if (uiState.value.isControlLocked) return
        stateRepository.setSavedPresets(presetRepository.delete(id))
    }

    // --- Safety, Timer, Lock & Settings ---
    fun confirmPhotosensitiveWarning() {
        val pending = _pendingPhotosensitiveMode.value ?: return
        _pendingPhotosensitiveMode.value = null
        userPreferences.setPhotosensitiveWarningAccepted(true)
        stateRepository.updateUserPrefs { it.copy(photosensitiveWarningAccepted = true) }
        dispatchMode(pending)
    }

    fun dismissPhotosensitiveWarning() {
        _pendingPhotosensitiveMode.value = null
    }

    fun setAutoOffDuration(durationMs: Long?) {
        if (uiState.value.isControlLocked) return
        stateRepository.setAutoOffDuration(durationMs)
        val current = uiState.value
        if (current.isServiceRunning && current.activeMode !is FlashMode.Off) {
            flasherController.start(current.activeMode, durationMs)
        }
    }

    fun setControlLocked(locked: Boolean) {
        stateRepository.setControlLocked(locked)
    }

    fun setThemeMode(mode: ThemeMode) {
        userPreferences.setThemeMode(mode)
        stateRepository.updateUserPrefs { it.copy(themeMode = mode) }
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        userPreferences.setDynamicColorEnabled(enabled)
        stateRepository.updateUserPrefs { it.copy(dynamicColorEnabled = enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        userPreferences.setHapticsEnabled(enabled)
        stateRepository.updateUserPrefs { it.copy(hapticsEnabled = enabled) }
    }

    fun setShakeToggleEnabled(enabled: Boolean) {
        userPreferences.setShakeToggleEnabled(enabled)
        stateRepository.updateUserPrefs { it.copy(shakeToggleEnabled = enabled) }
    }

    fun setVolumeToggleEnabled(enabled: Boolean) {
        userPreferences.setVolumeToggleEnabled(enabled)
        stateRepository.updateUserPrefs { it.copy(volumeToggleEnabled = enabled) }
    }

    fun setBatteryGuardPercent(percent: Int) {
        val safe = percent.coerceIn(0, 50)
        userPreferences.setBatteryGuardPercent(safe)
        stateRepository.updateUserPrefs { it.copy(batteryGuardPercent = safe) }
    }

    fun resetPhotosensitiveWarning() {
        userPreferences.setPhotosensitiveWarningAccepted(false)
        stateRepository.updateUserPrefs { it.copy(photosensitiveWarningAccepted = false) }
    }

    fun dismissError() {
        stateRepository.clearError()
    }

    private fun startOrUpdateWithSafetyCheck(mode: FlashMode) {
        if (mode is FlashMode.Strobe &&
            mode.isPhotosensitiveRisk &&
            !uiState.value.userPrefs.photosensitiveWarningAccepted
        ) {
            _pendingPhotosensitiveMode.value = mode
            return
        }
        dispatchMode(mode)
    }

    private fun dispatchMode(mode: FlashMode) {
        val current = uiState.value
        if (current.isServiceRunning) {
            flasherController.updateMode(mode)
        } else {
            flasherController.start(mode = mode, autoOffMs = current.autoOffDurationMs)
        }
    }

    companion object {
        fun factory(
            stateRepository: FlasherStateRepository,
            flasherController: FlasherController,
            userPreferences: UserPreferences,
            presetRepository: PresetRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(FlashViewModel::class.java)) {
                    "Unknown ViewModel class: ${modelClass.name}"
                }
                return FlashViewModel(
                    stateRepository = stateRepository,
                    flasherController = flasherController,
                    userPreferences = userPreferences,
                    presetRepository = presetRepository
                ) as T
            }
        }
    }
}
