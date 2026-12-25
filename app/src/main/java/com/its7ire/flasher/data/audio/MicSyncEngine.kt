package com.its7ire.flasher.data.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioRecordingConfiguration
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.its7ire.flasher.data.torch.TorchController
import com.its7ire.flasher.domain.MicSyncConfig
import com.its7ire.flasher.domain.OutputTarget
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive

/**
 * Privacy-first real-time microphone sync engine.
 *
 * Audio is analyzed strictly in RAM to extract loudness, bass/mid/high energy, and beat onsets.
 * Zero audio samples are ever recorded, persisted to disk, logged, or transmitted over the network.
 */
class MicSyncEngine(
    context: Context,
    private val torchController: TorchController,
    private val beatDetector: BeatDetector = BeatDetector(),
    private val cooldownGate: TorchCooldownGate = TorchCooldownGate()
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    @Volatile
    private var micLostToAnotherApp = false

    @Volatile
    private var activeAudioSessionId: Int = -1

    private val recordingCallback = object : AudioManager.AudioRecordingCallback() {
        override fun onRecordingConfigChanged(configs: MutableList<AudioRecordingConfiguration>?) {
            val sessionId = activeAudioSessionId
            if (configs == null || sessionId < 0) return
            val ours = configs.firstOrNull { it.clientAudioSessionId == sessionId }
            if (ours == null) {
                micLostToAnotherApp = true
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && ours.isClientSilenced) {
                micLostToAnotherApp = true
            }
        }
    }

    fun hasRecordAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun run(
        config: MicSyncConfig,
        onSample: (MicSyncSample) -> Unit,
        onMicInterrupted: () -> Unit
    ): Result<Unit> {
        if (!hasRecordAudioPermission()) {
            return Result.failure(SecurityException("RECORD_AUDIO permission not granted"))
        }

        val sampleRate = 16_000
        val channelConfig = AudioFormat.CHANNEL_IN_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelConfig, encoding)
        if (minBuf <= 0) {
            return Result.failure(IllegalStateException("AudioRecord unavailable on this device"))
        }
        val frameSize = 512 // ~32 ms frames at 16 kHz
        val bufferBytes = maxOf(minBuf, frameSize * 2)

        val audioRecord = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                channelConfig,
                encoding,
                bufferBytes
            )
        } catch (e: SecurityException) {
            return Result.failure(e)
        } catch (e: Exception) {
            return Result.failure(e)
        }

        if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
            audioRecord.release()
            return Result.failure(IllegalStateException("Failed to initialize AudioRecord"))
        }

        val drivesTorch = (config.target == OutputTarget.TORCH || config.target == OutputTarget.BOTH) &&
            torchController.hasFlashUnit

        beatDetector.reset()
        cooldownGate.reset()
        micLostToAnotherApp = false
        activeAudioSessionId = audioRecord.audioSessionId
        var torchPulseOn = false
        val buffer = ShortArray(frameSize)

        try {
            audioManager?.registerAudioRecordingCallback(recordingCallback, null)
            audioRecord.startRecording()

            while (currentCoroutineContext().isActive) {
                if (micLostToAnotherApp) {
                    onMicInterrupted()
                    break
                }

                val readCount = audioRecord.read(buffer, 0, frameSize)
                if (readCount <= 0) {
                    if (readCount == AudioRecord.ERROR_DEAD_OBJECT) {
                        onMicInterrupted()
                        break
                    }
                    continue
                }

                val sample = beatDetector.processFrame(
                    samples = buffer,
                    length = readCount,
                    sensitivity = config.sensitivity,
                    threshold = config.threshold,
                    smoothing = config.smoothing
                )
                onSample(sample)

                if (drivesTorch) {
                    val now = SystemClock.elapsedRealtime()
                    if (cooldownGate.shouldTrigger(now, sample.isBeat)) {
                        torchPulseOn = true
                        torchController.setTorch(true)
                    } else if (cooldownGate.shouldTurnOff(now, torchPulseOn)) {
                        torchPulseOn = false
                        torchController.setTorch(false)
                    }
                }
            }
            return Result.success(Unit)
        } catch (e: SecurityException) {
            return Result.failure(e)
        } catch (e: Exception) {
            return Result.failure(e)
        } finally {
            activeAudioSessionId = -1
            try {
                audioManager?.unregisterAudioRecordingCallback(recordingCallback)
            } catch (_: Exception) {
                // Safe cleanup.
            }
            try {
                if (audioRecord.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    audioRecord.stop()
                }
            } catch (_: Exception) {
                // Safe cleanup.
            }
            audioRecord.release()
            onSample(MicSyncSample())
            if (torchPulseOn) {
                torchController.setTorch(false)
            }
        }
    }
}
