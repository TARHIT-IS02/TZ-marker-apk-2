package com.tzerone.tzmarker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tzerone.tzmarker.R
import com.tzerone.tzmarker.data.UserSettings
import com.tzerone.tzmarker.domain.OverlayMode
import com.tzerone.tzmarker.domain.OverlayUiState
import com.tzerone.tzmarker.ui.components.BadgeTone
import com.tzerone.tzmarker.ui.components.BrushSizeSheetContent
import com.tzerone.tzmarker.ui.components.ColorPickerSheetContent
import com.tzerone.tzmarker.ui.components.MonoText
import com.tzerone.tzmarker.ui.components.PillButton
import com.tzerone.tzmarker.ui.components.PillButtonStyle
import com.tzerone.tzmarker.ui.components.SectionCard
import com.tzerone.tzmarker.ui.components.SectionLabel
import com.tzerone.tzmarker.ui.components.SettingRow
import com.tzerone.tzmarker.ui.components.StatusBadge
import com.tzerone.tzmarker.ui.components.StudioBottomSheet
import com.tzerone.tzmarker.ui.components.StudioIcons
import com.tzerone.tzmarker.ui.components.StudioSwitch
import com.tzerone.tzmarker.ui.components.pulseRing
import com.tzerone.tzmarker.ui.theme.StudioRadii
import com.tzerone.tzmarker.ui.theme.StudioTheme
import com.tzerone.tzmarker.ui.viewmodel.PermissionSnapshot
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    settings: UserSettings,
    overlayState: OverlayUiState,
    permissions: PermissionSnapshot,
    onStartOrStopMarker: () -> Unit,
    onFixOverlayPermission: () -> Unit,
    onSetBubbleEnabled: (Boolean) -> Unit,
    onSelectColor: (Int) -> Unit,
    onChangeBrushSize: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = StudioTheme.palette
    var showColorSheet by remember { mutableStateOf(false) }
    var showSizeSheet by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        val viewportHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .heightIn(min = viewportHeight)
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (!permissions.overlayGranted || overlayState.overlayPermissionRevoked) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(StudioRadii.card),
                            color = palette.warningSoft,
                            border = BorderStroke(1.dp, palette.warning.copy(alpha = 0.35f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.surface),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = StudioIcons.ShieldAlert,
                                        contentDescription = null,
                                        tint = palette.warning,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.permission_overlay_missing_title),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.textPrimary,
                                    )
                                    Text(
                                        text = stringResource(R.string.permission_overlay_missing_body),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textMuted,
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                PillButton(
                                    text = stringResource(R.string.permission_fix_it),
                                    onClick = onFixOverlayPermission,
                                    height = 42.dp,
                                    modifier = Modifier.testTag("home_fix_permission_button"),
                                )
                            }
                        }
                    }

                    // Essential Quick Controls
                    SectionLabel(text = stringResource(R.string.home_quick_controls_title))
                    SectionCard {
                        SettingRow(
                            icon = StudioIcons.Bubble,
                            title = stringResource(R.string.home_floating_bubble),
                            subtitle = stringResource(R.string.home_floating_bubble_desc),
                            trailing = {
                                StudioSwitch(
                                    checked = settings.bubbleEnabled,
                                    onCheckedChange = onSetBubbleEnabled,
                                    modifier = Modifier.testTag("home_bubble_switch"),
                                )
                            },
                        )
                        HorizontalDivider(thickness = 1.dp, color = palette.border)
                        SettingRow(
                            icon = StudioIcons.Palette,
                            title = stringResource(R.string.home_current_color),
                            onClick = { showColorSheet = true },
                            modifier = Modifier.testTag("home_color_row"),
                            trailing = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color(overlayState.activeColorArgb))
                                            .border(1.dp, palette.border, CircleShape),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = StudioIcons.ChevronRight,
                                        contentDescription = null,
                                        tint = palette.textMuted,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            },
                        )
                        HorizontalDivider(thickness = 1.dp, color = palette.border)
                        SettingRow(
                            icon = StudioIcons.BrushSize,
                            title = stringResource(R.string.home_current_size),
                            onClick = { showSizeSheet = true },
                            modifier = Modifier.testTag("home_size_row"),
                            trailing = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    MonoText(
                                        text = "${overlayState.brushSizeDp.roundToInt()}dp",
                                        color = palette.textPrimary,
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = StudioIcons.ChevronRight,
                                        contentDescription = null,
                                        tint = palette.textMuted,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Primary Launch Card anchored at the bottom for easy one-handed reach
                SectionCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val isRunning = overlayState.serviceRunning
                        val badgeText = when {
                            !permissions.overlayGranted -> stringResource(R.string.status_permission_needed)
                            !isRunning -> stringResource(R.string.status_ready)
                            overlayState.mode == OverlayMode.DRAW -> stringResource(R.string.status_drawing)
                            else -> stringResource(R.string.status_passthrough)
                        }
                        val badgeTone = when {
                            !permissions.overlayGranted -> BadgeTone.WARNING
                            !isRunning -> BadgeTone.NEUTRAL
                            overlayState.mode == OverlayMode.DRAW -> BadgeTone.ACCENT
                            else -> BadgeTone.SUCCESS
                        }
                        StatusBadge(text = badgeText, tone = badgeTone)

                        Spacer(modifier = Modifier.height(14.dp))

                        PillButton(
                            text = stringResource(
                                if (isRunning) R.string.home_stop_marker else R.string.home_start_marker,
                            ),
                            onClick = {
                                if (!permissions.overlayGranted) {
                                    onFixOverlayPermission()
                                } else {
                                    onStartOrStopMarker()
                                }
                            },
                            style = if (isRunning) PillButtonStyle.DESTRUCTIVE else PillButtonStyle.PRIMARY,
                            icon = if (isRunning) StudioIcons.Stop else StudioIcons.Play,
                            height = 56.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .pulseRing(
                                    enabled = isRunning && overlayState.mode == OverlayMode.DRAW,
                                    color = palette.accent,
                                    cornerRadius = StudioRadii.button,
                                )
                                .testTag("start_marker_button"),
                        )
                    }
                }
            }
        }
    }

    if (showColorSheet) {
        StudioBottomSheet(
            onDismissRequest = { showColorSheet = false },
            title = stringResource(R.string.color_picker_title),
        ) {
            ColorPickerSheetContent(
                currentColorArgb = overlayState.activeColorArgb,
                onSelectColor = onSelectColor,
                onDismiss = { showColorSheet = false },
            )
        }
    }

    if (showSizeSheet) {
        StudioBottomSheet(
            onDismissRequest = { showSizeSheet = false },
            title = stringResource(R.string.home_current_size),
        ) {
            BrushSizeSheetContent(
                sizeDp = overlayState.brushSizeDp,
                colorArgb = overlayState.activeColorArgb,
                onSizeChange = onChangeBrushSize,
                onDismiss = { showSizeSheet = false },
            )
        }
    }
}
