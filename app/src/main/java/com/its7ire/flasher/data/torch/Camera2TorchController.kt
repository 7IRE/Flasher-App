package com.its7ire.flasher.data.torch

import android.content.Context
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.its7ire.flasher.R
import com.its7ire.flasher.domain.FlasherStateRepository
import com.its7ire.flasher.domain.TorchHardwareState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Camera2-backed [TorchController] that:
 * - Holds only [applicationContext] (never leaks an Activity)
 * - Caches the primary flash-capable rear camera ID once
 * - Serializes all hardware calls via a [Mutex]
 * - Observes [CameraManager.TorchCallback] for external state sync
 * - Reports typed [TorchHardwareState] errors instead of swallowing exceptions
 */
class Camera2TorchController(
    context: Context,
    private val stateRepository: FlasherStateRepository
) : TorchController {

    private val appContext = context.applicationContext
    private val cameraManager =
        appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

    private val torchMutex = Mutex()
    private val callbackHandler = Handler(Looper.getMainLooper())

    private val flashCameraId: String? = resolveFlashCameraId()
    override val hasFlashUnit: Boolean
        get() = flashCameraId != null

    override val maxStrengthLevel: Int = resolveMaxStrengthLevel()

    private val _hardwareState = MutableStateFlow<TorchHardwareState>(
        if (hasFlashUnit) TorchHardwareState.Available else TorchHardwareState.Unavailable
    )
    override val hardwareState: StateFlow<TorchHardwareState> = _hardwareState.asStateFlow()

    private val _isTorchLit = MutableStateFlow(false)
    override val isTorchLit: StateFlow<Boolean> = _isTorchLit.asStateFlow()

    @Volatile
    private var isObserving = false

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId != flashCameraId) return
            updateTorchLit(enabled)
            if (_hardwareState.value !is TorchHardwareState.ThermalLimited) {
                updateHardwareState(TorchHardwareState.Available)
            }
        }

        override fun onTorchModeUnavailable(cameraId: String) {
            if (cameraId != flashCameraId) return
            updateTorchLit(false)
            updateHardwareState(TorchHardwareState.InUseByOtherApp)
        }
    }

    init {
        stateRepository.setFlashCapabilities(hasFlashUnit, maxStrengthLevel)
        stateRepository.setHardwareState(_hardwareState.value)
    }

    override fun startObserving() {
        val manager = cameraManager ?: return
        if (!hasFlashUnit || isObserving) return
        try {
            manager.registerTorchCallback(torchCallback, callbackHandler)
            isObserving = true
        } catch (e: Exception) {
            updateHardwareState(
                TorchHardwareState.Error(
                    message = e.localizedMessage
                        ?: appContext.getString(R.string.error_torch_generic, e.javaClass.simpleName),
                    causeType = e.javaClass.simpleName
                )
            )
        }
    }

    override fun stopObserving() {
        val manager = cameraManager ?: return
        if (!isObserving) return
        try {
            manager.unregisterTorchCallback(torchCallback)
        } catch (_: IllegalArgumentException) {
            // Callback was already unregistered by the system.
        } finally {
            isObserving = false
        }
    }

    override suspend fun setTorch(turnOn: Boolean, strengthLevel: Int?): Result<Unit> =
        torchMutex.withLock {
            val manager = cameraManager
            val cameraId = flashCameraId
            if (manager == null || cameraId == null) {
                updateHardwareState(TorchHardwareState.Unavailable)
                updateTorchLit(false)
                return Result.failure(
                    IllegalStateException(appContext.getString(R.string.error_torch_unavailable))
                )
            }

            return try {
                if (turnOn &&
                    strengthLevel != null &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    maxStrengthLevel > 1
                ) {
                    val clamped = strengthLevel.coerceIn(1, maxStrengthLevel)
                    manager.turnOnTorchWithStrengthLevel(cameraId, clamped)
                } else {
                    manager.setTorchMode(cameraId, turnOn)
                }
                updateTorchLit(turnOn)
                updateHardwareState(TorchHardwareState.Available)
                Result.success(Unit)
            } catch (e: CameraAccessException) {
                val mappedState = mapCameraAccessException(e)
                updateHardwareState(mappedState)
                if (!turnOn) {
                    updateTorchLit(false)
                }
                Result.failure(e)
            } catch (e: IllegalArgumentException) {
                updateHardwareState(TorchHardwareState.Unavailable)
                updateTorchLit(false)
                Result.failure(e)
            } catch (e: SecurityException) {
                val error = TorchHardwareState.Error(
                    message = e.localizedMessage
                        ?: appContext.getString(R.string.error_torch_generic, e.javaClass.simpleName),
                    causeType = e.javaClass.simpleName
                )
                updateHardwareState(error)
                Result.failure(e)
            } catch (e: Exception) {
                val error = TorchHardwareState.Error(
                    message = e.localizedMessage
                        ?: appContext.getString(R.string.error_torch_generic, e.javaClass.simpleName),
                    causeType = e.javaClass.simpleName
                )
                updateHardwareState(error)
                Result.failure(e)
            }
        }

    private fun resolveFlashCameraId(): String? {
        val manager = cameraManager ?: return null
        return try {
            val ids = manager.cameraIdList
            var fallbackFlashId: String? = null
            for (id in ids) {
                val characteristics = manager.getCameraCharacteristics(id)
                val hasFlash = characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                if (!hasFlash) continue
                val facing = characteristics.get(CameraCharacteristics.LENS_FACING)
                if (facing == CameraCharacteristics.LENS_FACING_BACK) {
                    return id
                }
                if (fallbackFlashId == null) {
                    fallbackFlashId = id
                }
            }
            fallbackFlashId
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveMaxStrengthLevel(): Int {
        val manager = cameraManager ?: return 1
        val cameraId = flashCameraId ?: return 1
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return 1
        return try {
            val characteristics = manager.getCameraCharacteristics(cameraId)
            characteristics.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
        } catch (_: Exception) {
            1
        }
    }

    private fun mapCameraAccessException(exception: CameraAccessException): TorchHardwareState {
        return when (exception.reason) {
            CameraAccessException.CAMERA_IN_USE,
            CameraAccessException.MAX_CAMERAS_IN_USE -> TorchHardwareState.InUseByOtherApp

            CameraAccessException.CAMERA_DISABLED,
            CameraAccessException.CAMERA_DISCONNECTED,
            CameraAccessException.CAMERA_ERROR -> TorchHardwareState.Error(
                message = exception.localizedMessage
                    ?: appContext.getString(R.string.error_torch_generic, "Camera error"),
                causeType = "CameraAccessException(${exception.reason})"
            )

            else -> TorchHardwareState.Error(
                message = exception.localizedMessage
                    ?: appContext.getString(R.string.error_torch_generic, exception.reason.toString()),
                causeType = "CameraAccessException(${exception.reason})"
            )
        }
    }

    private fun updateTorchLit(isLit: Boolean) {
        _isTorchLit.value = isLit
        stateRepository.setTorchLit(isLit)
    }

    private fun updateHardwareState(state: TorchHardwareState) {
        _hardwareState.value = state
        stateRepository.setHardwareState(state)
    }
}
