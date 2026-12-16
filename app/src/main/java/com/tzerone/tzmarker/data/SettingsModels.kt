package com.tzerone.tzmarker.data

enum class AppThemeMode {
    LIGHT,
    DARK,
    SYSTEM,
}

enum class AppLanguage(val tag: String?) {
    ENGLISH("en"),
    BANGLA("bn"),
    SYSTEM(null),
}

enum class ToolbarSize {
    SMALL,
    MEDIUM,
    LARGE,
}

enum class BubbleIconPreset {
    PEN,
    CROSSHAIR,
    SPARK,
    TARGET,
    BRUSH,
    CUSTOM_PHOTO,
}

enum class AppIconPreset(val aliasClassName: String, val isGradient: Boolean = false) {
    COBALT("com.tzerone.tzmarker.MainActivityCobalt", isGradient = false),
    MIDNIGHT("com.tzerone.tzmarker.MainActivityMidnight", isGradient = false),
    STUDIO("com.tzerone.tzmarker.MainActivityStudio", isGradient = false),
    CRIMSON("com.tzerone.tzmarker.MainActivityCrimson", isGradient = false),
    EMERALD("com.tzerone.tzmarker.MainActivityEmerald", isGradient = false),
    AMBER("com.tzerone.tzmarker.MainActivityAmber", isGradient = false),
    GRAD_OCEAN("com.tzerone.tzmarker.MainActivityGradOcean", isGradient = true),
    GRAD_SUNSET("com.tzerone.tzmarker.MainActivityGradSunset", isGradient = true),
    GRAD_AURORA("com.tzerone.tzmarker.MainActivityGradAurora", isGradient = true),
    GRAD_ROYAL("com.tzerone.tzmarker.MainActivityGradRoyal", isGradient = true),
    GRAD_BERRY("com.tzerone.tzmarker.MainActivityGradBerry", isGradient = true),
    GRAD_DUSK("com.tzerone.tzmarker.MainActivityGradDusk", isGradient = true),
}

enum class DefaultToolPreference {
    PEN,
    HIGHLIGHTER,
    RECTANGLE,
    OVAL,
    LINE,
    ARROW,
    NUMBER_MARKER,
    TEXT_LABEL,
    LASER,
}

data class UserSettings(
    val onboardingCompleted: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val bubbleEnabled: Boolean = true,
    val defaultColorArgb: Int = 0xFFEF4444.toInt(),
    val defaultBrushSizeDp: Float = 6f,
    val bubbleSizeDp: Float = 56f,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val defaultTool: DefaultToolPreference = DefaultToolPreference.PEN,
    val opacity: Float = 1.0f,
    val autoFadeEnabled: Boolean = true,
    val autoFadeDurationSec: Int = 8,
    val stylusOnly: Boolean = false,
    val confirmBeforeClear: Boolean = false,
    val toolbarSize: ToolbarSize = ToolbarSize.MEDIUM,
    val bubbleOpacity: Float = 0.95f,
    val bubbleIconPreset: BubbleIconPreset = BubbleIconPreset.PEN,
    val customBubbleImagePath: String? = null,
    val appIconPreset: AppIconPreset = AppIconPreset.COBALT,
    // Toolbar tool toggles (default 8-tool lineup ON: Pen, Shapes, Number, Move, Color, Size, Auto-fade, Clear)
    val toolPenEnabled: Boolean = true,
    val toolShapesEnabled: Boolean = true,
    val toolNumberEnabled: Boolean = true,
    val toolMoveEnabled: Boolean = true,
    val toolColorEnabled: Boolean = true,
    val toolSizeEnabled: Boolean = true,
    val toolAutoFadeEnabled: Boolean = true,
    val toolClearEnabled: Boolean = true,
    // Extra optional toolbar tools (OFF by default)
    val toolHighlightEnabled: Boolean = false,
    val toolEraserEnabled: Boolean = false,
    val toolTextEnabled: Boolean = false,
    val toolLaserEnabled: Boolean = false,
    val toolUndoEnabled: Boolean = false,
    val toolRedoEnabled: Boolean = false,
)
