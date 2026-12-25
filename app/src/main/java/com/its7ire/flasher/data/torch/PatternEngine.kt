package com.its7ire.flasher.data.torch

import com.its7ire.flasher.data.morse.MorseEncoder
import com.its7ire.flasher.data.morse.MorseSymbolStep
import com.its7ire.flasher.domain.CustomPattern
import com.its7ire.flasher.domain.FlashMode
import com.its7ire.flasher.domain.OutputTarget
import com.its7ire.flasher.domain.TimedStep
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * Drift-compensated pattern runner for steady torch, strobe, Morse, and future timed sequences.
 *
 * Clock and delay functions are injectable so timing behavior is 100% unit-testable.
 */
class PatternEngine(
    private val torchController: TorchController,
    private val clockMs: () -> Long = { android.os.SystemClock.elapsedRealtime() },
    private val delayFn: suspend (Long) -> Unit = { delay(it) }
) {
    suspend fun runMode(mode: FlashMode): Result<Unit> {
        return when (mode) {
            FlashMode.Off -> torchController.setTorch(false)
            is FlashMode.Steady -> torchController.setTorch(true, mode.strengthLevel)
            is FlashMode.Strobe -> runSteps(mode.toSteps(), loop = true)
            is FlashMode.Morse -> runMorse(mode)
            is FlashMode.MicSync -> Result.success(Unit) // Driven by MicSyncEngine
            is FlashMode.Custom -> runSteps(CustomPattern.sanitize(mode.steps), loop = mode.loop)
        }
    }

    suspend fun runSteps(steps: List<TimedStep>, loop: Boolean): Result<Unit> {
        if (steps.isEmpty()) return Result.success(Unit)

        var nextDeadlineMs = clockMs()
        do {
            for (step in steps) {
                if (!currentCoroutineContext().isActive) {
                    return Result.success(Unit)
                }

                val result = torchController.setTorch(step.isOn)
                if (result.isFailure) return result

                nextDeadlineMs += step.durationMs.coerceAtLeast(0L)
                val now = clockMs()
                val sleepMs = nextDeadlineMs - now
                if (sleepMs > 0L) {
                    delayFn(sleepMs)
                } else {
                    nextDeadlineMs = now
                }
            }
        } while (loop && currentCoroutineContext().isActive)

        return Result.success(Unit)
    }

    suspend fun runMorse(
        mode: FlashMode.Morse,
        onStep: (MorseSymbolStep?, Boolean) -> Unit = { _, _ -> }
    ): Result<Unit> {
        val steps = MorseEncoder.compile(mode.config)
        if (steps.isEmpty()) return Result.success(Unit)

        val drivesTorch = mode.config.target == OutputTarget.TORCH ||
            mode.config.target == OutputTarget.BOTH
        val drivesScreen = mode.config.target == OutputTarget.SCREEN ||
            mode.config.target == OutputTarget.BOTH

        var nextDeadlineMs = clockMs()
        do {
            for (step in steps) {
                if (!currentCoroutineContext().isActive) {
                    onStep(null, false)
                    return Result.success(Unit)
                }

                onStep(step, drivesScreen && step.isOn)

                if (drivesTorch) {
                    val result = torchController.setTorch(step.isOn)
                    if (result.isFailure) {
                        onStep(null, false)
                        return result
                    }
                }

                nextDeadlineMs += step.durationMs.coerceAtLeast(0L)
                val now = clockMs()
                val sleepMs = nextDeadlineMs - now
                if (sleepMs > 0L) {
                    delayFn(sleepMs)
                } else {
                    nextDeadlineMs = now
                }
            }

            if (mode.config.loop && currentCoroutineContext().isActive) {
                onStep(null, false)
                if (drivesTorch) {
                    torchController.setTorch(false)
                }
                val pauseMs = mode.config.loopPauseMs.coerceIn(500L, 10_000L)
                delayFn(pauseMs)
                nextDeadlineMs = clockMs()
            }
        } while (mode.config.loop && currentCoroutineContext().isActive)

        onStep(null, false)
        if (drivesTorch) {
            torchController.setTorch(false)
        }
        return Result.success(Unit)
    }
}
