package com.its7ire.flasher.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Single source of truth connecting the foreground service, torch callbacks, and UI.
 */
class FlasherStateRepository {
    private val _state = MutableStateFlow(FlasherState())
    val state: StateFlow<FlasherState> = _state.asStateFlow()

    fun setActiveMode(mode: FlashMode) {
        _state.update { current ->
            val updatedStrobeHz = if (mode is FlashMode.Strobe) {
                mode.safeFrequencyHz
            } else {
                current.selectedStrobeHz
            }
            current.copy(
                activeMode = mode,
                selectedStrobeHz = updatedStrobeHz
            )
        }
    }

    fun setSelectedStrobeHz(frequencyHz: Float) {
        val clamped = frequencyHz.coerceIn(
            FlashMode.Strobe.MIN_FREQUENCY_HZ,
            FlashMode.Strobe.MAX_FREQUENCY_HZ
        )
        _state.update { it.copy(selectedStrobeHz = clamped) }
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
