package com.its7ire.flasher.ui.screen

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.its7ire.flasher.R
import com.its7ire.flasher.data.morse.MorseSymbolStep
import com.its7ire.flasher.ui.theme.NumericTextStyle

/**
 * Fullscreen max-brightness overlay for Screen / Both Morse transmissions.
 * Keeps the screen awake, restores previous brightness on exit, and stops cleanly on tap or Back.
 */
@Composable
fun ScreenMorseOverlay(
    colorArgb: Int,
    isLit: Boolean,
    activeStep: MorseSymbolStep?,
    onStop: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity

    BackHandler(onBack = onStop)

    DisposableEffect(activity) {
        val window = activity?.window
        val originalBrightness = window?.attributes?.screenBrightness
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        window?.let { win ->
            val attrs = win.attributes
            attrs.screenBrightness = 1.0f
            win.attributes = attrs
            win.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.let { win ->
                val attrs = win.attributes
                attrs.screenBrightness = originalBrightness
                win.attributes = attrs
                win.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    val bgColor = if (isLit) Color(colorArgb) else Color.Black
    val hintColor = if (isLit) Color.Black.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.7f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onStop() })
            }
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            activeStep?.let { step ->
                Text(
                    text = stringResource(
                        R.string.morse_active_char,
                        step.character.toString(),
                        step.symbol?.toString() ?: ""
                    ),
                    style = NumericTextStyle,
                    color = hintColor
                )
            }
            Text(
                text = stringResource(R.string.morse_screen_tap_to_stop),
                color = hintColor
            )
        }
    }
}
