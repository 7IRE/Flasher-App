package com.its7ire.flasher.data.torch

import com.its7ire.flasher.domain.FlashMode
import com.its7ire.flasher.domain.TimedStep
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * Drift-compensated pattern runner for steady torch, strobe, and future timed sequences
 * (SOS, Morse, Custom Sequencer).
 *
 * Clock and delay functions are injectable so timing behavior is 100% unit-testable.
 */
class PatternEngine(
    private val torchController: TorchController,
    private val clockMs: () -> Long = { android.os.SystemClock.elapsedRealtime() },
    private val delayFn: suspend (Long) -> Unit = { delay(it) }
) {
    /**
     * Executes [mode] until cancelled or until a fatal hardware failure occurs.
     *
     * @return failure [Result] if torch activation failed, or [Result.success] when ended cleanly.
     */
    suspend fun runMode(mode: FlashMode): Result<Unit> {
        return when (mode) {
            FlashMode.Off -> torchController.setTorch(false)
            is FlashMode.Steady -> torchController.setTorch(true, mode.strengthLevel)
            is FlashMode.Strobe -> runSteps(mode.toSteps(), loop = true)
        }
    }

    /**
     * Plays a sequence of [TimedStep]s with monotonic drift compensation.
     */
    suspend fun runSteps(steps: List<TimedStep>, loop: Boolean): Result<Unit> {
        if (steps.isEmpty()) return Result.success(Unit)

        var nextDeadlineMs = clockMs()
        do {
            for (step in steps) {
                if (!currentCoroutineContext().isActive) {
                    return Result.success(Unit)
                }

                val result = torchController.setTorch(step.isOn)
                if (result.isFailure) {
                    return result
                }

                nextDeadlineMs += step.durationMs.coerceAtLeast(0L)
                val now = clockMs()
                val sleepMs = nextDeadlineMs - now
                if (sleepMs > 0L) {
                    delayFn(sleepMs)
                } else {
                    // Resync if IPC latency or Doze pushed us behind schedule.
                    nextDeadlineMs = now
                }
            }
        } while (loop && currentCoroutineContext().isActive)

        return Result.success(Unit)
    }
}
