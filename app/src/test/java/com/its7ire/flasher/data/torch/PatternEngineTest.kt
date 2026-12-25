package com.its7ire.flasher.data.torch

import com.its7ire.flasher.FakeTorchController
import com.its7ire.flasher.domain.FlashMode
import com.its7ire.flasher.domain.TimedStep
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PatternEngineTest {

    @Test
    fun runMode_steadyTurnsTorchOn() = runBlocking {
        val fakeTorch = FakeTorchController()
        val engine = PatternEngine(fakeTorch, clockMs = { 0L }, delayFn = {})

        val result = engine.runMode(FlashMode.Steady)

        assertTrue(result.isSuccess)
        assertEquals(listOf(true), fakeTorch.events)
    }

    @Test
    fun runMode_offTurnsTorchOff() = runBlocking {
        val fakeTorch = FakeTorchController()
        val engine = PatternEngine(fakeTorch, clockMs = { 0L }, delayFn = {})

        val result = engine.runMode(FlashMode.Off)

        assertTrue(result.isSuccess)
        assertEquals(listOf(false), fakeTorch.events)
    }

    @Test
    fun runSteps_appliesDriftCompensationForIpcLatency() = runBlocking {
        var now = 0L
        val recordedDelays = mutableListOf<Long>()
        val fakeTorch = FakeTorchController()
        fakeTorch.onSetTorch = { now += 20L } // Simulate 20ms binder IPC cost

        val engine = PatternEngine(
            torchController = fakeTorch,
            clockMs = { now },
            delayFn = { ms ->
                recordedDelays.add(ms)
                now += ms
            }
        )

        val steps = listOf(
            TimedStep(isOn = true, durationMs = 200L),
            TimedStep(isOn = false, durationMs = 200L)
        )
        val result = engine.runSteps(steps, loop = false)

        assertTrue(result.isSuccess)
        assertEquals(listOf(true, false), fakeTorch.events)
        assertEquals(listOf(180L, 180L), recordedDelays)
    }

    @Test
    fun runSteps_propagatesHardwareFailureImmediately() = runBlocking {
        val fakeTorch = FakeTorchController().apply {
            failWith = IllegalStateException("Camera in use")
        }
        val engine = PatternEngine(fakeTorch, clockMs = { 0L }, delayFn = {})

        val result = engine.runSteps(listOf(TimedStep(true, 100L)), loop = true)

        assertTrue(result.isFailure)
        assertEquals("Camera in use", result.exceptionOrNull()?.message)
    }

    @Test
    fun runSteps_stopsCleanlyWhenCancelled() = runBlocking {
        val fakeTorch = FakeTorchController()
        var stepsExecuted = 0
        val engine = PatternEngine(
            torchController = fakeTorch,
            clockMs = { 0L },
            delayFn = {
                stepsExecuted++
                if (stepsExecuted >= 3) throw CancellationException("Stopped")
            }
        )

        val cancelled = try {
            engine.runMode(FlashMode.Strobe(frequencyHz = 2.0f))
            false
        } catch (_: CancellationException) {
            true
        }

        assertTrue(cancelled)
        assertEquals(listOf(true, false, true), fakeTorch.events)
    }
}
