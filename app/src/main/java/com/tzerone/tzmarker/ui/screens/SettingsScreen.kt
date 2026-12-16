package com.tzerone.tzmarker.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tzerone.tzmarker.R
import com.tzerone.tzmarker.data.AppIconPreset
import com.tzerone.tzmarker.data.AppLanguage
import com.tzerone.tzmarker.data.AppThemeMode
import com.tzerone.tzmarker.data.BubbleIconPreset
import com.tzerone.tzmarker.data.DefaultToolPreference
import com.tzerone.tzmarker.data.ToolbarSize
import com.tzerone.tzmarker.data.UserSettings
import com.tzerone.tzmarker.ui.components.BadgeTone
import com.tzerone.tzmarker.ui.components.ColorPickerSheetContent
import com.tzerone.tzmarker.ui.components.CreditsDialog
import com.tzerone.tzmarker.ui.components.MonoText
import com.tzerone.tzmarker.ui.components.PillButton
import com.tzerone.tzmarker.ui.components.PillButtonStyle
import com.tzerone.tzmarker.ui.components.SectionCard
import com.tzerone.tzmarker.ui.components.SectionLabel
import com.tzerone.tzmarker.ui.components.SegmentedControl
import com.tzerone.tzmarker.ui.components.SettingRow
import com.tzerone.tzmarker.ui.components.StatusBadge
import com.tzerone.tzmarker.ui.components.StudioBottomSheet
import com.tzerone.tzmarker.ui.components.StudioIcons
import com.tzerone.tzmarker.ui.components.StudioSlider
import com.tzerone.tzmarker.ui.components.StudioSwitch
import com.tzerone.tzmarker.ui.theme.StudioRadii
import com.tzerone.tzmarker.ui.theme.StudioTheme
import com.tzerone.tzmarker.ui.viewmodel.PermissionSnapshot
import kotlin.math.roundToInt

private data class GradientIconPreview(
    val preset: AppIconPreset,
    val startColor: Color,
    val endColor: Color,
    val fgColor: Color,
)

private val BUBBLE_ICON_OPTIONS = listOf(
    Triple(BubbleIconPreset.PEN, R.drawable.ic_tz_mark, R.string.bubble_icon_pen),
    Triple(BubbleIconPreset.CROSSHAIR, R.drawable.ic_bubble_crosshair, R.string.bubble_icon_crosshair),
    Triple(BubbleIconPreset.SPARK, R.drawable.ic_bubble_spark, R.string.bubble_icon_spark),
    Triple(BubbleIconPreset.TARGET, R.drawable.ic_bubble_target, R.string.bubble_icon_target),
    Triple(BubbleIconPreset.BRUSH, R.drawable.ic_bubble_brush, R.string.bubble_icon_brush),
)

private val SOLID_ICON_PREVIEWS = listOf(
    Triple(AppIconPreset.COBALT, Color(0xFF2563EB), Color.White),
    Triple(AppIconPreset.MIDNIGHT, Color(0xFF0B0F14), Color(0xFF3B82F6)),
    Triple(AppIconPreset.STUDIO, Color.White, Color(0xFF2563EB)),
    Triple(AppIconPreset.CRIMSON, Color(0xFFDC2626), Color.White),
    Triple(AppIconPreset.EMERALD, Color(0xFF16A34A), Color.White),
    Triple(AppIconPreset.AMBER, Color(0xFFD97706), Color.White),
)

private val GRADIENT_ICON_PREVIEWS = listOf(
    GradientIconPreview(
        AppIconPreset.GRAD_OCEAN,
        Color(0xFF2563EB),
        Color(0xFF06B6D4),
        Color.White,
    ),
    GradientIconPreview(
        AppIconPreset.GRAD_SUNSET,
        Color(0xFFF97316),
        Color(0xFFEC4899),
        Color.White,
    ),
    GradientIconPreview(
        AppIconPreset.GRAD_AURORA,
        Color(0xFF10B981),
        Color(0xFF2563EB),
        Color.White,
    ),
    GradientIconPreview(
        AppIconPreset.GRAD_ROYAL,
        Color(0xFF7C3AED),
        Color(0xFF2563EB),
        Color.White,
    ),
    GradientIconPreview(
        AppIconPreset.GRAD_BERRY,
        Color(0xFFDC2626),
        Color(0xFF9333EA),
        Color.White,
    ),
    GradientIconPreview(
        AppIconPreset.GRAD_DUSK,
        Color(0xFF0F172A),
        Color(0xFF1E3A8A),
        Color(0xFF60A5FA),
    ),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    permissions: PermissionSnapshot,
    versionName: String,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetBubbleEnabled: (Boolean) -> Unit,
    onSetDefaultColor: (Int) -> Unit,
    onSetDefaultBrushSize: (Float) -> Unit,
    onSetBubbleSize: (Float) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetToolPenEnabled: (Boolean) -> Unit,
    onSetToolShapesEnabled: (Boolean) -> Unit,
    onSetToolNumberEnabled: (Boolean) -> Unit,
    onSetToolMoveEnabled: (Boolean) -> Unit,
    onSetToolColorEnabled: (Boolean) -> Unit,
    onSetToolSizeEnabled: (Boolean) -> Unit,
    onSetToolAutoFadeEnabled: (Boolean) -> Unit,
    onSetToolClearEnabled: (Boolean) -> Unit,
    onSetToolHighlightEnabled: (Boolean) -> Unit,
    onSetToolEraserEnabled: (Boolean) -> Unit,
    onSetToolTextEnabled: (Boolean) -> Unit,
    onSetToolLaserEnabled: (Boolean) -> Unit,
    onSetToolUndoEnabled: (Boolean) -> Unit,
    onSetToolRedoEnabled: (Boolean) -> Unit,
    onSetDefaultTool: (DefaultToolPreference) -> Unit,
    onSetOpacity: (Float) -> Unit,
    onSetAutoFadeEnabled: (Boolean) -> Unit,
    onSetAutoFadeDuration: (Int) -> Unit,
    onSetStylusOnly: (Boolean) -> Unit,
    onSetConfirmBeforeClear: (Boolean) -> Unit,
    onSetToolbarSize: (ToolbarSize) -> Unit,
    onSetBubbleOpacity: (Float) -> Unit,
    onSetBubbleIconPreset: (BubbleIconPreset) -> Unit,
    onPickCustomBubblePhoto: (android.net.Uri) -> Unit,
    onSetAppIconPreset: (AppIconPreset) -> Unit,
    onResetDefaults: () -> Unit,
    onFixOverlayPermission: () -> Unit,
    onFixNotificationPermission: () -> Unit,
    onFixBatteryOptimization: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = StudioTheme.palette
    var advancedExpanded by rememberSaveable { mutableStateOf(false) }
    var showColorSheet by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showToolSheet by remember { mutableStateOf(false) }
    var showCreditsDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) onPickCustomBubblePhoto(uri)
        },
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // BASIC SETTINGS
            SectionLabel(text = stringResource(R.string.settings_basic_section))
            SectionCard {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = stringResource(R.string.settings_theme),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = palette.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SegmentedControl(
                        options = listOf(
                            AppThemeMode.LIGHT to stringResource(R.string.theme_light),
                            AppThemeMode.DARK to stringResource(R.string.theme_dark),
                            AppThemeMode.SYSTEM to stringResource(R.string.theme_system),
                        ),
                        selected = settings.themeMode,
                        onSelect = onSetThemeMode,
                        testTagPrefix = "theme_segment",
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = palette.border)

                SettingRow(
                    icon = StudioIcons.Bubble,
                    title = stringResource(R.string.settings_bubble_enabled),
                    subtitle = stringResource(R.string.settings_bubble_enabled_desc),
                    trailing = {
                        StudioSwitch(
                            checked = settings.bubbleEnabled,
                            onCheckedChange = onSetBubbleEnabled,
                            modifier = Modifier.testTag("settings_bubble_switch"),
                        )
                    },
                )

                HorizontalDivider(thickness = 1.dp, color = palette.border)

                SettingRow(
                    icon = StudioIcons.Palette,
                    title = stringResource(R.string.settings_default_color),
                    subtitle = stringResource(R.string.settings_default_color_desc),
                    onClick = { showColorSheet = true },
                    modifier = Modifier.testTag("settings_color_row"),
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color(settings.defaultColorArgb))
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

                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Text(
                        text = stringResource(R.string.settings_default_size),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = palette.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    StudioSlider(
                        value = settings.defaultBrushSizeDp,
                        onValueChange = onSetDefaultBrushSize,
                        valueRange = 2f..40f,
                        valueLabel = "${settings.defaultBrushSizeDp.roundToInt()}dp",
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = palette.border)

                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_bubble_size),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = palette.textPrimary,
                            )
                            Text(
                                text = stringResource(R.string.settings_bubble_preview),
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                                color = palette.textMuted,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(98.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.background)
                                .border(1.dp, palette.border, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(settings.bubbleSizeDp.dp)
                                    .alpha(settings.bubbleOpacity)
                                    .clip(CircleShape)
                                    .background(palette.accent)
                                    .border(2.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = StudioIcons.BrandPen,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size((settings.bubbleSizeDp * 0.46f).dp),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    StudioSlider(
                        value = settings.bubbleSizeDp,
                        onValueChange = onSetBubbleSize,
                        valueRange = 40f..96f,
                        valueLabel = "${settings.bubbleSizeDp.roundToInt()}dp",
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = palette.border)

                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = stringResource(R.string.settings_language),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = palette.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SegmentedControl(
                        options = listOf(
                            AppLanguage.ENGLISH to stringResource(R.string.lang_english),
                            AppLanguage.BANGLA to stringResource(R.string.lang_bangla),
                            AppLanguage.SYSTEM to stringResource(R.string.lang_system),
                        ),
                        selected = settings.language,
                        onSelect = onSetLanguage,
                        testTagPrefix = "language_segment",
                    )
                }
            }

            // TOOLS SECTION (all 14 popup tools individually toggleable)
            SectionLabel(text = stringResource(R.string.settings_tools_section))
            SectionCard {
                Text(
                    text = stringResource(R.string.settings_tools_subtitle),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    color = palette.textMuted,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                )
                HorizontalDivider(thickness = 1.dp, color = palette.border)
                SettingRow(
                    icon = StudioIcons.BrandPen,
                    title = stringResource(R.string.tool_pen),
                    subtitle = stringResource(R.string.settings_tool_pen_desc),
                    trailing = {
                        StudioSwitch(
                            checked = settings.toolPenEnabled,
                            onCheckedChange = onSetToolPenEnabled,
                            modifier = Modifier.testTag("tool_toggle_pen"),
                        )
                    },
                )
                HorizontalDivider(thickness = 1.dp, color = palette.border)
                SettingRow(
                    icon = StudioIcons.Layers,
                    title = stringResource(R.string.tool_shapes),
                    subtitle = stringResource(R.string.settings_tool_shapes_desc),
                    trailing = {
                        StudioSwitch(
                            checked = settings.toolShapesEnabled,
                            onCheckedChange = onSetToolShapesEnabled,
                            modifier = Modifier.testTag("tool_toggle_shapes"),
                        )
                    },
                )
                HorizontalDivider(thickness = 1.dp, color = palette.border)
                SettingRow(
                    icon = StudioIcons.Sparkles,
                    title = stringResource(R.string.more_number_marker),
                    subtitle = stringResource(R.string.settings_tool_number_desc),
                    trailing = {
                        StudioSwitch(
                            checked = settings.toolNumberEnabled,
                            onCheckedChange = onSetToolNumberEnabled,
                            modifier = Modifier.testTag("tool_toggle_number"),
                        )
                    },
                )
                HorizontalDivider(thickness = 1.dp, color = palette.border)
                SettingRow(
                    icon = StudioIcons.Move,
                    title = stringResource(R.string.tool_move),
                    subtitle = stringResource(R.string.settings_tool_move_desc),
                    trailing = {
                        StudioSwitch(
                            checked = settings.toolMoveEnabled,
                            onCheckedChange = onSetToolMoveEnabled,
                            modifier = Modifier.testTag("tool_toggle_move"),
                        )
                    },
                )
                HorizontalDivider(thickness = 1.dp, color = palette.border)
                SettingRow(
                    icon = StudioIcons.Palette,
                    title = stringResource(R.string.tool_color),
                    subtitle = stringResource(R.string.settings_tool_color_desc),
                    trailing = {
                        StudioSwitch(
                            checked = settings.toolColorEnabled,
                            onCheckedChange = onSetToolColorEnabled,
                            modifier = Modifier.testTag("tool_toggle_color"),
                        )
                    },
                )
                HorizontalDivider(thickness = 1.dp, color = palette.border)
                SettingRow(
                    icon = StudioIcons.BrushSize,
                    title = stringResource(R.string.tool_size),
                    subtitle = stringResource(R.string.settings_tool_size_desc),
                    trailing = {
                        StudioSwitch(
                            checked = settings.toolSizeEnabled,
                            onCheckedChange = onSetToolSizeEnabled,
                            modifier = Modifier.testTag("tool_toggle_size"),
                        )
                    },
                )
                HorizontalDivider(thickness = 1.dp, color = palette.border)
                SettingRow(
                    icon = StudioIcons.Timer,
                    title = stringResource(R.string.more_auto_fade),
                    subtitle = stringResource(R.string.settings_tool_autofade_desc),
                    trailing = {
                        StudioSwitch(
                            checked = settings.toolAutoFadeEnabled,
                            onCheckedChange = onSetToolAutoFadeEnabled,
                            modifier = Modifier.testTag("tool_toggle_autofade"),
                        )
                    },
                )
                HorizontalDivider(thickness = 1.dp, color = palette.border)
                SettingRow(
                    icon = StudioIcons.Trash,
                    title = stringResource(R.string.tool_clear),
                    subtitle = stringResource(R.string.settings_tool_clear_desc),
                    trailing = {
                        StudioSwitch(
                            checked = settings.toolClearEnabled,
                            onCheckedChange = onSetToolClearEnabled,
                            modifier = Modifier.testTag("tool_toggle_clear"),
                        )
                    },
                )
                HorizontalDivider(thickness = 1.dp, color = palette.border)
                SettingRow(
                    icon = StudioIcons.BrushSize,
                    title = stringResource(R.string.tool_highlighter),
                    subtitle = stringResource(R.string.settings_tool_highlight_desc),
                    trailing = {
                        StudioSwitch(
                            checked = settings.toolHighlightEnabled,
                            onCheckedChange = onSetToolHighlightEnabled,
                            modifier = Modifier.testTag("tool_toggle_highlight"),
                        )
                    },
                )
                HorizontalDivider(thickness = 1.dp, color = palette.border)
                SettingRow(
                    icon = StudioIcons.Trash,
                    title = stringResource(R.string.tool_eraser),
                    subtitle = stringResource(R.string.settings_tool_eraser_desc),
                    trailing = {
                        StudioSwitch(
                            checked = settings.toolEraserEnabled,
                            onCheckedChange = onSetToolEraserEnabled,
                            modifier = Modifier.testTag("tool_toggle_eraser"),
                        )
                    },
                )
                HorizontalDivider(thickness = 1.dp, color = palette.border)
                SettingRow(
                    icon = StudioIcons.Stylus,
                    title = stringResource(R.string.more_text_label),
                    subtitle = stringResource(R.string.settings_tool_text_desc),
                    trailing = {
                        StudioSwitch(
                            checked = settings.toolTextEnabled,
                            onCheckedChange = onSetToolTextEnabled,
                            modifier = Modifier.testTag("tool_toggle_text"),
                        )
                    },
                )
                HorizontalDivider(thickness = 1.dp, color = palette.border)
                SettingRow(
                    icon = StudioIcons.Touch,
                    title = stringResource(R.string.more_laser),
                    subtitle = stringResource(R.string.settings_tool_laser_desc),
                    trailing = {
                        StudioSwitch(
                            checked = settings.toolLaserEnabled,
                            onCheckedChange = onSetToolLaserEnabled,
                            modifier = Modifier.testTag("tool_toggle_laser"),
                        )
                    },
                )
                HorizontalDivider(thickness = 1.dp, color = palette.border)
                SettingRow(
                    icon = StudioIcons.Reset,
                    title = stringResource(R.string.tool_undo),
                    subtitle = stringResource(R.string.settings_tool_undo_desc),
                    trailing = {
                        StudioSwitch(
                            checked = settings.toolUndoEnabled,
                            onCheckedChange = onSetToolUndoEnabled,
                            modifier = Modifier.testTag("tool_toggle_undo"),
                        )
                    },
                )
                HorizontalDivider(thickness = 1.dp, color = palette.border)
                SettingRow(
                    icon = StudioIcons.Reset,
                    title = stringResource(R.string.tool_redo),
                    subtitle = stringResource(R.string.settings_tool_redo_desc),
                    trailing = {
                        StudioSwitch(
                            checked = settings.toolRedoEnabled,
                            onCheckedChange = onSetToolRedoEnabled,
                            modifier = Modifier.testTag("tool_toggle_redo"),
                        )
                    },
                )
            }

            // ADVANCED SETTINGS
            SectionLabel(text = stringResource(R.string.settings_advanced_section))
            SectionCard {
                SettingRow(
                    icon = StudioIcons.Settings,
                    title = stringResource(
                        if (advancedExpanded) R.string.settings_advanced_hide else R.string.settings_advanced_show,
                    ),
                    onClick = { advancedExpanded = !advancedExpanded },
                    modifier = Modifier.testTag("settings_advanced_toggle"),
                    trailing = {
                        Icon(
                            imageVector = if (advancedExpanded) StudioIcons.ChevronUp else StudioIcons.ChevronDown,
                            contentDescription = null,
                            tint = palette.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )

                AnimatedVisibility(visible = advancedExpanded) {
                    Column {
                        HorizontalDivider(thickness = 1.dp, color = palette.border)
                        SettingRow(
                            icon = StudioIcons.BrandPen,
                            title = stringResource(R.string.settings_default_tool),
                            onClick = { showToolSheet = true },
                            trailing = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = toolLabel(settings.defaultTool),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textMuted,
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
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                            Text(
                                text = stringResource(R.string.settings_opacity),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = palette.textPrimary,
                            )
                            StudioSlider(
                                value = settings.opacity,
                                onValueChange = onSetOpacity,
                                valueRange = 0.2f..1.0f,
                                valueLabel = "${(settings.opacity * 100).roundToInt()}%",
                            )
                        }

                        HorizontalDivider(thickness = 1.dp, color = palette.border)
                        SettingRow(
                            icon = StudioIcons.Timer,
                            title = stringResource(R.string.settings_auto_fade),
                            subtitle = stringResource(R.string.settings_auto_fade_desc),
                            trailing = {
                                StudioSwitch(
                                    checked = settings.autoFadeEnabled,
                                    onCheckedChange = onSetAutoFadeEnabled,
                                )
                            },
                        )
                        if (settings.autoFadeEnabled) {
                            Column(modifier = Modifier.padding(start = 58.dp, end = 14.dp, bottom = 12.dp)) {
                                Text(
                                    text = stringResource(R.string.settings_auto_fade_duration),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                    color = palette.textMuted,
                                )
                                StudioSlider(
                                    value = settings.autoFadeDurationSec.toFloat(),
                                    onValueChange = { onSetAutoFadeDuration(it.roundToInt()) },
                                    valueRange = 3f..30f,
                                    valueLabel = "${settings.autoFadeDurationSec}s",
                                )
                            }
                        }

                        HorizontalDivider(thickness = 1.dp, color = palette.border)
                        SettingRow(
                            icon = StudioIcons.Stylus,
                            title = stringResource(R.string.settings_stylus_only),
                            subtitle = stringResource(R.string.settings_stylus_only_desc),
                            trailing = {
                                StudioSwitch(
                                    checked = settings.stylusOnly,
                                    onCheckedChange = onSetStylusOnly,
                                )
                            },
                        )

                        HorizontalDivider(thickness = 1.dp, color = palette.border)
                        SettingRow(
                            icon = StudioIcons.Trash,
                            title = stringResource(R.string.settings_confirm_clear),
                            subtitle = stringResource(R.string.settings_confirm_clear_desc),
                            trailing = {
                                StudioSwitch(
                                    checked = settings.confirmBeforeClear,
                                    onCheckedChange = onSetConfirmBeforeClear,
                                )
                            },
                        )

                        HorizontalDivider(thickness = 1.dp, color = palette.border)
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = stringResource(R.string.settings_toolbar_size),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = palette.textPrimary,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            SegmentedControl(
                                options = listOf(
                                    ToolbarSize.SMALL to stringResource(R.string.size_small),
                                    ToolbarSize.MEDIUM to stringResource(R.string.size_medium),
                                    ToolbarSize.LARGE to stringResource(R.string.size_large),
                                ),
                                selected = settings.toolbarSize,
                                onSelect = onSetToolbarSize,
                            )
                        }

                        HorizontalDivider(thickness = 1.dp, color = palette.border)
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                            Text(
                                text = stringResource(R.string.settings_bubble_opacity),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = palette.textPrimary,
                            )
                            StudioSlider(
                                value = settings.bubbleOpacity,
                                onValueChange = onSetBubbleOpacity,
                                valueRange = 0.4f..1.0f,
                                valueLabel = "${(settings.bubbleOpacity * 100).roundToInt()}%",
                            )
                        }

                        HorizontalDivider(thickness = 1.dp, color = palette.border)
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = stringResource(R.string.settings_bubble_icon),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = palette.textPrimary,
                            )
                            Text(
                                text = stringResource(R.string.settings_bubble_icon_desc),
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                                color = palette.textMuted,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                BUBBLE_ICON_OPTIONS.forEach { (preset, drawableRes, cdRes) ->
                                    val selected = settings.bubbleIconPreset == preset
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) palette.accent else palette.segmentedContainer)
                                            .border(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = if (selected) palette.accent else palette.border,
                                                shape = CircleShape,
                                            )
                                            .clickable { onSetBubbleIconPreset(preset) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            painter = painterResource(drawableRes),
                                            contentDescription = stringResource(cdRes),
                                            tint = if (selected) Color.White else palette.textPrimary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }

                                PillButton(
                                    text = stringResource(R.string.settings_bubble_photo),
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    },
                                    style = if (settings.bubbleIconPreset == BubbleIconPreset.CUSTOM_PHOTO) {
                                        PillButtonStyle.PRIMARY
                                    } else {
                                        PillButtonStyle.SECONDARY
                                    },
                                    icon = StudioIcons.Photo,
                                    height = 48.dp,
                                )
                            }
                        }

                        HorizontalDivider(thickness = 1.dp, color = palette.border)
                        // App icon customization: Existing solid color icons + new Gradient Colors section
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = stringResource(R.string.settings_app_icon),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = palette.textPrimary,
                            )
                            Text(
                                text = stringResource(R.string.settings_app_icon_desc),
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                                color = palette.textMuted,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SOLID_ICON_PREVIEWS.forEach { (preset, bgColor, fgColor) ->
                                    val selected = settings.appIconPreset == preset
                                    Surface(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clickable { onSetAppIconPreset(preset) }
                                            .testTag("app_icon_${preset.name.lowercase()}"),
                                        shape = RoundedCornerShape(14.dp),
                                        color = bgColor,
                                        border = BorderStroke(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) palette.accent else palette.border,
                                        ),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = StudioIcons.BrandPen,
                                                contentDescription = stringResource(appIconLabelRes(preset)),
                                                tint = fgColor,
                                                modifier = Modifier.size(24.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = stringResource(R.string.settings_app_icon_gradients),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    letterSpacing = 0.8.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = palette.textMuted,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                GRADIENT_ICON_PREVIEWS.forEach { item ->
                                    val selected = settings.appIconPreset == item.preset
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    colors = listOf(item.startColor, item.endColor),
                                                ),
                                            )
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) palette.accent else palette.border,
                                                shape = RoundedCornerShape(14.dp),
                                            )
                                            .clickable { onSetAppIconPreset(item.preset) }
                                            .testTag("app_icon_${item.preset.name.lowercase()}"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = StudioIcons.BrandPen,
                                            contentDescription = stringResource(appIconLabelRes(item.preset)),
                                            tint = item.fgColor,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(thickness = 1.dp, color = palette.border)
                        Box(modifier = Modifier.padding(14.dp)) {
                            PillButton(
                                text = stringResource(R.string.settings_reset_defaults),
                                onClick = { showResetDialog = true },
                                style = PillButtonStyle.DESTRUCTIVE,
                                icon = StudioIcons.Reset,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_reset_button"),
                            )
                        }
                    }
                }
            }

            // PERMISSIONS SECTION
            SectionLabel(text = stringResource(R.string.settings_permissions_section))
            SectionCard {
                SettingRow(
                    icon = StudioIcons.Layers,
                    title = stringResource(R.string.perm_overlay_title),
                    subtitle = stringResource(R.string.perm_overlay_desc),
                    trailing = {
                        if (permissions.overlayGranted) {
                            StatusBadge(
                                text = stringResource(R.string.permission_granted),
                                tone = BadgeTone.SUCCESS,
                            )
                        } else {
                            PillButton(
                                text = stringResource(R.string.permission_fix_it),
                                onClick = onFixOverlayPermission,
                                height = 40.dp,
                            )
                        }
                    },
                )

                HorizontalDivider(thickness = 1.dp, color = palette.border)

                SettingRow(
                    icon = StudioIcons.Bell,
                    title = stringResource(R.string.perm_notif_title),
                    subtitle = stringResource(R.string.perm_notif_desc),
                    trailing = {
                        if (permissions.notificationGranted) {
                            StatusBadge(
                                text = stringResource(R.string.permission_granted),
                                tone = BadgeTone.SUCCESS,
                            )
                        } else {
                            PillButton(
                                text = stringResource(R.string.permission_fix_it),
                                onClick = onFixNotificationPermission,
                                height = 40.dp,
                            )
                        }
                    },
                )

                HorizontalDivider(thickness = 1.dp, color = palette.border)

                SettingRow(
                    icon = StudioIcons.Battery,
                    title = stringResource(R.string.perm_battery_title),
                    subtitle = stringResource(R.string.perm_battery_desc),
                    trailing = {
                        if (permissions.batteryUnrestricted) {
                            StatusBadge(
                                text = stringResource(R.string.permission_unrestricted),
                                tone = BadgeTone.SUCCESS,
                            )
                        } else {
                            PillButton(
                                text = stringResource(R.string.permission_fix_it),
                                onClick = onFixBatteryOptimization,
                                style = PillButtonStyle.SECONDARY,
                                height = 40.dp,
                            )
                        }
                    },
                )
            }

            // ABOUT SECTION
            SectionLabel(text = stringResource(R.string.settings_about_section))
            SectionCard {
                SettingRow(
                    icon = StudioIcons.Info,
                    title = stringResource(R.string.app_name),
                    subtitle = stringResource(R.string.about_offline_note),
                    trailing = {
                        MonoText(
                            text = "v$versionName",
                            color = palette.textMuted,
                        )
                    },
                )
                HorizontalDivider(thickness = 1.dp, color = palette.border)
                SettingRow(
                    icon = StudioIcons.User,
                    title = stringResource(R.string.about_credits_title),
                    subtitle = stringResource(R.string.about_credits_subtitle),
                    onClick = { showCreditsDialog = true },
                    modifier = Modifier.testTag("settings_credits_row"),
                    trailing = {
                        Icon(
                            imageVector = StudioIcons.ChevronRight,
                            contentDescription = null,
                            tint = palette.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showColorSheet) {
        StudioBottomSheet(
            onDismissRequest = { showColorSheet = false },
            title = stringResource(R.string.color_picker_title),
        ) {
            ColorPickerSheetContent(
                currentColorArgb = settings.defaultColorArgb,
                onSelectColor = onSetDefaultColor,
                onDismiss = { showColorSheet = false },
            )
        }
    }

    if (showToolSheet) {
        StudioBottomSheet(
            onDismissRequest = { showToolSheet = false },
            title = stringResource(R.string.settings_default_tool),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DefaultToolPreference.entries.forEach { toolPref ->
                    val selected = toolPref == settings.defaultTool
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSetDefaultTool(toolPref)
                                showToolSheet = false
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) palette.accentSoft else palette.background,
                        border = BorderStroke(1.dp, if (selected) palette.accent else palette.border),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = toolLabel(toolPref),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = if (selected) palette.accent else palette.textPrimary,
                            )
                            if (selected) {
                                Icon(
                                    imageVector = StudioIcons.Check,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            shape = RoundedCornerShape(StudioRadii.dialog),
            containerColor = palette.surface,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textMuted,
            title = { Text(stringResource(R.string.settings_reset_confirm_title)) },
            text = { Text(stringResource(R.string.settings_reset_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetDefaults()
                    },
                    modifier = Modifier.testTag("confirm_reset_button"),
                ) {
                    Text(stringResource(R.string.action_reset), color = palette.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetDialog = false },
                    modifier = Modifier.testTag("cancel_reset_button"),
                ) {
                    Text(stringResource(R.string.action_cancel), color = palette.textPrimary)
                }
            },
        )
    }

    if (showCreditsDialog) {
        CreditsDialog(
            onDismiss = { showCreditsDialog = false },
        )
    }
}

@Composable
private fun toolLabel(pref: DefaultToolPreference): String {
    return when (pref) {
        DefaultToolPreference.PEN -> stringResource(R.string.tool_pen)
        DefaultToolPreference.HIGHLIGHTER -> stringResource(R.string.tool_highlighter)
        DefaultToolPreference.RECTANGLE -> stringResource(R.string.shape_rectangle)
        DefaultToolPreference.OVAL -> stringResource(R.string.shape_oval)
        DefaultToolPreference.LINE -> stringResource(R.string.shape_line)
        DefaultToolPreference.ARROW -> stringResource(R.string.shape_arrow)
        DefaultToolPreference.NUMBER_MARKER -> stringResource(R.string.more_number_marker)
        DefaultToolPreference.TEXT_LABEL -> stringResource(R.string.more_text_label)
        DefaultToolPreference.LASER -> stringResource(R.string.more_laser)
    }
}

private fun appIconLabelRes(preset: AppIconPreset): Int {
    return when (preset) {
        AppIconPreset.COBALT -> R.string.app_icon_cobalt
        AppIconPreset.MIDNIGHT -> R.string.app_icon_midnight
        AppIconPreset.STUDIO -> R.string.app_icon_studio
        AppIconPreset.CRIMSON -> R.string.app_icon_crimson
        AppIconPreset.EMERALD -> R.string.app_icon_emerald
        AppIconPreset.AMBER -> R.string.app_icon_amber
        AppIconPreset.GRAD_OCEAN -> R.string.app_icon_grad_ocean
        AppIconPreset.GRAD_SUNSET -> R.string.app_icon_grad_sunset
        AppIconPreset.GRAD_AURORA -> R.string.app_icon_grad_aurora
        AppIconPreset.GRAD_ROYAL -> R.string.app_icon_grad_royal
        AppIconPreset.GRAD_BERRY -> R.string.app_icon_grad_berry
        AppIconPreset.GRAD_DUSK -> R.string.app_icon_grad_dusk
    }
}
