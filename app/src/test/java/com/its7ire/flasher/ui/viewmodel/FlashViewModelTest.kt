package com.its7ire.flasher.ui.viewmodel

import com.its7ire.flasher.FakeFlasherController
import com.its7ire.flasher.FakeFlasherController.Command
import com.its7ire.flasher.FakePresetRepository
import com.its7ire.flasher.FakeUserPreferences
import com.its7ire.flasher.domain.FlashMode
import com.its7ire.flasher.domain.FlasherContract
import com.its7ire.flasher.domain.FlasherStateRepository
import com.its7ire.flasher.domain.PresetKind
import com.its7ire.flasher.domain.ScreenRgbEffect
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
    fun shortcutTorch_togglesOffWhenSteadyAlreadyActive() {
        val repo = FlasherStateRepository()
        val controller = FakeFlasherController()
        val viewModel = buildVm(repo, controller)

        repo.setServiceRunning(true)
        repo.setActiveMode(FlashMode.Steady())

        viewModel.handleShortcutAction(FlasherContract.SHORTCUT_TORCH)
        assertEquals(Command.Stop, controller.commands.last())
    }

    @Test
    fun screenRgbPreset_preservesKelvinAndTint() {
        val repo = FlasherStateRepository()
        val presets = FakePresetRepository()
        val viewModel = buildVm(repo, FakeFlasherController(), FakeUserPreferences(), presets)

        viewModel.selectTab(UiModeTab.SCREEN_RGB)
        viewModel.updateScreenRgbConfig { it.copy(useKelvin = true, kelvin = 3_200f, tint = 0.25f) }
        viewModel.saveCurrentAsPreset("Warm Studio")

        // Mutate away then recall preset
        viewModel.updateScreenRgbConfig { it.copy(useKelvin = false, kelvin = 6_500f, tint = 0f) }
        viewModel.applyPreset(viewModel.uiState.value.savedPresets.first())

        val recalled = viewModel.uiState.value.screenRgbConfig
        assertTrue(recalled.useKelvin)
        assertEquals(3_200f, recalled.kelvin, 0.1f)
        assertEquals(0.25f, recalled.tint, 0.01f)
    }

    @Test
    fun sequencePreset_savesAsSequenceAndRestoresSteps() {
        val repo = FlasherStateRepository()
        val controller = FakeFlasherController()
        val presets = FakePresetRepository()
        val viewModel = buildVm(repo, controller, FakeUserPreferences(), presets)

        viewModel.selectTab(UiModeTab.SEQUENCE)
        viewModel.saveCurrentAsPreset("My Blink")
        val saved = viewModel.uiState.value.savedPresets.first()
        assertEquals(PresetKind.SEQUENCE, saved.kind)

        viewModel.applyPreset(saved)
        val cmd = controller.commands.last() as Command.Start
        assertTrue(cmd.mode is FlashMode.Custom)
    }

    @Test
    fun previewStrobeFrequency_updatesStateWithoutIpcUntilCommit() {
        val repo = FlasherStateRepository()
        val controller = FakeFlasherController()
        val viewModel = buildVm(repo, controller)

        repo.setServiceRunning(true)
        repo.setActiveMode(FlashMode.Strobe(frequencyHz = 1.0f))

        viewModel.previewStrobeFrequency(2.5f)
        assertEquals(2.5f, viewModel.uiState.value.selectedStrobeHz, 0.01f)
        assertTrue(controller.commands.isEmpty())

        viewModel.commitStrobeFrequency()
        assertEquals(listOf(Command.UpdateMode(FlashMode.Strobe(frequencyHz = 2.5f))), controller.commands)
    }

    @Test
    fun updateMorseConfig_forcesScreenTargetOnFlashlessDevice() {
        val repo = FlasherStateRepository()
        repo.setFlashCapabilities(hasFlashUnit = false, maxStrengthLevel = 1)
        val viewModel = buildVm(repo)

        viewModel.updateMorseConfig { it.copy(target = com.its7ire.flasher.domain.OutputTarget.TORCH) }
        assertEquals(
            com.its7ire.flasher.domain.OutputTarget.SCREEN,
            viewModel.uiState.value.morseConfig.target
        )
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

    @Test
    fun renamePreset_updatesValidNameAndIgnoresBlank() {
        val repo = FlasherStateRepository()
        val presets = FakePresetRepository()
        val viewModel = buildVm(repo, FakeFlasherController(), FakeUserPreferences(), presets)

        viewModel.saveCurrentAsPreset("Original")
        val id = viewModel.uiState.value.savedPresets.first().id

        viewModel.renamePreset(id, "  Bike Commute  ")
        assertEquals("Bike Commute", viewModel.uiState.value.savedPresets.first().name)

        viewModel.renamePreset(id, "   ")
        assertEquals("Bike Commute", viewModel.uiState.value.savedPresets.first().name)
    }

    @Test
    fun sirenFullscreen_requiresPhotosensitiveWarningOnce() {
        val repo = FlasherStateRepository()
        val prefs = FakeUserPreferences()
        val viewModel = buildVm(repo, FakeFlasherController(), prefs)

        viewModel.selectTab(UiModeTab.SCREEN_RGB)
        viewModel.updateScreenRgbConfig { it.copy(effect = ScreenRgbEffect.SIREN) }
        viewModel.setScreenRgbFullscreen(true)

        assertTrue(viewModel.pendingSirenWarning.value)
        assertFalse(viewModel.uiState.value.isScreenRgbFullscreen)

        viewModel.dismissSirenWarning()
        assertFalse(viewModel.pendingSirenWarning.value)
        assertFalse(viewModel.uiState.value.isScreenRgbFullscreen)

        viewModel.setScreenRgbFullscreen(true)
        assertTrue(viewModel.pendingSirenWarning.value)

        viewModel.confirmSirenWarning()
        assertFalse(viewModel.pendingSirenWarning.value)
        assertTrue(prefs.stored.photosensitiveWarningAccepted)
        assertTrue(viewModel.uiState.value.isScreenRgbFullscreen)
        assertEquals(UiModeTab.SCREEN_RGB, viewModel.uiState.value.selectedTab)
    }

    @Test
    fun fullscreenFromMicSync_preservesMicSyncTabAndSkipsSirenWarning() {
        val repo = FlasherStateRepository()
        val viewModel = buildVm(repo)

        viewModel.selectTab(UiModeTab.MIC_SYNC)
        viewModel.updateScreenRgbConfig { it.copy(effect = ScreenRgbEffect.SIREN) }
        viewModel.setScreenRgbFullscreen(true)

        assertFalse(viewModel.pendingSirenWarning.value)
        assertTrue(viewModel.uiState.value.isScreenRgbFullscreen)
        assertEquals(UiModeTab.MIC_SYNC, viewModel.uiState.value.selectedTab)

        viewModel.setScreenRgbFullscreen(false)
        assertFalse(viewModel.uiState.value.isScreenRgbFullscreen)
        assertEquals(UiModeTab.MIC_SYNC, viewModel.uiState.value.selectedTab)
    }

    @Test
    fun presetMutations_areBlockedWhenControlLocked() {
        val repo = FlasherStateRepository()
        val presets = FakePresetRepository()
        val viewModel = buildVm(repo, FakeFlasherController(), FakeUserPreferences(), presets)

        viewModel.saveCurrentAsPreset("Keep Me")
        val id = viewModel.uiState.value.savedPresets.first().id

        viewModel.setControlLocked(true)
        viewModel.saveCurrentAsPreset("Should Fail")
        viewModel.renamePreset(id, "Renamed")
        viewModel.deletePreset(id)

        assertEquals(1, viewModel.uiState.value.savedPresets.size)
        assertEquals("Keep Me", viewModel.uiState.value.savedPresets.first().name)
    }

    @Test
    fun selectTab_previewSkipsServiceIpcUntilCommitted() {
        val repo = FlasherStateRepository()
        val controller = FakeFlasherController()
        val viewModel = buildVm(repo, controller)

        repo.setServiceRunning(true)
        repo.setActiveMode(FlashMode.Steady())

        viewModel.selectTab(UiModeTab.STROBE, commitLiveModeSwitch = false)
        assertEquals(UiModeTab.STROBE, viewModel.uiState.value.selectedTab)
        assertTrue(controller.commands.isEmpty())

        viewModel.selectTab(UiModeTab.STROBE, commitLiveModeSwitch = true)
        assertEquals(
            listOf(Command.UpdateMode(FlashMode.Strobe(frequencyHz = viewModel.uiState.value.selectedStrobeHz))),
            controller.commands
        )
    }
}
