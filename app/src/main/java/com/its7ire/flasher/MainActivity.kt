package com.its7ire.flasher

import android.graphics.Color
import android.os.Bundle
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.its7ire.flasher.domain.ThemeMode
import com.its7ire.flasher.ui.screen.MainScreen
import com.its7ire.flasher.ui.screen.NightVisionOverlay
import com.its7ire.flasher.ui.theme.AppTheme
import com.its7ire.flasher.ui.viewmodel.FlashViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        val app = application as FlasherApp

        setContent {
            val viewModel: FlashViewModel = viewModel(
                factory = FlashViewModel.factory(
                    stateRepository = app.stateRepository,
                    flasherController = app.flasherController,
                    userPreferences = app.userPreferences
                )
            )
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDarkBars = when {
                state.isNightVisionActive -> true
                state.userPrefs.themeMode == ThemeMode.DARK -> true
                state.userPrefs.themeMode == ThemeMode.LIGHT -> false
                else -> systemDark
            }

            LaunchedEffect(useDarkBars) {
                val style = if (useDarkBars) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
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

                    if (state.isNightVisionActive) {
                        NightVisionOverlay(
                            brightness = state.nightVisionBrightness,
                            autoOffRemainingMs = state.autoOffRemainingMs,
                            onBrightnessChange = viewModel::setNightVisionBrightness,
                            onDismiss = { viewModel.setNightVisionActive(false) }
                        )
                    }
                }
            }
        }
    }
}
