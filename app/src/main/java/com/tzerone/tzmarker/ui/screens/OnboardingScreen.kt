package com.tzerone.tzmarker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tzerone.tzmarker.R
import com.tzerone.tzmarker.ui.components.MonoText
import com.tzerone.tzmarker.ui.components.PillButton
import com.tzerone.tzmarker.ui.components.StudioIcons
import com.tzerone.tzmarker.ui.theme.StudioTheme

@Composable
fun OnboardingScreen(
    overlayPermissionGranted: Boolean,
    onRequestOverlayPermission: () -> Unit,
    onCompleteOnboarding: () -> Unit,
) {
    val palette = StudioTheme.palette
    var step by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(step, overlayPermissionGranted) {
        if (step == 2 && overlayPermissionGranted) {
            onCompleteOnboarding()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MonoText(
                    text = stringResource(R.string.onboarding_step_counter, step + 1, 3),
                    color = palette.textMuted,
                )
                TextButton(
                    onClick = onCompleteOnboarding,
                    modifier = Modifier.testTag("onboarding_skip_button"),
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_skip),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = palette.textMuted,
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Surface(
                modifier = Modifier.size(196.dp),
                shape = RoundedCornerShape(24.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    OnboardingVectorIllustration(step = step)
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            val titleRes = when (step) {
                0 -> R.string.onboarding_title_1
                1 -> R.string.onboarding_title_2
                else -> R.string.onboarding_title_3
            }
            val bodyRes = when (step) {
                0 -> R.string.onboarding_body_1
                1 -> R.string.onboarding_body_2
                else -> R.string.onboarding_body_3
            }

            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.headlineMedium,
                color = palette.textPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(bodyRes),
                style = MaterialTheme.typography.bodyLarge,
                color = palette.textMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp),
            )

            Spacer(modifier = Modifier.weight(1.2f))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(3) { idx ->
                    val active = idx == step
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (active) 22.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (active) palette.accent else palette.border),
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            when {
                step < 2 -> {
                    PillButton(
                        text = stringResource(R.string.onboarding_next),
                        onClick = {
                            if (step == 1 && overlayPermissionGranted) {
                                onCompleteOnboarding()
                            } else {
                                step += 1
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_next_button"),
                        height = 56.dp,
                    )
                }
                overlayPermissionGranted -> {
                    PillButton(
                        text = stringResource(R.string.onboarding_get_started),
                        onClick = onCompleteOnboarding,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_finish_button"),
                        height = 56.dp,
                    )
                }
                else -> {
                    PillButton(
                        text = stringResource(R.string.onboarding_grant_overlay),
                        onClick = onRequestOverlayPermission,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_grant_button"),
                        height = 56.dp,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun OnboardingVectorIllustration(step: Int) {
    val palette = StudioTheme.palette
    val accent = palette.accent
    val muted = palette.border
    val textColor = palette.textPrimary

    when (step) {
        0 -> {
            Canvas(modifier = Modifier.size(128.dp)) {
                val stroke = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                drawRoundRect(
                    color = muted,
                    topLeft = Offset(14.dp.toPx(), 10.dp.toPx()),
                    size = Size(100.dp.toPx(), 108.dp.toPx()),
                    cornerRadius = CornerRadius(14.dp.toPx()),
                    style = stroke,
                )
                drawLine(
                    color = muted,
                    start = Offset(28.dp.toPx(), 32.dp.toPx()),
                    end = Offset(72.dp.toPx(), 32.dp.toPx()),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                val curve = Path().apply {
                    moveTo(28.dp.toPx(), 84.dp.toPx())
                    cubicTo(
                        48.dp.toPx(),
                        52.dp.toPx(),
                        72.dp.toPx(),
                        96.dp.toPx(),
                        98.dp.toPx(),
                        54.dp.toPx(),
                    )
                }
                drawPath(curve, color = accent, style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))
                drawCircle(
                    color = accent,
                    radius = 12.dp.toPx(),
                    center = Offset(94.dp.toPx(), 88.dp.toPx()),
                    style = stroke,
                )
            }
        }

        1 -> {
            // Floating bubble & adjacent popup control illustration
            Canvas(modifier = Modifier.size(128.dp)) {
                val stroke = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                drawRoundRect(
                    color = muted,
                    topLeft = Offset(14.dp.toPx(), 24.dp.toPx()),
                    size = Size(68.dp.toPx(), 52.dp.toPx()),
                    cornerRadius = CornerRadius(12.dp.toPx()),
                    style = stroke,
                )
                drawRoundRect(
                    color = accent.copy(alpha = 0.14f),
                    topLeft = Offset(24.dp.toPx(), 36.dp.toPx()),
                    size = Size(20.dp.toPx(), 20.dp.toPx()),
                    cornerRadius = CornerRadius(6.dp.toPx()),
                )
                drawRoundRect(
                    color = accent.copy(alpha = 0.14f),
                    topLeft = Offset(50.dp.toPx(), 36.dp.toPx()),
                    size = Size(20.dp.toPx(), 20.dp.toPx()),
                    cornerRadius = CornerRadius(6.dp.toPx()),
                )
                drawCircle(
                    color = accent,
                    radius = 16.dp.toPx(),
                    center = Offset(102.dp.toPx(), 50.dp.toPx()),
                )
                // Bottom X target indicator
                drawCircle(
                    color = muted,
                    radius = 12.dp.toPx(),
                    center = Offset(64.dp.toPx(), 102.dp.toPx()),
                    style = stroke,
                )
                drawLine(
                    color = textColor,
                    start = Offset(59.dp.toPx(), 97.dp.toPx()),
                    end = Offset(69.dp.toPx(), 107.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = textColor,
                    start = Offset(69.dp.toPx(), 97.dp.toPx()),
                    end = Offset(59.dp.toPx(), 107.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }

        else -> {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(palette.accentSoft)
                    .border(1.5.dp, palette.accentBorder, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = StudioIcons.Layers,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(40.dp),
                )
            }
        }
    }
}
