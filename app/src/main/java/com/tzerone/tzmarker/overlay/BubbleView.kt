package com.tzerone.tzmarker.overlay

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.Drawable
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import com.tzerone.tzmarker.R
import com.tzerone.tzmarker.data.BubbleIconPreset
import com.tzerone.tzmarker.domain.OverlayMode
import kotlin.math.abs
import kotlin.math.max

class BubbleView(
    context: Context,
    private val onTap: () -> Unit,
    private val onLongPress: () -> Unit,
    private val onDragStarted: () -> Unit,
    private val onDragMoved: (dx: Int, dy: Int, rawX: Float, rawY: Float) -> Unit,
    private val onDragFinished: (rawX: Float, rawY: Float) -> Unit,
) : View(context) {

    private var mode: OverlayMode = OverlayMode.DRAW
    private var bubbleSizeDp: Float = 56f
    private var bubbleOpacity: Float = 0.95f
    private var isDark: Boolean = false
    private var iconPreset: BubbleIconPreset = BubbleIconPreset.PEN
    private var customImagePath: String? = null
    private var customBitmap: Bitmap? = null
    private var vectorDrawable: Drawable? = null

    private val density = resources.displayMetrics.density
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()

    // Pulse ring animation (synced to Choreographer via ValueAnimator)
    private var pulseFraction = 0f
    private val pulseAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1600L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            pulseFraction = it.animatedFraction
            if (mode == OverlayMode.DRAW) {
                invalidate()
            }
        }
    }

    private val pulsePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * density
    }
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0x26000000
    }
    private val circleBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f * density
    }
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    private var downRawX = 0f
    private var downRawY = 0f
    private var appliedDragDx = 0
    private var appliedDragDy = 0
    private var isDragging = false
    private var longPressTriggered = false
    private val longPressRunnable = Runnable {
        if (!isDragging) {
            longPressTriggered = true
            onLongPress()
        }
    }

    init {
        isClickable = true
        setLayerType(LAYER_TYPE_HARDWARE, null)
        contentDescription = context.getString(R.string.cd_bubble)
        reloadVectorDrawable()
    }

    fun getWindowSizePx(): Int {
        return OverlayStyle.dpToPxInt(context, bubbleSizeDp + 16f)
    }

    fun updateVisuals(
        mode: OverlayMode,
        bubbleSizeDp: Float,
        bubbleOpacity: Float,
        isDark: Boolean,
        iconPreset: BubbleIconPreset,
        customImagePath: String?,
    ) {
        val iconChanged = this.iconPreset != iconPreset || this.customImagePath != customImagePath
        val sizeChanged = abs(this.bubbleSizeDp - bubbleSizeDp) > 0.5f

        this.mode = mode
        this.bubbleSizeDp = bubbleSizeDp.coerceIn(40f, 96f)
        this.bubbleOpacity = bubbleOpacity.coerceIn(0.4f, 1.0f)
        this.isDark = isDark
        this.iconPreset = iconPreset
        this.customImagePath = customImagePath

        if (iconChanged) {
            reloadVectorDrawable()
        }
        if (mode == OverlayMode.DRAW) {
            if (!pulseAnimator.isStarted) pulseAnimator.start()
        } else {
            pulseAnimator.cancel()
            pulseFraction = 0f
        }
        if (sizeChanged) {
            requestLayout()
        }
        invalidate()
    }

    private fun reloadVectorDrawable() {
        customBitmap?.recycle()
        customBitmap = null

        if (iconPreset == BubbleIconPreset.CUSTOM_PHOTO && !customImagePath.isNullOrBlank()) {
            customBitmap = runCatching { BitmapFactory.decodeFile(customImagePath) }.getOrNull()
        }

        val resId = when (iconPreset) {
            BubbleIconPreset.PEN -> R.drawable.ic_tz_mark
            BubbleIconPreset.CROSSHAIR -> R.drawable.ic_bubble_crosshair
            BubbleIconPreset.SPARK -> R.drawable.ic_bubble_spark
            BubbleIconPreset.TARGET -> R.drawable.ic_bubble_target
            BubbleIconPreset.BRUSH -> R.drawable.ic_bubble_brush
            BubbleIconPreset.CUSTOM_PHOTO -> R.drawable.ic_tz_mark
        }
        vectorDrawable = ContextCompat.getDrawable(context, resId)?.mutate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (mode == OverlayMode.DRAW && !pulseAnimator.isStarted) {
            pulseAnimator.start()
        }
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(longPressRunnable)
        pulseAnimator.cancel()
        customBitmap?.recycle()
        customBitmap = null
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val side = getWindowSizePx()
        setMeasuredDimension(side, side)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width * 0.5f
        val cy = height * 0.5f
        val radius = OverlayStyle.dpToPx(context, bubbleSizeDp) * 0.5f
        val themeColors = OverlayStyle.colors(isDark)

        // Pulse ring when Drawing mode / popup is active
        if (mode == OverlayMode.DRAW) {
            val scale = 0.95f + 0.17f * pulseFraction
            val pulseAlpha = ((1f - pulseFraction) * 0.65f * bubbleOpacity).coerceIn(0f, 1f)
            pulsePaint.color = OverlayStyle.withAlpha(themeColors.accent, pulseAlpha)
            canvas.drawCircle(cx, cy, radius * scale, pulsePaint)
        }

        shadowPaint.alpha = (40 * bubbleOpacity).toInt()
        canvas.drawCircle(cx, cy + 2f * density, radius, shadowPaint)

        val fillColor = when (mode) {
            OverlayMode.DRAW -> themeColors.accent
            OverlayMode.PASS_THROUGH -> themeColors.surface
            OverlayMode.IDLE -> themeColors.accent
        }
        circleBgPaint.color = OverlayStyle.withAlpha(fillColor, bubbleOpacity)
        canvas.drawCircle(cx, cy, radius, circleBgPaint)

        val strokeColor = when (mode) {
            OverlayMode.DRAW -> Color.WHITE
            OverlayMode.PASS_THROUGH -> themeColors.border
            OverlayMode.IDLE -> themeColors.accentBorder
        }
        borderPaint.color = OverlayStyle.withAlpha(strokeColor, bubbleOpacity)
        canvas.drawCircle(cx, cy, radius - borderPaint.strokeWidth * 0.5f, borderPaint)

        val bmp = customBitmap
        if (iconPreset == BubbleIconPreset.CUSTOM_PHOTO && bmp != null && !bmp.isRecycled) {
            val inset = 3f * density
            val dest = android.graphics.RectF(cx - radius + inset, cy - radius + inset, cx + radius - inset, cy + radius - inset)
            bitmapPaint.alpha = (255 * bubbleOpacity).toInt()
            canvas.drawBitmap(bmp, null, dest, bitmapPaint)
        } else {
            vectorDrawable?.let { drawable ->
                val iconHalf = (radius * 0.52f).toInt()
                val tint = if (mode == OverlayMode.PASS_THROUGH) themeColors.textPrimary else Color.WHITE
                DrawableCompat.setTint(drawable, OverlayStyle.withAlpha(tint, bubbleOpacity))
                drawable.setBounds(
                    (cx - iconHalf).toInt(),
                    (cy - iconHalf).toInt(),
                    (cx + iconHalf).toInt(),
                    (cy + iconHalf).toInt(),
                )
                drawable.draw(canvas)
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = event.rawX
                downRawY = event.rawY
                appliedDragDx = 0
                appliedDragDy = 0
                isDragging = false
                longPressTriggered = false
                postDelayed(longPressRunnable, ViewConfiguration.getLongPressTimeout().toLong())
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val totalDx = event.rawX - downRawX
                val totalDy = event.rawY - downRawY
                if (!isDragging && (totalDx * totalDx + totalDy * totalDy) > touchSlop * touchSlop) {
                    isDragging = true
                    removeCallbacks(longPressRunnable)
                    onDragStarted()
                }
                if (isDragging) {
                    val targetTotalDx = totalDx.toInt()
                    val targetTotalDy = totalDy.toInt()
                    val stepDx = targetTotalDx - appliedDragDx
                    val stepDy = targetTotalDy - appliedDragDy
                    if (stepDx != 0 || stepDy != 0) {
                        appliedDragDx = targetTotalDx
                        appliedDragDy = targetTotalDy
                        onDragMoved(stepDx, stepDy, event.rawX, event.rawY)
                    }
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                removeCallbacks(longPressRunnable)
                if (isDragging) {
                    onDragFinished(event.rawX, event.rawY)
                } else if (!longPressTriggered) {
                    performClick()
                            onTap()
                }
                isDragging = false
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(longPressRunnable)
                if (isDragging) {
                    onDragFinished(event.rawX, event.rawY)
                }
                isDragging = false
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        return super.performClick()
    }

    companion object {
        fun animateSnap(
            startX: Int,
            endX: Int,
            onStep: (Int) -> Unit,
            onEnd: () -> Unit = {},
        ) {
            ValueAnimator.ofInt(startX, endX).apply {
                duration = 160L
                interpolator = DecelerateInterpolator()
                addUpdateListener { onStep(it.animatedValue as Int) }
                addListener(object : android.animation.AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: android.animation.Animator) {
                        onEnd()
                    }
                })
                start()
            }
        }
    }
}
