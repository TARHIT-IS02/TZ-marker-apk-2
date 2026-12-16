package com.tzerone.tzmarker.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import com.tzerone.tzmarker.R

/**
 * Full-width bottom scrim with a soft vertical gradient and a large, elevated circular "X"
 * drop target shown while dragging the floating bubble to stop the active marking session.
 */
class DismissTargetView(context: Context) : View(context) {

    private var isDropHovered = false
    private var isDark = false
    private var bottomInsetPx = 0
    private var circleScale = 1.0f
    private var scaleAnimator: ValueAnimator? = null
    private val density = resources.displayMetrics.density

    private val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var scrimShaderHeight = -1

    private val circleFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val circleBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.25f * density
    }
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0x40000000
    }
    private val closeDrawable: Drawable? = ContextCompat.getDrawable(context, R.drawable.ic_dismiss_close)?.mutate()

    init {
        contentDescription = context.getString(R.string.cd_dismiss_target)
        isClickable = false
        isFocusable = false
    }

    fun getPreferredHeightPx(bottomInsetPx: Int): Int {
        this.bottomInsetPx = bottomInsetPx
        return OverlayStyle.dpToPxInt(context, 180f) + bottomInsetPx
    }

    fun getCircleCenterOffsetFromBottomPx(): Float {
        return bottomInsetPx + OverlayStyle.dpToPx(context, 72f)
    }

    fun setTheme(isDark: Boolean) {
        if (this.isDark != isDark) {
            this.isDark = isDark
            scrimShaderHeight = -1
            invalidate()
        }
    }

    fun setDropHovered(hovered: Boolean) {
        if (this.isDropHovered != hovered) {
            this.isDropHovered = hovered
            scaleAnimator?.cancel()
            val targetScale = if (hovered) 1.18f else 1.0f
            scaleAnimator = ValueAnimator.ofFloat(circleScale, targetScale).apply {
                duration = 140L
                interpolator = DecelerateInterpolator()
                addUpdateListener {
                    circleScale = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
            invalidate()
        }
    }

    override fun onDetachedFromWindow() {
        scaleAnimator?.cancel()
        scaleAnimator = null
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        scrimShaderHeight = -1
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return

        // Soft Google/Gemini-style bottom gradient scrim
        if (scrimShaderHeight != height) {
            scrimShaderHeight = height
            val midColor = if (isDark) 0x4D000000 else 0x330B0F14
            val bottomColor = if (isDark) 0x99000000.toInt() else 0x7A0B0F14
            scrimPaint.shader = LinearGradient(
                0f,
                0f,
                0f,
                height.toFloat(),
                intArrayOf(Color.TRANSPARENT, midColor, bottomColor),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), scrimPaint)

        val cx = width * 0.5f
        val cy = (height - getCircleCenterOffsetFromBottomPx()).coerceAtLeast(OverlayStyle.dpToPx(context, 48f))
        val baseRadius = OverlayStyle.dpToPx(context, 36f)
        val radius = baseRadius * circleScale
        val c = OverlayStyle.colors(isDark)

        canvas.drawCircle(cx, cy + 3f * density, radius, shadowPaint)

        circleFillPaint.color = if (isDropHovered) c.danger else 0xE61A1F29.toInt()
        canvas.drawCircle(cx, cy, radius, circleFillPaint)

        circleBorderPaint.color = if (isDropHovered) Color.WHITE else 0x99FFFFFF.toInt()
        canvas.drawCircle(cx, cy, radius - circleBorderPaint.strokeWidth * 0.5f, circleBorderPaint)

        closeDrawable?.let { drawable ->
            val half = (OverlayStyle.dpToPx(context, 15f) * circleScale).toInt()
            DrawableCompat.setTint(drawable, Color.WHITE)
            drawable.setBounds(
                (cx - half).toInt(),
                (cy - half).toInt(),
                (cx + half).toInt(),
                (cy + half).toInt(),
            )
            drawable.draw(canvas)
        }
    }
}
