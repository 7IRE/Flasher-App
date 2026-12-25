package com.its7ire.flasher.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.its7ire.flasher.domain.FlashMode
import com.its7ire.flasher.domain.FlasherController
import com.its7ire.flasher.domain.FlasherState
import com.its7ire.flasher.domain.FlasherStateRepository
import kotlinx.coroutines.flow.StateFlow

/**
 * ViewModel exposing shared [FlasherState] and delegating service commands to [FlasherController].
 */
class FlashViewModel(
    private val stateRepository: FlasherStateRepository,
    private val flasherController: FlasherController
) : ViewModel() {

    val uiState: StateFlow<FlasherState> = stateRepository.state

    fun togglePower() {
        val current = uiState.value
        if (current.isOn) {
            flasherController.stop()
        } else {
            flasherController.start(
                mode = FlashMode.Steady,
                autoOffMs = current.autoOffDurationMs
            )
        }
    }

    fun setSteadyMode() {
        val current = uiState.value
        if (current.isServiceRunning) {
            flasherController.updateMode(FlashMode.Steady)
        } else {
            flasherController.start(
                mode = FlashMode.Steady,
                autoOffMs = current.autoOffDurationMs
            )
        }
    }

    fun setStrobeFrequency(frequencyHz: Float) {
        val mode = FlashMode.Strobe(frequencyHz = frequencyHz)
        stateRepository.setSelectedStrobeHz(mode.safeFrequencyHz)
        val current = uiState.value
        if (current.isServiceRunning) {
            flasherController.updateMode(mode)
        } else {
            flasherController.start(
                mode = mode,
                autoOffMs = current.autoOffDurationMs
            )
        }
    }

    fun setAutoOffDuration(durationMs: Long?) {
        stateRepository.setAutoOffDuration(durationMs)
    }

    fun dismissError() {
        stateRepository.clearError()
    }

    companion object {
        fun factory(
            stateRepository: FlasherStateRepository,
            flasherController: FlasherController
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(FlashViewModel::class.java)) {
                    "Unknown ViewModel class: ${modelClass.name}"
                }
                return FlashViewModel(stateRepository, flasherController) as T
            }
        }
    }
}
