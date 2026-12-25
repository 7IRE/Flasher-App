package com.its7ire.flasher.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.its7ire.flasher.FlasherApp
import com.its7ire.flasher.MainActivity
import com.its7ire.flasher.R
import com.its7ire.flasher.data.audio.MicSyncEngine
import com.its7ire.flasher.data.torch.PatternEngine
import com.its7ire.flasher.data.torch.TorchController
import com.its7ire.flasher.domain.FlashMode
import com.its7ire.flasher.domain.FlasherContract
import com.its7ire.flasher.domain.FlasherContract.readAutoOffMs
import com.its7ire.flasher.domain.FlasherContract.readFlashMode
import com.its7ire.flasher.domain.FlasherStateRepository
import com.its7ire.flasher.domain.OutputTarget
import com.its7ire.flasher.domain.TorchHardwareState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Reliable foreground service executing steady torch, strobe, Morse, and Mic Sync modes.
 *
 * Uses `specialUse` by default (Option A — no CAMERA runtime permission required) and
 * dynamically switches to `microphone` ONLY when Mic Sync is active and `RECORD_AUDIO` is granted.
 */
class FlasherService : Service() {

    private lateinit var app: FlasherApp
    private lateinit var stateRepository: FlasherStateRepository
    private lateinit var torchController: TorchController
    private lateinit var patternEngine: PatternEngine
    private lateinit var micSyncEngine: MicSyncEngine
    private lateinit var notificationManager: NotificationManager
    private var powerManager: PowerManager? = null

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var patternJob: Job? = null
    private var autoOffJob: Job? = null
    private var hardwareObserverJob: Job? = null
    private var shutdownJob: Job? = null

    private var wakeLock: PowerManager.WakeLock? = null
    private var thermalListener: Any? = null
    private var batteryReceiverRegistered = false
    private var isInForeground = false
    private var currentMode: FlashMode = FlashMode.Off

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (currentMode is FlashMode.Off) return
            val threshold = stateRepository.state.value.userPrefs.batteryGuardPercent
            if (threshold <= 0 || intent == null) return

            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            if (isCharging) return

            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            if (level < 0 || scale <= 0) return

            val batteryPct = (level * 100) / scale
            if (batteryPct <= threshold) {
                stateRepository.setError(getString(R.string.error_battery_guard, batteryPct))
                shutdownCleanly()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        app = application as FlasherApp
        stateRepository = app.stateRepository
        torchController = app.torchController
        patternEngine = PatternEngine(torchController)
        micSyncEngine = MicSyncEngine(this, torchController)
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        ensureNotificationChannel()
        observeHardwareState()
        registerThermalGuard()
        registerBatteryGuard()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        if (action == null) {
            if (!isInForeground) stopSelf()
            return START_NOT_STICKY
        }

        when (action) {
            FlasherContract.ACTION_STOP -> {
                shutdownCleanly()
                return START_NOT_STICKY
            }

            FlasherContract.ACTION_START,
            FlasherContract.ACTION_UPDATE_MODE -> {
                val requestedMode = intent.readFlashMode() ?: FlashMode.Steady()
                val shouldResetTimer = action == FlasherContract.ACTION_START ||
                    intent.hasExtra(FlasherContract.EXTRA_AUTO_OFF_MS)
                val autoOffMs = if (shouldResetTimer) {
                    intent.readAutoOffMs() ?: stateRepository.state.value.autoOffDurationMs
                } else {
                    null
                }

                if (requestedMode is FlashMode.MicSync && !micSyncEngine.hasRecordAudioPermission()) {
                    stateRepository.setError(getString(R.string.error_mic_permission_required))
                    shutdownCleanly()
                    return START_NOT_STICKY
                }

                if (!ensureForeground(requestedMode)) {
                    stateRepository.setError(getString(R.string.error_fgs_start_failed))
                    shutdownCleanly()
                    return START_NOT_STICKY
                }

                activateMode(requestedMode, autoOffMs, resetAutoOff = shouldResetTimer)
                return START_NOT_STICKY
            }

            else -> {
                if (!isInForeground) stopSelf()
                return START_NOT_STICKY
            }
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (currentMode is FlashMode.Off || currentMode is FlashMode.MicSync) {
            shutdownCleanly()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        unregisterBatteryGuard()
        unregisterThermalGuard()
        releaseWakeLock()
        serviceScope.cancel()

        app.applicationScope.launch {
            torchController.setTorch(false)
        }
        stateRepository.markStopped()
        isInForeground = false
        currentMode = FlashMode.Off
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun activateMode(mode: FlashMode, autoOffMs: Long?, resetAutoOff: Boolean) {
        shutdownJob?.cancel()
        shutdownJob = null
        currentMode = mode
        stateRepository.setServiceRunning(true)
        stateRepository.setActiveMode(mode)
        stateRepository.clearError()

        updateNotification(mode)
        updateWakeLock(mode)
        if (resetAutoOff) {
            restartAutoOffTimer(autoOffMs)
        }

        patternJob?.cancel()
        patternJob = serviceScope.launch {
            val result = when (mode) {
                is FlashMode.Morse -> patternEngine.runMorse(
                    mode = mode,
                    onStep = { step, screenLit ->
                        stateRepository.setMorseProgress(step, screenLit)
                    }
                )
                is FlashMode.MicSync -> micSyncEngine.run(
                    config = mode.config,
                    onSample = { sample -> stateRepository.setMicSyncSample(sample) },
                    onMicInterrupted = {
                        stateRepository.setError(getString(R.string.error_mic_in_use))
                        shutdownCleanly()
                    }
                )
                else -> patternEngine.runMode(mode)
            }

            if (result.isFailure) {
                val errorMessage = when (mode) {
                    is FlashMode.MicSync -> result.exceptionOrNull()?.localizedMessage
                        ?: getString(R.string.error_mic_in_use)
                    else -> resolveHardwareErrorMessage(
                        torchController.hardwareState.value,
                        result.exceptionOrNull()?.localizedMessage
                    )
                }
                stateRepository.setError(errorMessage)
                shutdownCleanly()
            } else if ((mode is FlashMode.Morse && !mode.config.loop) ||
                (mode is FlashMode.Custom && !mode.loop)
            ) {
                shutdownCleanly()
            }
        }
    }

    private fun shutdownCleanly() {
        if (shutdownJob?.isActive == true) return
        currentMode = FlashMode.Off
        patternJob?.cancel()
        autoOffJob?.cancel()
        releaseWakeLock()

        shutdownJob = serviceScope.launch {
            withContext(NonCancellable) {
                torchController.setTorch(false)
            }
            stateRepository.markStopped()
            if (isInForeground) {
                ServiceCompat.stopForeground(this@FlasherService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                isInForeground = false
            }
            stopSelf()
        }
    }

    private fun ensureForeground(mode: FlashMode): Boolean {
        val notification = buildNotification(mode)
        val fgsType = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && mode is FlashMode.MicSync ->
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            else -> 0
        }

        return try {
            ServiceCompat.startForeground(
                this,
                FlasherContract.NOTIFICATION_ID,
                notification,
                fgsType
            )
            isInForeground = true
            true
        } catch (e: Exception) {
            stateRepository.setError(
                e.localizedMessage ?: getString(R.string.error_fgs_start_failed)
            )
            false
        }
    }

    private fun ensureNotificationChannel() {
        val channel = NotificationChannel(
            FlasherContract.NOTIFICATION_CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_description)
            setShowBadge(false)
        }
        notificationManager.createNotificationChannel(channel)
    }

    private fun buildNotification(mode: FlashMode): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, FlasherService::class.java).apply {
            action = FlasherContract.ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = when (mode) {
            is FlashMode.Strobe -> getString(R.string.notification_title_strobe, mode.safeFrequencyHz)
            is FlashMode.Morse -> getString(R.string.notification_title_morse, mode.config.message.take(24))
            is FlashMode.MicSync -> getString(R.string.notification_title_mic_sync)
            is FlashMode.Custom -> getString(R.string.notification_title_sequence)
            is FlashMode.Steady, FlashMode.Off -> getString(R.string.notification_title_steady)
        }

        return NotificationCompat.Builder(this, FlasherContract.NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_flash)
            .setContentTitle(title)
            .setContentText(getString(R.string.notification_text_tap_to_open))
            .setContentIntent(contentPendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(
                R.drawable.ic_stat_flash,
                getString(R.string.notification_action_stop),
                stopPendingIntent
            )
            .build()
    }

    private fun updateNotification(mode: FlashMode) {
        if (!isInForeground) return
        notificationManager.notify(FlasherContract.NOTIFICATION_ID, buildNotification(mode))
    }

    private fun updateWakeLock(mode: FlashMode) {
        val needsWakeLock = mode is FlashMode.Strobe ||
            mode is FlashMode.Morse ||
            mode is FlashMode.MicSync ||
            mode is FlashMode.Custom
        if (needsWakeLock) {
            val existing = wakeLock ?: powerManager?.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                FlasherContract.WAKE_LOCK_TAG
            )?.also {
                it.setReferenceCounted(false)
                wakeLock = it
            }
            if (existing != null && !existing.isHeld) {
                existing.acquire(FlasherContract.MAX_WAKE_LOCK_TIMEOUT_MS)
            }
        } else {
            releaseWakeLock()
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { lock ->
            if (lock.isHeld) {
                lock.release()
            }
        }
    }

    private fun restartAutoOffTimer(durationMs: Long?) {
        autoOffJob?.cancel()
        if (durationMs == null || durationMs <= 0L) {
            stateRepository.setAutoOff(durationMs = null, remainingMs = null)
            return
        }

        stateRepository.setAutoOff(durationMs = durationMs, remainingMs = durationMs)
        autoOffJob = serviceScope.launch {
            var remaining = durationMs
            while (remaining > 0L) {
                val step = remaining.coerceAtMost(1_000L)
                delay(step)
                remaining -= step
                stateRepository.setAutoOff(durationMs = durationMs, remainingMs = remaining)
            }
            shutdownCleanly()
        }
    }

    private fun observeHardwareState() {
        hardwareObserverJob = serviceScope.launch {
            torchController.hardwareState.collectLatest { hwState ->
                val mode = currentMode
                if (mode is FlashMode.Off) return@collectLatest
                // Screen-only Morse or Screen-only Mic Sync can keep running without rear torch.
                val torchRequired = when (mode) {
                    is FlashMode.Morse -> mode.config.target != OutputTarget.SCREEN
                    is FlashMode.MicSync -> mode.config.target == OutputTarget.TORCH
                    else -> true
                }
                if (!torchRequired) return@collectLatest

                when (hwState) {
                    TorchHardwareState.InUseByOtherApp -> {
                        stateRepository.setError(getString(R.string.error_torch_in_use))
                        shutdownCleanly()
                    }
                    TorchHardwareState.Unavailable -> {
                        stateRepository.setError(getString(R.string.error_torch_unavailable))
                        shutdownCleanly()
                    }
                    is TorchHardwareState.ThermalLimited -> {
                        stateRepository.setError(getString(R.string.error_torch_thermal))
                        shutdownCleanly()
                    }
                    is TorchHardwareState.Error -> {
                        stateRepository.setError(hwState.message)
                        shutdownCleanly()
                    }
                    TorchHardwareState.Available,
                    TorchHardwareState.Unknown -> Unit
                }
            }
        }
    }

    private fun registerThermalGuard() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val pm = powerManager ?: return
        val listener = PowerManager.OnThermalStatusChangedListener { status ->
            if (status >= PowerManager.THERMAL_STATUS_SEVERE && currentMode !is FlashMode.Off) {
                stateRepository.setHardwareState(TorchHardwareState.ThermalLimited())
                stateRepository.setError(getString(R.string.error_torch_thermal))
                shutdownCleanly()
            }
        }
        pm.addThermalStatusListener(mainExecutor, listener)
        thermalListener = listener
    }

    private fun unregisterThermalGuard() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val pm = powerManager ?: return
        val listener = thermalListener as? PowerManager.OnThermalStatusChangedListener ?: return
        try {
            pm.removeThermalStatusListener(listener)
        } catch (_: Exception) {
            // Safe cleanup.
        } finally {
            thermalListener = null
        }
    }

    private fun registerBatteryGuard() {
        if (batteryReceiverRegistered) return
        try {
            registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            batteryReceiverRegistered = true
        } catch (_: Exception) {
            batteryReceiverRegistered = false
        }
    }

    private fun unregisterBatteryGuard() {
        if (!batteryReceiverRegistered) return
        try {
            unregisterReceiver(batteryReceiver)
        } catch (_: IllegalArgumentException) {
            // Already unregistered.
        } finally {
            batteryReceiverRegistered = false
        }
    }

    private fun resolveHardwareErrorMessage(
        state: TorchHardwareState,
        fallback: String?
    ): String {
        return when (state) {
            TorchHardwareState.Unavailable -> getString(R.string.error_torch_unavailable)
            TorchHardwareState.InUseByOtherApp -> getString(R.string.error_torch_in_use)
            is TorchHardwareState.ThermalLimited -> getString(R.string.error_torch_thermal)
            is TorchHardwareState.Error -> state.message
            TorchHardwareState.Available,
            TorchHardwareState.Unknown -> getString(
                R.string.error_torch_generic,
                fallback ?: "unknown"
            )
        }
    }
}
