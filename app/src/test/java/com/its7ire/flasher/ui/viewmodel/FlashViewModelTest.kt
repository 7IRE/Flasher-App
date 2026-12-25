package com.its7ire.flasher.ui.viewmodel

import com.its7ire.flasher.FakeFlasherController
import com.its7ire.flasher.FakeFlasherController.Command
import com.its7ire.flasher.domain.FlashMode
import com.its7ire.flasher.domain.FlasherStateRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FlashViewModelTest {

    @Test
    fun togglePower_startsSteadyWhenOff_stopsWhenOn() {
        val repo = FlasherStateRepository()
        val controller = FakeFlasherController()
        val viewModel = FlashViewModel(repo, controller)

        viewModel.togglePower()
        assertEquals(listOf(Command.Start(FlashMode.Steady, null)), controller.commands)

        repo.setActiveMode(FlashMode.Steady)
        repo.setServiceRunning(true)

        viewModel.togglePower()
        assertEquals(Command.Stop, controller.commands.last())
    }

    @Test
    fun setStrobeAndSteadyWhileRunning_useUpdateModeInsteadOfRestartingService() {
        val repo = FlasherStateRepository()
        val controller = FakeFlasherController()
        val viewModel = FlashViewModel(repo, controller)

        repo.setServiceRunning(true)
        repo.setActiveMode(FlashMode.Steady)

        viewModel.setStrobeFrequency(5.0f)
        assertEquals(
            listOf(Command.UpdateMode(FlashMode.Strobe(frequencyHz = 5.0f))),
            controller.commands
        )
        assertEquals(5.0f, viewModel.uiState.value.selectedStrobeHz)

        viewModel.setSteadyMode()
        assertEquals(Command.UpdateMode(FlashMode.Steady), controller.commands.last())
    }

    @Test
    fun setAutoOffDuration_isPassedOnNextStart() {
        val repo = FlasherStateRepository()
        val controller = FakeFlasherController()
        val viewModel = FlashViewModel(repo, controller)

        viewModel.setAutoOffDuration(120_000L)
        viewModel.togglePower()

        assertEquals(
            listOf(Command.Start(FlashMode.Steady, 120_000L)),
            controller.commands
        )
    }

    @Test
    fun dismissError_clearsRepositoryError() {
        val repo = FlasherStateRepository()
        val controller = FakeFlasherController()
        val viewModel = FlashViewModel(repo, controller)

        repo.setError("No flash")
        assertEquals("No flash", viewModel.uiState.value.lastError)

        viewModel.dismissError()
        assertNull(viewModel.uiState.value.lastError)
    }
}
