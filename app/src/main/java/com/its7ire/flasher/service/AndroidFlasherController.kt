package com.its7ire.flasher.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.its7ire.flasher.R
import com.its7ire.flasher.data.torch.TorchController
import com.its7ire.flasher.domain.FlashMode
import com.its7ire.flasher.domain.FlasherContract
import com.its7ire.flasher.domain.FlasherContract.putAutoOffMs
import com.its7ire.flasher.domain.FlasherContract.putFlashMode
import com.its7ire.flasher.domain.FlasherController
import com.its7ire.flasher.domain.FlasherStateRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Android implementation of [FlasherController] dispatching explicit intents to [FlasherService].
 */
class AndroidFlasherController(
    context: Context,
    private val stateRepository: FlasherStateRepository,
    private val torchController: TorchController,
    private val applicationScope: CoroutineScope
) : FlasherController {

    private val appContext = context.applicationContext

    override fun start(mode: FlashMode, autoOffMs: Long?) {
        if (mode is FlashMode.Off) {
            stop()
            return
        }

        val intent = Intent(appContext, FlasherService::class.java).apply {
            action = FlasherContract.ACTION_START
            putFlashMode(mode)
            putAutoOffMs(autoOffMs)
        }
        sendForegroundCommand(intent)
    }

    override fun updateMode(mode: FlashMode) {
        if (mode is FlashMode.Off) {
            stop()
            return
        }

        if (!stateRepository.state.value.isServiceRunning) {
            start(mode, stateRepository.state.value.autoOffDurationMs)
            return
        }

        val intent = Intent(appContext, FlasherService::class.java).apply {
            action = FlasherContract.ACTION_UPDATE_MODE
            putFlashMode(mode)
        }
        try {
            appContext.startService(intent)
        } catch (_: IllegalStateException) {
            sendForegroundCommand(intent)
        } catch (e: SecurityException) {
            stateRepository.setError(
                e.localizedMessage ?: appContext.getString(R.string.error_fgs_start_failed)
            )
        }
    }

    override fun stop() {
        val intent = Intent(appContext, FlasherService::class.java).apply {
            action = FlasherContract.ACTION_STOP
        }
        try {
            if (stateRepository.state.value.isServiceRunning) {
                appContext.startService(intent)
            } else {
                appContext.stopService(intent)
                stateRepository.markStopped()
                applicationScope.launch {
                    torchController.setTorch(false)
                }
            }
        } catch (_: IllegalStateException) {
            // If OS forbids startService from background, stop safely and force torch off.
            appContext.stopService(intent)
            stateRepository.markStopped()
            applicationScope.launch {
                torchController.setTorch(false)
            }
        } catch (_: SecurityException) {
            stateRepository.markStopped()
            applicationScope.launch {
                torchController.setTorch(false)
            }
        }
    }

    private fun sendForegroundCommand(intent: Intent) {
        try {
            ContextCompat.startForegroundService(appContext, intent)
        } catch (e: IllegalStateException) {
            stateRepository.setError(
                e.localizedMessage ?: appContext.getString(R.string.error_fgs_start_failed)
            )
            stateRepository.markStopped()
        } catch (e: SecurityException) {
            stateRepository.setError(
                e.localizedMessage ?: appContext.getString(R.string.error_fgs_start_failed)
            )
            stateRepository.markStopped()
        }
    }
}
