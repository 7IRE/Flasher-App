package com.its7ire.flasher.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Single source of truth connecting the foreground service, torch callbacks, preferences, and UI.
 */
class FlasherStateRepository(initialPrefs: UserPrefs = UserPrefs()) {
    private val _state = MutableStateFlow(FlasherState(userPrefs = initialPrefs))
    val state: StateFlow<FlasherState> = _state.asStateFlow()

    fun setActiveMode(mode: FlashMode) {
        _state.update { current ->
            val updatedStrobeHz = if (mode is FlashMode.Strobe) {
                mode.safeFrequencyHz
            } else {
                current.selectedStrobeHz
            }
            val updatedDuty = if (mode is FlashMode.Strobe) {
                mode.safeDutyCycle
            } else {
                current.selectedStrobeDuty
            }
            val updatedStrength = if (mode is FlashMode.Steady && mode.strengthLevel != null) {
                mode.strengthLevel.coerceIn(1, current.maxStrengthLevel.coerceAtLeast(1))
            } else {
                current.steadyStrengthLevel
            }
            current.copy(
                activeMode = mode,
                selectedStrobeHz = updatedStrobeHz,
                selectedStrobeDuty = updatedDuty,
                steadyStrengthLevel = updatedStrength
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
        _state.update {
            it.copy(
                autoOffDurationMs = durationMs,
                autoOffRemainingMs = remainingMs
            )
        }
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
                autoOffRemainingMs = null
            )
        }
    }
}
