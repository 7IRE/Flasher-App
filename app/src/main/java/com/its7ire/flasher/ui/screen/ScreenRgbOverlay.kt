package com.its7ire.flasher.ui.screen

import android.app.Activity
import android.view.WindowManager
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.its7ire.flasher.R
import com.its7ire.flasher.data.audio.MicSyncSample
import com.its7ire.flasher.domain.ColorUtils
import com.its7ire.flasher.domain.MicSyncPalette
import com.its7ire.flasher.domain.ScreenRgbConfig
import com.its7ire.flasher.domain.ScreenRgbEffect
import com.its7ire.flasher.ui.theme.NightVisionRed
import kotlin.math.PI
import kotlin.math.sin

/**
 * Fullscreen immersive Screen RGB / Photography Fill-Light / Mic-Sync visual surface.
 *
 * Overrides window brightness + keeps screen awake, supports Sleep Fade in the final 30s
 * of the auto-off timer, and strictly restores original screen brightness on exit.
 */
@Composable
fun ScreenRgbOverlay(
    config: ScreenRgbConfig,
    autoOffRemainingMs: Long?,
    isMicSyncActive: Boolean,
    micPalette: MicSyncPalette,
    micSample: MicSyncSample,
    onBrightnessChange: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var showHud by remember { mutableStateOf(true) }
    var elapsedSec by remember { mutableFloatStateOf(0f) }

    val needsAnimation = isMicSyncActive || config.effect in setOf(
        ScreenRgbEffect.BREATHING,
        ScreenRgbEffect.RAINBOW,
        ScreenRgbEffect.CANDLE_FLICKER,
        ScreenRgbEffect.SIREN
    )

    LaunchedEffect(needsAnimation) {
        if (!needsAnimation) return@LaunchedEffect
        var startNanos = -1L
        while (true) {
            withFrameNanos { frameNanos ->
                if (startNanos < 0L) startNanos = frameNanos
                elapsedSec = (frameNanos - startNanos) / 1_000_000_000f
            }
        }
    }

    val sleepFadeFactor = if (autoOffRemainingMs != null && autoOffRemainingMs in 1..30_000L) {
        (autoOffRemainingMs / 30_000f).coerceIn(0.08f, 1f)
    } else {
        1f
    }

    val baseBrightness = if (config.effect == ScreenRgbEffect.NIGHT_RED) {
        config.brightness.coerceIn(0.05f, 0.3f)
    } else {
        config.brightness.coerceIn(0.08f, 1f)
    }
    val effectiveBrightness = (baseBrightness * sleepFadeFactor).coerceIn(0.03f, 1f)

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

    val primaryBase = if (config.useKelvin) {
        Color(ColorUtils.kelvinToArgb(config.kelvin, config.tint))
    } else {
        Color(config.primaryColorArgb)
    }
    val secondaryBase = Color(config.secondaryColorArgb)

    val backgroundModifier = if (isMicSyncActive) {
        val reactiveColor = computeMicReactiveColor(
            palette = micPalette,
            sample = micSample,
            elapsedSec = elapsedSec,
            baseColor = primaryBase
        )
        Modifier.background(reactiveColor)
    } else {
        when (config.effect) {
            ScreenRgbEffect.SOLID -> Modifier.background(primaryBase.copy(alpha = sleepFadeFactor))
            ScreenRgbEffect.NIGHT_RED -> Modifier
                .background(Color.Black)
                .background(NightVisionRed.copy(alpha = (0.35f + 0.65f * sleepFadeFactor)))
            ScreenRgbEffect.BREATHING -> {
                val pulse = 0.25f + 0.75f * ((sin(elapsedSec * 1.4f * PI.toFloat()) + 1f) / 2f)
                Modifier
                    .background(Color.Black)
                    .background(primaryBase.copy(alpha = pulse * sleepFadeFactor))
            }
            ScreenRgbEffect.RAINBOW -> {
                val hue = (elapsedSec * 45f) % 360f
                Modifier.background(
                    Color(ColorUtils.hsvToArgb(hue, 1f, sleepFadeFactor))
                )
            }
            ScreenRgbEffect.CANDLE_FLICKER -> {
                val flicker = 0.72f +
                    0.18f * sin(elapsedSec * 7.3f) +
                    0.10f * sin(elapsedSec * 19.1f)
                val warm = Color(ColorUtils.kelvinToArgb(2_200f + flicker * 350f))
                Modifier
                    .background(Color.Black)
                    .background(warm.copy(alpha = flicker.coerceIn(0.4f, 1f) * sleepFadeFactor))
            }
            ScreenRgbEffect.SIREN -> {
                val showFirst = ((elapsedSec * 3.0f).toInt() % 2) == 0
                Modifier.background(if (showFirst) primaryBase else secondaryBase)
            }
            ScreenRgbEffect.DUAL_SPLIT -> {
                val pos = config.splitPosition.coerceIn(0.1f, 0.9f)
                val stops = arrayOf(
                    0f to primaryBase,
                    (pos - 0.08f).coerceAtLeast(0f) to primaryBase,
                    (pos + 0.08f).coerceAtMost(1f) to secondaryBase,
                    1f to secondaryBase
                )
                val brush = if (config.splitVertical) {
                    Brush.verticalGradient(colorStops = stops)
                } else {
                    Brush.horizontalGradient(colorStops = stops)
                }
                Modifier.background(brush)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(backgroundModifier)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { showHud = !showHud })
            }
            .pointerInput(config.brightness) {
                detectVerticalDragGestures { _, dragAmount ->
                    val delta = -dragAmount / 800f
                    onBrightnessChange((config.brightness + delta).coerceIn(0.08f, 1f))
                }
            }
    ) {
        AnimatedVisibility(
            visible = showHud,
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
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Slider(
                    value = config.brightness,
                    onValueChange = onBrightnessChange,
                    valueRange = 0.08f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White
                    )
                )
                Text(
                    text = stringResource(R.string.rgb_hud_hint),
                    color = Color.White.copy(alpha = 0.85f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
                ) {
                    Text(text = stringResource(R.string.rgb_exit))
                }
            }
        }
    }
}

private fun computeMicReactiveColor(
    palette: MicSyncPalette,
    sample: MicSyncSample,
    elapsedSec: Float,
    baseColor: Color
): Color {
    val beatBoost = if (sample.isBeat) 0.25f else 0f
    val value = (0.12f + sample.level * 0.88f + beatBoost).coerceIn(0f, 1f)
    return when (palette) {
        MicSyncPalette.NEON -> {
            val r = (sample.lowEnergy * 255f).toInt().coerceIn(0, 255)
            val g = (sample.midEnergy * 255f).toInt().coerceIn(0, 255)
            val b = (sample.highEnergy * 255f).toInt().coerceIn(0, 255)
            Color(ColorUtils.packArgb(255, r, g, b)).copy(alpha = value)
        }
        MicSyncPalette.BASS_WARM -> {
            val hue = (10f + sample.lowEnergy * 35f + sample.highEnergy * 20f) % 360f
            Color(ColorUtils.hsvToArgb(hue, 0.95f, value))
        }
        MicSyncPalette.RAINBOW -> {
            val hue = ((elapsedSec * 55f) + if (sample.isBeat) 45f else 0f) % 360f
            Color(ColorUtils.hsvToArgb(hue, 1f, value))
        }
        MicSyncPalette.SINGLE_COLOR -> baseColor.copy(alpha = value)
    }
}
