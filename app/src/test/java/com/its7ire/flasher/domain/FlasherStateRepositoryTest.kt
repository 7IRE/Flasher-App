package com.its7ire.flasher.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FlasherStateRepositoryTest {

    @Test
    fun initialState_isOffAndIdle() {
        val repo = FlasherStateRepository()
        val state = repo.state.value
        assertEquals(FlashMode.Off, state.activeMode)
        assertFalse(state.isOn)
        assertFalse(state.isServiceRunning)
        assertFalse(state.isTorchLit)
        assertNull(state.lastError)
    }

    @Test
    fun setActiveMode_remembersLastStrobeFrequency() {
        val repo = FlasherStateRepository()
        repo.setActiveMode(FlashMode.Strobe(frequencyHz = 5.0f))
        assertEquals(5.0f, repo.state.value.selectedStrobeHz)
        assertTrue(repo.state.value.isOn)

        repo.setActiveMode(FlashMode.Steady())
        assertTrue(repo.state.value.activeMode is FlashMode.Steady)
        assertEquals(5.0f, repo.state.value.selectedStrobeHz)
    }

    @Test
    fun markStopped_resetsModeRunningAndRemainingTimer_preservesErrorAndDuration() {
        val repo = FlasherStateRepository()
        repo.setServiceRunning(true)
        repo.setActiveMode(FlashMode.Strobe(frequencyHz = 2.5f))
        repo.setAutoOff(durationMs = 60_000L, remainingMs = 15_000L)
        repo.setError("Camera busy")

        repo.markStopped()

        val state = repo.state.value
        assertEquals(FlashMode.Off, state.activeMode)
        assertFalse(state.isServiceRunning)
        assertEquals(60_000L, state.autoOffDurationMs)
        assertNull(state.autoOffRemainingMs)
        assertEquals("Camera busy", state.lastError)

        repo.clearError()
        assertNull(repo.state.value.lastError)
    }
}
