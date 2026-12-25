package com.its7ire.flasher

import android.app.Application
import com.its7ire.flasher.data.prefs.SharedPrefsPresetRepository
import com.its7ire.flasher.data.prefs.SharedPrefsUserPreferences
import com.its7ire.flasher.data.torch.Camera2TorchController
import com.its7ire.flasher.data.torch.TorchController
import com.its7ire.flasher.domain.FlasherController
import com.its7ire.flasher.domain.FlasherStateRepository
import com.its7ire.flasher.domain.PresetRepository
import com.its7ire.flasher.domain.UserPreferences
import com.its7ire.flasher.service.AndroidFlasherController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Application-scoped dependency container shared across UI, Foreground Service,
 * Quick Settings Tile, and future Glance Widget entry points.
 */
class FlasherApp : Application() {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var userPreferences: UserPreferences
        private set

    lateinit var presetRepository: PresetRepository
        private set

    lateinit var stateRepository: FlasherStateRepository
        private set

    lateinit var torchController: TorchController
        private set

    lateinit var flasherController: FlasherController
        private set

    override fun onCreate() {
        super.onCreate()
        userPreferences = SharedPrefsUserPreferences(this)
        presetRepository = SharedPrefsPresetRepository(this)
        stateRepository = FlasherStateRepository(
            initialPrefs = userPreferences.load(),
            initialPresets = presetRepository.loadAll()
        )
        torchController = Camera2TorchController(
            context = this,
            stateRepository = stateRepository
        )
        flasherController = AndroidFlasherController(
            context = this,
            stateRepository = stateRepository,
            torchController = torchController,
            applicationScope = applicationScope
        )
        torchController.startObserving()
    }
}
