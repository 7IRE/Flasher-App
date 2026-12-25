package com.its7ire.flasher.service

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.its7ire.flasher.FlasherApp
import com.its7ire.flasher.R
import com.its7ire.flasher.domain.FlashMode
import com.its7ire.flasher.domain.TorchHardwareState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Android Quick Settings Tile offering 1-tap Torch toggle straight from the notification shade.
 */
class FlasherTileService : TileService() {

    private var scope: CoroutineScope? = null
    private var observeJob: Job? = null

    override fun onStartListening() {
        super.onStartListening()
        val app = application as FlasherApp
        val tileScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        scope = tileScope
        observeJob?.cancel()
        observeJob = tileScope.launch {
            app.stateRepository.state.collectLatest { state ->
                val tile = qsTile ?: return@collectLatest
                when {
                    !state.hasFlashUnit || state.hardwareState is TorchHardwareState.Unavailable -> {
                        tile.state = Tile.STATE_UNAVAILABLE
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            tile.subtitle = getString(R.string.status_unavailable)
                        }
                    }
                    state.isOn -> {
                        tile.state = Tile.STATE_ACTIVE
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            tile.subtitle = when (val mode = state.activeMode) {
                                is FlashMode.Steady -> getString(R.string.status_steady)
                                is FlashMode.Strobe -> getString(R.string.status_strobe, mode.safeFrequencyHz)
                                is FlashMode.Morse -> getString(R.string.status_morse)
                                is FlashMode.MicSync -> getString(R.string.status_mic_sync)
                                is FlashMode.Custom -> getString(R.string.status_sequence)
                                FlashMode.Off -> getString(R.string.status_off)
                            }
                        }
                    }
                    else -> {
                        tile.state = Tile.STATE_INACTIVE
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            tile.subtitle = getString(R.string.status_off)
                        }
                    }
                }
                tile.updateTile()
            }
        }
    }

    override fun onClick() {
        super.onClick()
        val app = application as FlasherApp
        val current = app.stateRepository.state.value
        if (!current.hasFlashUnit) return

        if (current.isOn) {
            app.flasherController.stop()
        } else {
            val strength = current.steadyStrengthLevel.takeIf { current.supportsTorchStrength }
            app.flasherController.start(
                mode = FlashMode.Steady(strengthLevel = strength),
                autoOffMs = current.autoOffDurationMs
            )
        }
    }

    override fun onStopListening() {
        observeJob?.cancel()
        scope?.cancel()
        scope = null
        super.onStopListening()
    }
}
