package com.its7ire.flasher.data.torch

import com.its7ire.flasher.domain.TorchHardwareState
import kotlinx.coroutines.flow.StateFlow

/**
 * Hardware abstraction for controlling the device rear camera torch.
 */
interface TorchController {
    val hardwareState: StateFlow<TorchHardwareState>
    val isTorchLit: StateFlow<Boolean>
    val hasFlashUnit: Boolean
    val maxStrengthLevel: Int

    fun startObserving()
    fun stopObserving()

    /**
     * Turns the torch on or off. Implementations must serialize concurrent calls
     * so shutdown OFF calls never race behind an in-flight ON call.
     */
    suspend fun setTorch(turnOn: Boolean, strengthLevel: Int? = null): Result<Unit>
}
