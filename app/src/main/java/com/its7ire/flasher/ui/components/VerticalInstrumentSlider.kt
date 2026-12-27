package com.its7ire.flasher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.its7ire.flasher.ui.theme.NumericTextStyle

/**
 * Tactile vertical hardware slider with optional full-track gradient (rainbow hue, Kelvin blackbody,
 * saturation, tint, strobe warning zone, or beam strength). Supports tap-to-jump and smooth drag.
 */
@Composable
fun VerticalInstrumentSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    label: String,
    valueText: String,
    accessibilityLabel: String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onValueChangeFinished: (() -> Unit)? = null,
    enabled: Boolean = true,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    trackGradient: List<Color>? = null,
    thumbColor: Color = MaterialTheme.colorScheme.onSurface,
    trackHeight: Dp = 200.dp,
    trackWidth: Dp = 36.dp,
    columnWidth: Dp = maxOf(52.dp, trackWidth + 14.dp)
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val latestOnChange by rememberUpdatedState(onValueChange)
    val latestOnFinish by rememberUpdatedState(onValueChangeFinished)
    var measuredHeightPx by remember { mutableFloatStateOf(1f) }

    val trackShape = RoundedCornerShape(999.dp)
    val trackBg = MaterialTheme.colorScheme.surfaceContainerLowest
    val trackBorder = MaterialTheme.colorScheme.outlineVariant
    val thumbBorder = MaterialTheme.colorScheme.surface

    Column(
        modifier = modifier
            .width(columnWidth)
            .alpha(if (enabled) 1f else 0.45f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = valueText,
            style = NumericTextStyle,
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            textAlign = TextAlign.Center
        )

        Box(
            modifier = Modifier
                .width(trackWidth)
                .height(trackHeight)
                .clip(trackShape)
                .background(trackBg)
                .border(1.dp, trackBorder, trackShape)
                .onSizeChanged { measuredHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                .semantics {
                    contentDescription = accessibilityLabel
                    stateDescription = valueText
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        current = value.coerceIn(valueRange.start, valueRange.endInclusive),
                        range = valueRange
                    )
                    if (enabled) {
                        setProgress { target ->
                            val clamped = target.coerceIn(valueRange.start, valueRange.endInclusive)
                            latestOnChange(clamped)
                            latestOnFinish?.invoke()
                            true
                        }
                    }
                }
                .pointerInput(enabled, valueRange) {
                    if (!enabled) return@pointerInput
                    fun emitY(y: Float) {
                        val norm = (1f - (y / measuredHeightPx)).coerceIn(0f, 1f)
                        latestOnChange(valueRange.start + norm * span)
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        emitY(down.position.y)
                        drag(down.id) { change ->
                            change.consume()
                            emitY(change.position.y)
                        }
                        latestOnFinish?.invoke()
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pad = 4.dp.toPx()
                val innerWidth = size.width - pad * 2
                val innerHeight = size.height - pad * 2
                val corner = CornerRadius(innerWidth / 2f, innerWidth / 2f)

                if (trackGradient != null && trackGradient.size >= 2) {
                    // Full-track spectrum (e.g., Rainbow Hue, Kelvin, Saturation, Tint).
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = trackGradient.reversed(),
                            startY = pad,
                            endY = size.height - pad
                        ),
                        topLeft = Offset(pad, pad),
                        size = Size(innerWidth, innerHeight),
                        cornerRadius = corner
                    )
                } else {
                    val fillHeight = (innerHeight * fraction).coerceAtLeast(if (fraction > 0f) 6.dp.toPx() else 0f)
                    if (fillHeight > 0f) {
                        drawRoundRect(
                            color = accentColor,
                            topLeft = Offset(pad, pad + innerHeight - fillHeight),
                            size = Size(innerWidth, fillHeight),
                            cornerRadius = corner
                        )
                    }
                }

                // Crisp horizontal hardware thumb capsule.
                val thumbHeight = 11.dp.toPx()
                val thumbWidth = size.width - 6.dp.toPx()
                val thumbTop = (pad + (innerHeight - thumbHeight) * (1f - fraction))
                drawRoundRect(
                    color = thumbBorder,
                    topLeft = Offset((size.width - thumbWidth) / 2f - 1.5.dp.toPx(), thumbTop - 1.5.dp.toPx()),
                    size = Size(thumbWidth + 3.dp.toPx(), thumbHeight + 3.dp.toPx()),
                    cornerRadius = CornerRadius(thumbHeight, thumbHeight)
                )
                drawRoundRect(
                    color = thumbColor,
                    topLeft = Offset((size.width - thumbWidth) / 2f, thumbTop),
                    size = Size(thumbWidth, thumbHeight),
                    cornerRadius = CornerRadius(thumbHeight, thumbHeight)
                )
            }
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}
