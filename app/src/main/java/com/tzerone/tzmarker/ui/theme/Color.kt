package com.tzerone.tzmarker.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

object KineColors {
    // Softer, low-glare Light tokens (comfortable on the eyes)
    val LightAccent = Color(0xFF2860D8)
    val LightAccentPressed = Color(0xFF1E4FC0)
    val LightAccentSoft = Color(0xFFE8EFFC)
    val LightAccentBorder = Color(0xFFCDDCF9)
    val LightAccentLight = Color(0xFF3B73E6)
    val LightBackground = Color(0xFFF1F3F6)
    val LightSurface = Color(0xFFFAFBFD)
    val LightBorder = Color(0xFFDDE1E8)
    val LightSegmentedBg = Color(0xFFE7EAEF)
    val LightTextPrimary = Color(0xFF1A1F29)
    val LightTextMuted = Color(0xFF5D6675)
    val LightInactive = Color(0xFF8C95A4)
    val LightSwitchTrackOff = Color(0xFFC5CCD7)

    // Well-balanced Dark tokens
    val DarkAccent = Color(0xFF3B82F6)
    val DarkAccentPressed = Color(0xFF2563EB)
    val DarkAccentSoft = Color(0x40172554)
    val DarkAccentSoftSolid = Color(0xFF172554)
    val DarkAccentBorder = Color(0xFF1E3A8A)
    val DarkBackground = Color(0xFF0B0F14)
    val DarkSurface = Color(0xFF121821)
    val DarkBorder = Color(0xFF1F2937)
    val DarkSegmentedBg = Color(0xFF1A2230)
    val DarkTextPrimary = Color(0xFFF3F4F6)
    val DarkTextMuted = Color(0xFF9CA3AF)
    val DarkInactive = Color(0xFF6B7280)
    val DarkSwitchTrackOff = Color(0xFF374151)

    // Semantic tokens
    val Success = Color(0xFF16A34A)
    val SuccessSoftLight = Color(0xFFDCFCE7)
    val SuccessSoftDark = Color(0x3316A34A)
    val Warning = Color(0xFFD97706)
    val WarningSoftLight = Color(0xFFFEF3C7)
    val WarningSoftDark = Color(0x33D97706)
    val Error = Color(0xFFDC2626)
    val ErrorSoftLight = Color(0xFFFEE2E2)
    val ErrorSoftDark = Color(0x33DC2626)
}

@Immutable
data class StudioPalette(
    val isDark: Boolean,
    val accent: Color,
    val accentPressed: Color,
    val accentSoft: Color,
    val accentBorder: Color,
    val background: Color,
    val surface: Color,
    val floatingSurface: Color,
    val border: Color,
    val segmentedContainer: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val inactive: Color,
    val switchTrackOff: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val error: Color,
    val errorSoft: Color,
)

val LightStudioPalette = StudioPalette(
    isDark = false,
    accent = KineColors.LightAccent,
    accentPressed = KineColors.LightAccentPressed,
    accentSoft = KineColors.LightAccentSoft,
    accentBorder = KineColors.LightAccentBorder,
    background = KineColors.LightBackground,
    surface = KineColors.LightSurface,
    floatingSurface = KineColors.LightSurface.copy(alpha = 0.96f),
    border = KineColors.LightBorder,
    segmentedContainer = KineColors.LightSegmentedBg,
    textPrimary = KineColors.LightTextPrimary,
    textMuted = KineColors.LightTextMuted,
    inactive = KineColors.LightInactive,
    switchTrackOff = KineColors.LightSwitchTrackOff,
    success = KineColors.Success,
    successSoft = KineColors.SuccessSoftLight,
    warning = KineColors.Warning,
    warningSoft = KineColors.WarningSoftLight,
    error = KineColors.Error,
    errorSoft = KineColors.ErrorSoftLight,
)

val DarkStudioPalette = StudioPalette(
    isDark = true,
    accent = KineColors.DarkAccent,
    accentPressed = KineColors.DarkAccentPressed,
    accentSoft = KineColors.DarkAccentSoft,
    accentBorder = KineColors.DarkAccentBorder,
    background = KineColors.DarkBackground,
    surface = KineColors.DarkSurface,
    floatingSurface = KineColors.DarkSurface.copy(alpha = 0.95f),
    border = KineColors.DarkBorder,
    segmentedContainer = KineColors.DarkSegmentedBg,
    textPrimary = KineColors.DarkTextPrimary,
    textMuted = KineColors.DarkTextMuted,
    inactive = KineColors.DarkInactive,
    switchTrackOff = KineColors.DarkSwitchTrackOff,
    success = KineColors.Success,
    successSoft = KineColors.SuccessSoftDark,
    warning = KineColors.Warning,
    warningSoft = KineColors.WarningSoftDark,
    error = KineColors.Error,
    errorSoft = KineColors.ErrorSoftDark,
)

val LocalStudioPalette = staticCompositionLocalOf { LightStudioPalette }

val LightMaterialColorScheme = lightColorScheme(
    primary = KineColors.LightAccent,
    onPrimary = Color.White,
    primaryContainer = KineColors.LightAccentSoft,
    onPrimaryContainer = KineColors.LightAccent,
    secondary = KineColors.LightAccentLight,
    onSecondary = Color.White,
    secondaryContainer = KineColors.LightSegmentedBg,
    onSecondaryContainer = KineColors.LightTextPrimary,
    background = KineColors.LightBackground,
    onBackground = KineColors.LightTextPrimary,
    surface = KineColors.LightSurface,
    onSurface = KineColors.LightTextPrimary,
    surfaceVariant = KineColors.LightSegmentedBg,
    onSurfaceVariant = KineColors.LightTextMuted,
    outline = KineColors.LightBorder,
    outlineVariant = KineColors.LightBorder,
    error = KineColors.Error,
    onError = Color.White,
    errorContainer = KineColors.ErrorSoftLight,
    onErrorContainer = KineColors.Error,
)

val DarkMaterialColorScheme = darkColorScheme(
    primary = KineColors.DarkAccent,
    onPrimary = Color.White,
    primaryContainer = KineColors.DarkAccentSoftSolid,
    onPrimaryContainer = Color.White,
    secondary = KineColors.DarkAccent,
    onSecondary = Color.White,
    secondaryContainer = KineColors.DarkSegmentedBg,
    onSecondaryContainer = KineColors.DarkTextPrimary,
    background = KineColors.DarkBackground,
    onBackground = KineColors.DarkTextPrimary,
    surface = KineColors.DarkSurface,
    onSurface = KineColors.DarkTextPrimary,
    surfaceVariant = KineColors.DarkSegmentedBg,
    onSurfaceVariant = KineColors.DarkTextMuted,
    outline = KineColors.DarkBorder,
    outlineVariant = KineColors.DarkBorder,
    error = KineColors.Error,
    onError = Color.White,
    errorContainer = KineColors.ErrorSoftDark,
    onErrorContainer = Color(0xFFFCA5A5),
)
