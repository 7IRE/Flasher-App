package com.its7ire.flasher

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.its7ire.flasher.data.sensor.ShakeTriggerController
import com.its7ire.flasher.domain.FlashMode
import com.its7ire.flasher.domain.OutputTarget
import com.its7ire.flasher.domain.ThemeMode
import com.its7ire.flasher.ui.screen.MainScreen
import com.its7ire.flasher.ui.screen.NightVisionOverlay
import com.its7ire.flasher.ui.screen.ScreenMorseOverlay
import com.its7ire.flasher.ui.screen.ScreenRgbOverlay
import com.its7ire.flasher.ui.theme.AppTheme
import com.its7ire.flasher.ui.viewmodel.FlashViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: FlashViewModel
    private lateinit var shakeTriggerController: ShakeTriggerController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        val app = application as FlasherApp
        viewModel = ViewModelProvider(
            this,
            FlashViewModel.factory(
                stateRepository = app.stateRepository,
                flasherController = app.flasherController,
                userPreferences = app.userPreferences,
                presetRepository = app.presetRepository
            )
        )[FlashViewModel::class.java]

        if (savedInstanceState == null) {
            viewModel.handleShortcutAction(intent?.action)
        }
        shakeTriggerController = ShakeTriggerController(
            context = this,
            onDoubleShake = { viewModel.togglePower() }
        )

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDarkBars = when {
                state.isNightVisionActive || state.isScreenRgbFullscreen -> true
                state.userPrefs.themeMode == ThemeMode.DARK -> true
                state.userPrefs.themeMode == ThemeMode.LIGHT -> false
                else -> systemDark
            }

            LaunchedEffect(useDarkBars) {
                val style = if (useDarkBars) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            LaunchedEffect(state.userPrefs.shakeToggleEnabled) {
                if (state.userPrefs.shakeToggleEnabled) {
                    shakeTriggerController.start()
                } else {
                    shakeTriggerController.stop()
                }
            }

            AppTheme(
                themeMode = state.userPrefs.themeMode,
                dynamicColor = state.userPrefs.dynamicColorEnabled
            ) {
                val snackbarHostState = remember { SnackbarHostState() }
                val coroutineScope = rememberCoroutineScope()

                Box(modifier = Modifier.fillMaxSize()) {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                    ) { innerPadding ->
                        MainScreen(
                            viewModel = viewModel,
                            onShowMessage = { message ->
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(message)
                                }
                            },
                            modifier = Modifier.padding(innerPadding)
                        )
                    }

                    val activeMorse = state.activeMode as? FlashMode.Morse
                    if (activeMorse != null && activeMorse.config.target != OutputTarget.TORCH) {
                        ScreenMorseOverlay(
                            colorArgb = activeMorse.config.screenColorArgb,
                            isLit = state.morseScreenLit,
                            activeStep = state.morseActiveStep,
                            onStop = { viewModel.togglePower() }
                        )
                    }

                    if (state.isScreenRgbFullscreen) {
                        ScreenRgbOverlay(
                            config = state.screenRgbConfig,
                            autoOffRemainingMs = state.autoOffRemainingMs,
                            isControlLocked = state.isControlLocked,
                            isMicSyncActive = state.activeMode is FlashMode.MicSync,
                            micPalette = state.micSyncConfig.palette,
                            micSample = state.micSyncSample,
                            onUnlock = { viewModel.setControlLocked(false) },
                            onBrightnessChange = { b ->
                                viewModel.updateScreenRgbConfig { it.copy(brightness = b) }
                            },
                            onDismiss = { viewModel.setScreenRgbFullscreen(false) }
                        )
                    }

                    if (state.isNightVisionActive) {
                        NightVisionOverlay(
                            brightness = state.nightVisionBrightness,
                            autoOffRemainingMs = state.autoOffRemainingMs,
                            isControlLocked = state.isControlLocked,
                            onUnlock = { viewModel.setControlLocked(false) },
                            onBrightnessChange = viewModel::setNightVisionBrightness,
                            onDismiss = { viewModel.setNightVisionActive(false) }
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (::viewModel.isInitialized && ::shakeTriggerController.isInitialized &&
            viewModel.uiState.value.userPrefs.shakeToggleEnabled
        ) {
            shakeTriggerController.start()
        }
    }

    override fun onStop() {
        if (::shakeTriggerController.isInitialized) {
            shakeTriggerController.stop()
        }
        super.onStop()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (::viewModel.isInitialized &&
            viewModel.uiState.value.userPrefs.volumeToggleEnabled &&
            !viewModel.uiState.value.isControlLocked &&
            (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)
        ) {
            viewModel.togglePower()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (::viewModel.isInitialized) {
            viewModel.handleShortcutAction(intent.action)
        }
    }
}
