package com.its7ire.flasher

import com.its7ire.flasher.data.torch.TorchController
import com.its7ire.flasher.domain.TorchHardwareState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeTorchController(
    override val hasFlashUnit: Boolean = true,
    override val maxStrengthLevel: Int = 1
) : TorchController {

    private val _hardwareState = MutableStateFlow<TorchHardwareState>(
        if (hasFlashUnit) TorchHardwareState.Available else TorchHardwareState.Unavailable
    )
    override val hardwareState: StateFlow<TorchHardwareState> = _hardwareState.asStateFlow()

    private val _isTorchLit = MutableStateFlow(false)
    override val isTorchLit: StateFlow<Boolean> = _isTorchLit.asStateFlow()

    val events = mutableListOf<Boolean>()
    var failWith: Throwable? = null
    var onSetTorch: ((Boolean) -> Unit)? = null

    override fun startObserving() = Unit
    override fun stopObserving() = Unit

    override suspend fun setTorch(turnOn: Boolean, strengthLevel: Int?): Result<Unit> {
        failWith?.let { return Result.failure(it) }
        events.add(turnOn)
        _isTorchLit.value = turnOn
        onSetTorch?.invoke(turnOn)
        return Result.success(Unit)
    }
}
