package com.its7ire.flasher.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.its7ire.flasher.domain.FlashMode
import com.its7ire.flasher.domain.FlasherController
import com.its7ire.flasher.domain.FlasherState
import com.its7ire.flasher.domain.FlasherStateRepository
import com.its7ire.flasher.domain.TapTempoCalculator
import com.its7ire.flasher.domain.ThemeMode
import com.its7ire.flasher.domain.UiModeTab
import com.its7ire.flasher.domain.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * ViewModel exposing shared [FlasherState], coordinating [FlasherController] commands,
 * user preferences, Tap Tempo, Night Vision, Control Lock, and photosensitive warning flow.
 */
class FlashViewModel(
    private val stateRepository: FlasherStateRepository,
    private val flasherController: FlasherController,
    private val userPreferences: UserPreferences,
    private val tapTempoCalculator: TapTempoCalculator = TapTempoCalculator()
) : ViewModel() {

    val uiState: StateFlow<FlasherState> = stateRepository.state

    private val _pendingPhotosensitiveMode = MutableStateFlow<FlashMode.Strobe?>(null)
    val pendingPhotosensitiveMode: StateFlow<FlashMode.Strobe?> =
        _pendingPhotosensitiveMode.asStateFlow()

    fun togglePower() {
        val current = uiState.value
        if (current.isControlLocked) return

        if (current.selectedTab == UiModeTab.NIGHT_RED) {
            setNightVisionActive(!current.isNightVisionActive)
            return
        }

        if (current.isOn) {
            flasherController.stop()
            return
        }

        val targetMode = when (current.selectedTab) {
            UiModeTab.STEADY -> FlashMode.Steady(
                strengthLevel = current.steadyStrengthLevel.takeIf { current.supportsTorchStrength }
            )
            UiModeTab.STROBE -> FlashMode.Strobe(
                frequencyHz = current.selectedStrobeHz,
                dutyCycle = current.selectedStrobeDuty
            )
            UiModeTab.NIGHT_RED -> return
        }
        startOrUpdateWithSafetyCheck(targetMode)
    }

    fun selectTab(tab: UiModeTab) {
        val current = uiState.value
        if (current.isControlLocked) return
        stateRepository.setSelectedTab(tab)

        // Live-switch torch mode when already running and switching between Steady/Strobe.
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
                UiModeTab.NIGHT_RED -> Unit
            }
        }
    }

    fun setSteadyMode() {
        if (uiState.value.isControlLocked) return
        stateRepository.setSelectedTab(UiModeTab.STEADY)
        val current = uiState.value
        val mode = FlashMode.Steady(
            strengthLevel = current.steadyStrengthLevel.takeIf { current.supportsTorchStrength }
        )
        if (current.isServiceRunning) {
            flasherController.updateMode(mode)
        } else {
            flasherController.start(mode = mode, autoOffMs = current.autoOffDurationMs)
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
            val mode = FlashMode.Strobe(frequencyHz = hz, dutyCycle = current.selectedStrobeDuty)
            startOrUpdateWithSafetyCheck(mode)
        }
        return hz
    }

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

    fun setNightVisionActive(active: Boolean) {
        if (!active && uiState.value.isControlLocked) return
        stateRepository.setNightVisionActive(active)
        if (active) {
            stateRepository.setSelectedTab(UiModeTab.NIGHT_RED)
        }
    }

    fun setNightVisionBrightness(brightness: Float) {
        stateRepository.setNightVisionBrightness(brightness)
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
            userPreferences: UserPreferences
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(FlashViewModel::class.java)) {
                    "Unknown ViewModel class: ${modelClass.name}"
                }
                return FlashViewModel(stateRepository, flasherController, userPreferences) as T
            }
        }
    }
}
