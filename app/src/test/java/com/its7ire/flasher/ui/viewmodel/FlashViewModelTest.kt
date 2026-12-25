package com.its7ire.flasher.ui.viewmodel

import com.its7ire.flasher.FakeFlasherController
import com.its7ire.flasher.FakeFlasherController.Command
import com.its7ire.flasher.FakePresetRepository
import com.its7ire.flasher.FakeUserPreferences
import com.its7ire.flasher.domain.FlashMode
import com.its7ire.flasher.domain.FlasherContract
import com.its7ire.flasher.domain.FlasherStateRepository
import com.its7ire.flasher.domain.PresetKind
import com.its7ire.flasher.domain.ThemeMode
import com.its7ire.flasher.domain.UiModeTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FlashViewModelTest {

    private fun buildVm(
        repo: FlasherStateRepository = FlasherStateRepository(),
        controller: FakeFlasherController = FakeFlasherController(),
        prefs: FakeUserPreferences = FakeUserPreferences(),
        presets: FakePresetRepository = FakePresetRepository()
    ): FlashViewModel = FlashViewModel(repo, controller, prefs, presets)

    @Test
    fun togglePower_startsSteadyWhenOff_stopsWhenOn() {
        val repo = FlasherStateRepository()
        val controller = FakeFlasherController()
        val viewModel = buildVm(repo, controller)

        viewModel.togglePower()
        assertEquals(listOf(Command.Start(FlashMode.Steady(), null)), controller.commands)

        repo.setActiveMode(FlashMode.Steady())
        repo.setServiceRunning(true)

        viewModel.togglePower()
        assertEquals(Command.Stop, controller.commands.last())
    }

    @Test
    fun highHzStrobe_requiresPhotosensitiveWarningConfirmationOnce() {
        val repo = FlasherStateRepository()
        val controller = FakeFlasherController()
        val prefs = FakeUserPreferences()
        val viewModel = buildVm(repo, controller, prefs)

        viewModel.setStrobeFrequency(5.0f, activateIfOff = true)
        assertTrue(controller.commands.isEmpty())
        assertNotNull(viewModel.pendingPhotosensitiveMode.value)

        viewModel.confirmPhotosensitiveWarning()
        assertNull(viewModel.pendingPhotosensitiveMode.value)
        assertTrue(prefs.stored.photosensitiveWarningAccepted)
        assertEquals(
            listOf(Command.Start(FlashMode.Strobe(frequencyHz = 5.0f), null)),
            controller.commands
        )
    }

    @Test
    fun setStrobeAndSteadyWhileRunning_useUpdateMode() {
        val repo = FlasherStateRepository()
        val controller = FakeFlasherController()
        val prefs = FakeUserPreferences()
        prefs.setPhotosensitiveWarningAccepted(true)
        repo.updateUserPrefs { prefs.stored }
        val viewModel = buildVm(repo, controller, prefs)

        repo.setServiceRunning(true)
        repo.setActiveMode(FlashMode.Steady())

        viewModel.setStrobeFrequency(5.0f, activateIfOff = true)
        assertEquals(
            listOf(Command.UpdateMode(FlashMode.Strobe(frequencyHz = 5.0f))),
            controller.commands
        )
        assertEquals(5.0f, viewModel.uiState.value.selectedStrobeHz)

        viewModel.setSteadyModeOrTab()
        assertEquals(Command.UpdateMode(FlashMode.Steady()), controller.commands.last())
    }

    private fun FlashViewModel.setSteadyModeOrTab() {
        selectTab(UiModeTab.STEADY)
    }

    @Test
    fun shortcutSos_switchesToMorseAndStartsSos() {
        val repo = FlasherStateRepository()
        val controller = FakeFlasherController()
        val viewModel = buildVm(repo, controller)

        viewModel.handleShortcutAction(FlasherContract.SHORTCUT_SOS)

        assertEquals(UiModeTab.MORSE, viewModel.uiState.value.selectedTab)
        val started = controller.commands.last() as Command.Start
        assertTrue(started.mode is FlashMode.Morse)
        assertEquals("SOS", (started.mode as FlashMode.Morse).config.message)
    }

    @Test
    fun saveAndDeletePreset_updatesRepositoryAndState() {
        val repo = FlasherStateRepository()
        val presets = FakePresetRepository()
        val viewModel = buildVm(repo, FakeFlasherController(), FakeUserPreferences(), presets)

        viewModel.selectTab(UiModeTab.STROBE)
        viewModel.setStrobeFrequency(3.0f)
        viewModel.saveCurrentAsPreset("Bike Light")

        val saved = viewModel.uiState.value.savedPresets
        assertEquals(1, saved.size)
        assertEquals("Bike Light", saved.first().name)
        assertEquals(PresetKind.STROBE, saved.first().kind)

        viewModel.deletePreset(saved.first().id)
        assertTrue(viewModel.uiState.value.savedPresets.isEmpty())
    }

    @Test
    fun controlLock_blocksToggleAndModeChanges() {
        val repo = FlasherStateRepository()
        val controller = FakeFlasherController()
        val viewModel = buildVm(repo, controller)

        viewModel.setControlLocked(true)
        viewModel.togglePower()
        viewModel.selectTab(UiModeTab.STROBE)
        assertTrue(controller.commands.isEmpty())
        assertEquals(UiModeTab.STEADY, viewModel.uiState.value.selectedTab)

        viewModel.setControlLocked(false)
        viewModel.togglePower()
        assertEquals(1, controller.commands.size)
    }

    @Test
    fun themeAndBatteryPreferences_persistAndUpdateState() {
        val repo = FlasherStateRepository()
        val prefs = FakeUserPreferences()
        val viewModel = buildVm(repo, FakeFlasherController(), prefs)

        viewModel.setThemeMode(ThemeMode.LIGHT)
        viewModel.setBatteryGuardPercent(15)
        viewModel.setHapticsEnabled(false)

        assertEquals(ThemeMode.LIGHT, prefs.stored.themeMode)
        assertEquals(ThemeMode.LIGHT, viewModel.uiState.value.userPrefs.themeMode)
        assertEquals(15, viewModel.uiState.value.userPrefs.batteryGuardPercent)
        assertFalse(viewModel.uiState.value.userPrefs.hapticsEnabled)
    }

    @Test
    fun customSequence_addsRemovesAndStartsCustomMode() {
        val repo = FlasherStateRepository()
        val controller = FakeFlasherController()
        val viewModel = buildVm(repo, controller)

        viewModel.selectTab(UiModeTab.SEQUENCE)
        val initialCount = viewModel.uiState.value.customSteps.size
        viewModel.addCustomStep(com.its7ire.flasher.domain.TimedStep(isOn = true, durationMs = 300L))
        assertEquals(initialCount + 1, viewModel.uiState.value.customSteps.size)

        viewModel.removeCustomStep(0)
        assertEquals(initialCount, viewModel.uiState.value.customSteps.size)

        viewModel.togglePower()
        val cmd = controller.commands.last() as Command.Start
        assertTrue(cmd.mode is FlashMode.Custom)
    }

    @Test
    fun hardwareTriggerPrefs_persistAndUpdateState() {
        val repo = FlasherStateRepository()
        val prefs = FakeUserPreferences()
        val viewModel = buildVm(repo, FakeFlasherController(), prefs)

        viewModel.setShakeToggleEnabled(true)
        viewModel.setVolumeToggleEnabled(true)

        assertTrue(prefs.stored.shakeToggleEnabled)
        assertTrue(prefs.stored.volumeToggleEnabled)
        assertTrue(viewModel.uiState.value.userPrefs.shakeToggleEnabled)
        assertTrue(viewModel.uiState.value.userPrefs.volumeToggleEnabled)
    }

    @Test
    fun dismissError_clearsRepositoryError() {
        val repo = FlasherStateRepository()
        val viewModel = buildVm(repo)

        repo.setError("No flash")
        assertEquals("No flash", viewModel.uiState.value.lastError)

        viewModel.dismissError()
        assertNull(viewModel.uiState.value.lastError)
    }
}
