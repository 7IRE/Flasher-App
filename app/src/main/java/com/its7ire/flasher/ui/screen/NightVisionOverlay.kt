package com.its7ire.flasher.ui.screen

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.its7ire.flasher.R
import com.its7ire.flasher.ui.components.ControlLockBanner
import com.its7ire.flasher.ui.theme.NightVisionRed
import com.its7ire.flasher.ui.theme.NightVisionRedText
import kotlin.math.roundToInt

/**
 * Fullscreen low-intensity deep-red Night Vision screen light.
 * Supports Sleep Fade during the final 30s of an active auto-off timer and
 * always restores the previous window brightness on exit.
 */
@Composable
fun NightVisionOverlay(
    brightness: Float,
    autoOffRemainingMs: Long?,
    isControlLocked: Boolean,
    onUnlock: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var showHud by remember { mutableStateOf(true) }

    BackHandler {
        if (!isControlLocked) onDismiss()
    }

    val sleepFadeFactor = if (autoOffRemainingMs != null && autoOffRemainingMs in 1..30_000L) {
        (autoOffRemainingMs / 30_000f).coerceIn(0.1f, 1f)
    } else {
        1f
    }
    val effectiveBrightness = (brightness * sleepFadeFactor).coerceIn(0.02f, 0.5f)

    DisposableEffect(activity) {
        val window = activity?.window
        val originalBrightness = window?.attributes?.screenBrightness
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.let { win ->
                val attrs = win.attributes
                attrs.screenBrightness = originalBrightness
                win.attributes = attrs
                win.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    LaunchedEffect(effectiveBrightness, activity) {
        activity?.window?.let { win ->
            val attrs = win.attributes
            attrs.screenBrightness = effectiveBrightness
            win.attributes = attrs
        }
    }

    val surfaceColor = NightVisionRed.copy(alpha = (0.35f + 0.65f * sleepFadeFactor).coerceIn(0.2f, 1f))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .background(surfaceColor)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { showHud = !showHud })
            }
            .pointerInput(brightness, isControlLocked) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (isControlLocked) return@detectVerticalDragGestures
                    val delta = -dragAmount / 900f
                    onBrightnessChange((brightness + delta).coerceIn(0.05f, 0.5f))
                }
            }
    ) {
        if (isControlLocked) {
            ControlLockBanner(
                onUnlock = onUnlock,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .safeDrawingPadding()
                    .padding(16.dp)
            )
        }

        AnimatedVisibility(
            visible = showHud && !isControlLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(
                        R.string.night_vision_brightness,
                        (brightness * 200).roundToInt().coerceIn(10, 100)
                    ),
                    color = NightVisionRedText
                )
                Slider(
                    value = brightness,
                    onValueChange = onBrightnessChange,
                    valueRange = 0.05f..0.5f,
                    colors = SliderDefaults.colors(
                        thumbColor = NightVisionRedText,
                        activeTrackColor = NightVisionRedText
                    )
                )
                Text(
                    text = stringResource(R.string.night_vision_hint),
                    color = NightVisionRedText.copy(alpha = 0.75f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.textButtonColors(contentColor = NightVisionRedText)
                ) {
                    Text(text = stringResource(R.string.night_vision_exit))
                }
            }
        }
    }
}
