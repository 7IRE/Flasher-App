package com.its7ire.flasher.ui.viewmodel

import com.its7ire.flasher.FakeFlasherController
import com.its7ire.flasher.FakeFlasherController.Command
import com.its7ire.flasher.FakeUserPreferences
import com.its7ire.flasher.domain.FlashMode
import com.its7ire.flasher.domain.FlasherStateRepository
import com.its7ire.flasher.domain.ThemeMode
import com.its7ire.flasher.domain.UiModeTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FlashViewModelTest {

    @Test
    fun togglePower_startsSteadyWhenOff_stopsWhenOn() {
        val repo = FlasherStateRepository()
        val controller = FakeFlasherController()
        val viewModel = FlashViewModel(repo, controller, FakeUserPreferences())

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
        val viewModel = FlashViewModel(repo, controller, prefs)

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
        val viewModel = FlashViewModel(repo, controller, prefs)

        repo.setServiceRunning(true)
        repo.setActiveMode(FlashMode.Steady())

        viewModel.setStrobeFrequency(5.0f, activateIfOff = true)
        assertEquals(
            listOf(Command.UpdateMode(FlashMode.Strobe(frequencyHz = 5.0f))),
            controller.commands
        )
        assertEquals(5.0f, viewModel.uiState.value.selectedStrobeHz)

        viewModel.setSteadyMode()
        assertEquals(Command.UpdateMode(FlashMode.Steady()), controller.commands.last())
    }

    @Test
    fun controlLock_blocksToggleAndModeChanges() {
        val repo = FlasherStateRepository()
        val controller = FakeFlasherController()
        val viewModel = FlashViewModel(repo, controller, FakeUserPreferences())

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
        val viewModel = FlashViewModel(repo, FakeFlasherController(), prefs)

        viewModel.setThemeMode(ThemeMode.LIGHT)
        viewModel.setBatteryGuardPercent(15)
        viewModel.setHapticsEnabled(false)

        assertEquals(ThemeMode.LIGHT, prefs.stored.themeMode)
        assertEquals(ThemeMode.LIGHT, viewModel.uiState.value.userPrefs.themeMode)
        assertEquals(15, viewModel.uiState.value.userPrefs.batteryGuardPercent)
        assertFalse(viewModel.uiState.value.userPrefs.hapticsEnabled)
    }

    @Test
    fun dismissError_clearsRepositoryError() {
        val repo = FlasherStateRepository()
        val viewModel = FlashViewModel(repo, FakeFlasherController(), FakeUserPreferences())

        repo.setError("No flash")
        assertEquals("No flash", viewModel.uiState.value.lastError)

        viewModel.dismissError()
        assertNull(viewModel.uiState.value.lastError)
    }
}
