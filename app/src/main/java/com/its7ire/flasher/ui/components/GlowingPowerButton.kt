package com.its7ire.flasher.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.its7ire.flasher.R
import com.its7ire.flasher.ui.theme.AppTheme

@Composable
fun GlowingPowerButton(
    isOn: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    isPulsingLit: Boolean = isOn,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    enabled: Boolean = true,
    hapticsEnabled: Boolean = true,
    size: Dp = 212.dp,
    caption: String? = null,
    stateText: String = stringResource(if (isOn) R.string.flasher_state_on else R.string.flasher_state_off)
) {
    val haptics = LocalHapticFeedback.current

    val glowAlpha by animateFloatAsState(
        targetValue = when {
            !isOn -> 0f
            isPulsingLit -> 1f
            else -> 0.4f
        },
        animationSpec = tween(durationMillis = if (isOn) 140 else 280),
        label = "HeroGlowAlpha"
    )

    val inactiveRingColor = MaterialTheme.colorScheme.outlineVariant
    val buttonSurface = if (isOn) {
        accentColor.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val iconTint = if (isOn) accentColor else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(size)
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawBehind {
                        val innerRadius = (size.toPx() * 0.28f)
                        val ringRadius = innerRadius + 16.dp.toPx()
                        val ringWidth = 3.5.dp.toPx()

                        if (glowAlpha > 0f) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        accentColor.copy(alpha = 0.55f * glowAlpha),
                                        accentColor.copy(alpha = 0.12f * glowAlpha),
                                        Color.Transparent
                                    ),
                                    radius = ringRadius + (46.dp.toPx() * glowAlpha)
                                ),
                                radius = ringRadius + 46.dp.toPx()
                            )
                        }

                        drawCircle(
                            color = if (isOn) accentColor.copy(alpha = 0.4f + 0.6f * glowAlpha) else inactiveRingColor,
                            radius = ringRadius,
                            style = Stroke(width = ringWidth)
                        )
                    }
            )

            Box(
                modifier = Modifier
                    .size(size * 0.56f)
                    .clip(CircleShape)
                    .background(buttonSurface)
                    .semantics { stateDescription = stateText }
                    .clickable(
                        enabled = enabled,
                        role = Role.Switch,
                        onClickLabel = contentDescription,
                        onClick = {
                            if (hapticsEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            onClick()
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = iconTint,
                    modifier = Modifier.size(size * 0.24f)
                )
            }
        }

        if (caption != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = caption,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun GlowingPowerButtonPreview() {
    AppTheme {
        var isOn by remember { mutableStateOf(true) }
        GlowingPowerButton(
            isOn = isOn,
            onClick = { isOn = !isOn },
            icon = Icons.Filled.PowerSettingsNew,
            contentDescription = stringResource(R.string.cd_power_button),
            caption = stringResource(if (isOn) R.string.power_hint_off else R.string.power_hint_on)
        )
    }
}
