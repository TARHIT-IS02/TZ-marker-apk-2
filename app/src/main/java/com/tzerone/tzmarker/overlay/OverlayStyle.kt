package com.tzerone.tzmarker.overlay

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.util.TypedValue
import androidx.core.content.res.ResourcesCompat
import com.tzerone.tzmarker.R

data class OverlayThemeColors(
    val isDark: Boolean,
    val accent: Int,
    val accentSoft: Int,
    val accentBorder: Int,
    val surface: Int,
    val surfaceFloating: Int,
    val border: Int,
    val textPrimary: Int,
    val textMuted: Int,
    val danger: Int,
    val dangerSoft: Int,
    val success: Int,
    val warning: Int,
    val divider: Int,
)

object OverlayStyle {
    fun colors(isDark: Boolean): OverlayThemeColors {
        return if (isDark) {
            OverlayThemeColors(
                isDark = true,
                accent = 0xFF3B82F6.toInt(),
                accentSoft = 0xFF172554.toInt(),
                accentBorder = 0xFF1E3A8A.toInt(),
                surface = 0xFF121821.toInt(),
                surfaceFloating = 0xF5121821.toInt(),
                border = 0xFF1F2937.toInt(),
                textPrimary = 0xFFF3F4F6.toInt(),
                textMuted = 0xFF9CA3AF.toInt(),
                danger = 0xFFEF4444.toInt(),
                dangerSoft = 0x33DC2626.toInt(),
                success = 0xFF16A34A.toInt(),
                warning = 0xFFD97706.toInt(),
                divider = 0xFF1F2937.toInt(),
            )
        } else {
            OverlayThemeColors(
                isDark = false,
                accent = 0xFF2860D8.toInt(),
                accentSoft = 0xFFE8EFFC.toInt(),
                accentBorder = 0xFFCDDCF9.toInt(),
                surface = 0xFFFAFBFD.toInt(),
                surfaceFloating = 0xF5FAFBFD.toInt(),
                border = 0xFFDDE1E8.toInt(),
                textPrimary = 0xFF1A1F29.toInt(),
                textMuted = 0xFF5D6675.toInt(),
                danger = 0xFFDC2626.toInt(),
                dangerSoft = 0xFFFEE2E2.toInt(),
                success = 0xFF16A34A.toInt(),
                warning = 0xFFD97706.toInt(),
                divider = 0xFFDDE1E8.toInt(),
            )
        }
    }

    fun dpToPx(context: Context, dp: Float): Float {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp,
            context.resources.displayMetrics,
        )
    }

    fun dpToPxInt(context: Context, dp: Float): Int = dpToPx(context, dp).toInt()

    fun spToPx(context: Context, sp: Float): Float {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            sp,
            context.resources.displayMetrics,
        )
    }

    fun interTypeface(context: Context): Typeface {
        return runCatching { ResourcesCompat.getFont(context, R.font.inter) }.getOrNull()
            ?: Typeface.SANS_SERIF
    }

    @Suppress("UNUSED_PARAMETER")
    fun banglaTypeface(context: Context): Typeface {
        return Typeface.SANS_SERIF
    }

    fun monoTypeface(context: Context): Typeface {
        return runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull()
            ?: Typeface.MONOSPACE
    }

    fun containsBengali(text: String): Boolean {
        for (ch in text) {
            if (ch in '\u0980'..'\u09FF') return true
        }
        return false
    }

    fun withAlpha(color: Int, alphaFraction: Float): Int {
        val a = (Color.alpha(color) * alphaFraction.coerceIn(0f, 1f)).toInt().coerceIn(0, 255)
        return (color and 0x00FFFFFF) or (a shl 24)
    }
}
