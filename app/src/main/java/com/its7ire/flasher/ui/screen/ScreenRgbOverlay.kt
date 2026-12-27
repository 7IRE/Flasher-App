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
import com.its7ire.flasher.ui.components.ControlLockBanner
import com.its7ire.flasher.ui.theme.NightVisionRed
import com.its7ire.flasher.ui.theme.NumericTextStyle
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Fullscreen immersive Screen RGB / Photography Fill-Light / Mic-Sync visual surface.
 */
@Composable
fun ScreenRgbOverlay(
    config: ScreenRgbConfig,
    autoOffRemainingMs: Long?,
    isControlLocked: Boolean,
    isMicSyncActive: Boolean,
    micPalette: MicSyncPalette,
    micSample: MicSyncSample,
    onUnlock: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var showHud by remember { mutableStateOf(true) }
    var elapsedSec by remember { mutableFloatStateOf(0f) }

    BackHandler {
        if (!isControlLocked) onDismiss()
    }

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

    val isNightRed = config.effect == ScreenRgbEffect.NIGHT_RED && !isMicSyncActive
    val minBrightness = if (isNightRed) 0.05f else 0.08f
    val maxBrightness = if (isNightRed) 0.5f else 1.0f
    val clampedSliderValue = config.brightness.coerceIn(minBrightness, maxBrightness)
    val effectiveBrightness = (clampedSliderValue * sleepFadeFactor).coerceIn(0.03f, 1f)
    val displayedPercent = (
        ((clampedSliderValue - minBrightness) / (maxBrightness - minBrightness)) * 100f
        ).roundToInt().coerceIn(0, 100)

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
        Modifier
            .background(Color.Black)
            .background(reactiveColor.copy(alpha = sleepFadeFactor))
    } else {
        when (config.effect) {
            ScreenRgbEffect.SOLID -> Modifier
                .background(Color.Black)
                .background(primaryBase.copy(alpha = sleepFadeFactor))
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
                Modifier.background(Color(ColorUtils.hsvToArgb(hue, 1f, sleepFadeFactor)))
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
                val showFirst = ((elapsedSec * 2.5f).toInt() % 2) == 0
                val chosen = if (showFirst) primaryBase else secondaryBase
                Modifier
                    .background(Color.Black)
                    .background(chosen.copy(alpha = sleepFadeFactor))
            }
            ScreenRgbEffect.DUAL_SPLIT -> {
                val pos = config.splitPosition.coerceIn(0.1f, 0.9f)
                val stops = arrayOf(
                    0f to primaryBase.copy(alpha = sleepFadeFactor),
                    (pos - 0.08f).coerceAtLeast(0f) to primaryBase.copy(alpha = sleepFadeFactor),
                    (pos + 0.08f).coerceAtMost(1f) to secondaryBase.copy(alpha = sleepFadeFactor),
                    1f to secondaryBase.copy(alpha = sleepFadeFactor)
                )
                val brush = if (config.splitVertical) {
                    Brush.verticalGradient(colorStops = stops)
                } else {
                    Brush.horizontalGradient(colorStops = stops)
                }
                Modifier
                    .background(Color.Black)
                    .background(brush)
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
            .pointerInput(clampedSliderValue, isControlLocked, minBrightness, maxBrightness) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (isControlLocked) return@detectVerticalDragGestures
                    val delta = -dragAmount / 800f
                    onBrightnessChange((clampedSliderValue + delta).coerceIn(minBrightness, maxBrightness))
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
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.rgb_brightness_readout, displayedPercent),
                    style = NumericTextStyle,
                    color = Color.White
                )
                Slider(
                    value = clampedSliderValue,
                    onValueChange = onBrightnessChange,
                    valueRange = minBrightness..maxBrightness,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White
                    )
                )
                Text(
                    text = stringResource(R.string.rgb_hud_hint),
                    color = Color.White.copy(alpha = 0.85f)
                )
                if (!isMicSyncActive && config.effect == ScreenRgbEffect.SOLID &&
                    effectiveBrightness >= 0.85f &&
                    primaryBase.red > 0.85f && primaryBase.green > 0.85f && primaryBase.blue > 0.85f
                ) {
                    Text(
                        text = stringResource(R.string.rgb_oled_white_hint),
                        style = NumericTextStyle,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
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
