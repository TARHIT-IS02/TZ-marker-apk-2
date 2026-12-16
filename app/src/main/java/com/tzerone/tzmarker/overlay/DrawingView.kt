package com.tzerone.tzmarker.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.RectF
import android.graphics.Typeface
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import com.tzerone.tzmarker.R
import com.tzerone.tzmarker.domain.DrawingTool
import com.tzerone.tzmarker.domain.GeometryMath
import com.tzerone.tzmarker.domain.LaserTrailPoint
import com.tzerone.tzmarker.domain.MarkObject
import com.tzerone.tzmarker.domain.NormRect
import com.tzerone.tzmarker.domain.NormalizedPoint
import com.tzerone.tzmarker.domain.OverlayMode
import com.tzerone.tzmarker.domain.OverlayUiState
import com.tzerone.tzmarker.domain.ResizeHandle
import com.tzerone.tzmarker.domain.ShapeKind
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

class DrawingView(
    context: Context,
    private val onCommitMark: (MarkObject) -> Unit,
    private val onSelectMark: (String?) -> Unit,
    private val onPreviewMarkEdit: (MarkObject) -> Unit,
    private val onCommitMarkEdit: (MarkObject, List<MarkObject>) -> Unit,
    private val onDeleteMark: (String) -> Unit,
    private val onRequestTextLabel: (NormalizedPoint) -> Unit,
) : View(context) {

    private var uiState: OverlayUiState = OverlayUiState()
    private var stylusOnly: Boolean = false

    private val density = resources.displayMetrics.density
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()

    // Cached bitmap for committed strokes (steady 60/120fps without re-tessellating old paths)
    private var committedBitmap: Bitmap? = null
    private var committedCanvas: Canvas? = null
    private var cachedMarksRef: List<MarkObject>? = null
    private var cacheDirty: Boolean = true

    // Pre-allocated paints & paths (ZERO allocations inside onDraw)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.WHITE
        strokeWidth = 2.5f * density
    }
    private val markerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(OverlayStyle.monoTypeface(context), Typeface.BOLD)
    }
    private val labelTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }
    private val labelBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val selectionBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = 0xFF2563EB.toInt()
        strokeWidth = 1.75f * density
        pathEffect = DashPathEffect(floatArrayOf(8f * density, 5f * density), 0f)
    }
    private val handleFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.WHITE
    }
    private val handleStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = 0xFF2563EB.toInt()
        strokeWidth = 2f * density
    }
    private val deletePillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFFDC2626.toInt()
    }
    private val deletePillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = OverlayStyle.spToPx(context, 12f)
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(OverlayStyle.interTypeface(context), Typeface.BOLD)
    }
    private val laserGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val laserCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val reusablePath = Path()
    private val reusableRect = RectF()
    private val deletePillRect = RectF()
    private val interTypeface = OverlayStyle.interTypeface(context)
    private val banglaTypeface = OverlayStyle.banglaTypeface(context)
    private val deleteLabelText = context.getString(R.string.tool_delete)

    // Active gesture buffers
    private val activePoints = ArrayList<NormalizedPoint>(256)
    private val activePath = Path()
    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var isDrawingStroke = false

    private var shapeStartX = 0f
    private var shapeStartY = 0f
    private var shapeEndX = 0f
    private var shapeEndY = 0f
    private var isDrawingShape = false

    // Move/Resize state
    private var dragMode: DragMode = DragMode.NONE
    private var activeHandle: ResizeHandle? = null
    private var moveSnapshotMarks: List<MarkObject>? = null
    private var workingMark: MarkObject? = null
    private var dragLastNormX = 0f
    private var dragLastNormY = 0f

    // Laser trail points
    private val laserPoints = ArrayList<LaserTrailPoint>(128)
    private val laserFadeDurationMs = 850L

    private enum class DragMode {
        NONE,
        MOVE_MARK,
        RESIZE_SHAPE,
    }

    init {
        setWillNotDraw(false)
        setLayerType(LAYER_TYPE_HARDWARE, null)
        isFocusable = false
        isFocusableInTouchMode = false
    }

    fun updateState(newState: OverlayUiState, stylusOnly: Boolean) {
        val marksChanged = cachedMarksRef !== newState.marks
        val autoFadeChanged = uiState.autoFadeEnabled != newState.autoFadeEnabled ||
            uiState.autoFadeDurationSec != newState.autoFadeDurationSec
        val selectionChanged = uiState.selectedMarkId != newState.selectedMarkId
        val modeChanged = uiState.mode != newState.mode

        uiState = newState
        this.stylusOnly = stylusOnly

        if (marksChanged) {
            cachedMarksRef = newState.marks
            cacheDirty = true
        }
        if (marksChanged || autoFadeChanged || selectionChanged || modeChanged) {
            postInvalidateOnAnimation()
        }
    }

    fun release() {
        isDrawingStroke = false
        isDrawingShape = false
        dragMode = DragMode.NONE
        activeHandle = null
        workingMark = null
        moveSnapshotMarks = null
        activePoints.clear()
        activePath.reset()
        laserPoints.clear()
        committedBitmap?.recycle()
        committedBitmap = null
        committedCanvas = null
        cachedMarksRef = null
        cacheDirty = true
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        release()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return
        if (committedBitmap?.width != w || committedBitmap?.height != h) {
            committedBitmap?.recycle()
            committedBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            committedCanvas = committedBitmap?.let { Canvas(it) }
            cacheDirty = true
        }
        invalidate()
    }

    private fun rebuildCacheIfNeeded(nowMs: Long) {
        val bmp = committedBitmap ?: return
        val c = committedCanvas ?: return
        val needFadeAnimation = uiState.autoFadeEnabled && uiState.marks.isNotEmpty()
        if (!cacheDirty && !needFadeAnimation) return

        c.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        val fadeDurationMs = uiState.autoFadeDurationSec * 1000L
        val marks = uiState.marks
        for (i in marks.indices) {
            val mark = marks[i]
            val fadeMultiplier = if (uiState.autoFadeEnabled) {
                val age = nowMs - mark.createdAtMs
                val remaining = fadeDurationMs - age
                when {
                    remaining <= 0L -> 0f
                    remaining < 1000L -> remaining / 1000f
                    else -> 1f
                }
            } else {
                1f
            }
            if (fadeMultiplier > 0.01f) {
                drawMark(c, mark, width, height, fadeMultiplier)
            }
        }
        cacheDirty = false
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return

        val nowMs = SystemClock.uptimeMillis()
        rebuildCacheIfNeeded(nowMs)

        committedBitmap?.let { bmp ->
            canvas.drawBitmap(bmp, 0f, 0f, null)
        }

        // Draw active freehand stroke preview
        if (isDrawingStroke) {
            val isHighlighter = uiState.activeTool == DrawingTool.HIGHLIGHTER
            configureStrokePaint(
                colorArgb = uiState.activeColorArgb,
                widthDp = if (isHighlighter) uiState.brushSizeDp * 2.2f else uiState.brushSizeDp,
                alpha = if (isHighlighter) (uiState.opacity * 0.42f).coerceIn(0.15f, 0.55f) else uiState.opacity,
            )
            canvas.drawPath(activePath, strokePaint)
        }

        // Draw active shape preview
        if (isDrawingShape) {
            val kind = uiState.activeTool.toShapeKindOrNull()
            if (kind != null) {
                drawShapeGeometry(
                    canvas = canvas,
                    kind = kind,
                    x1 = shapeStartX * width,
                    y1 = shapeStartY * height,
                    x2 = shapeEndX * width,
                    y2 = shapeEndY * height,
                    colorArgb = uiState.activeColorArgb,
                    strokeWidthDp = uiState.brushSizeDp,
                    alpha = uiState.opacity,
                    filled = uiState.shapeFilled,
                )
            }
        }

        // Draw selection outline, corner handles, and floating Delete pill
        if (uiState.mode == OverlayMode.DRAW) {
            val selected = uiState.selectedMark
            if (selected != null) {
                val bounds = GeometryMath.computeBounds(selected, width, height, density)
                drawSelectionOverlay(canvas, selected, bounds)
            }
        }

        // Draw laser pointer glowing dot & fading trail
        if (laserPoints.isNotEmpty()) {
            val hasRemaining = drawLaserTrail(canvas, nowMs)
            if (hasRemaining) {
                postInvalidateOnAnimation()
            }
        }

        // Keep auto-fade smooth when marks are fading out
        if (uiState.autoFadeEnabled && uiState.marks.isNotEmpty()) {
            postInvalidateDelayed(33L)
        }
    }

    private fun drawMark(canvas: Canvas, mark: MarkObject, w: Int, h: Int, fadeMultiplier: Float) {
        when (mark) {
            is MarkObject.StrokeMark -> {
                if (mark.points.isEmpty()) return
                val effectiveAlpha = (mark.alpha * fadeMultiplier).coerceIn(0f, 1f)
                val widthDp = if (mark.isHighlighter) mark.strokeWidthDp * 2.2f else mark.strokeWidthDp
                val drawAlpha = if (mark.isHighlighter) (effectiveAlpha * 0.42f).coerceIn(0.12f, 0.55f) else effectiveAlpha

                if (mark.points.size == 1) {
                    val pt = mark.points[0]
                    fillPaint.color = OverlayStyle.withAlpha(mark.colorArgb, drawAlpha)
                    canvas.drawCircle(pt.x * w, pt.y * h, (widthDp * density) * 0.5f, fillPaint)
                    return
                }

                // Check if stylus pressure varies noticeably
                var hasPressure = false
                for (i in mark.points.indices) {
                    if (mark.points[i].pressure < 0.92f || mark.points[i].pressure > 1.08f) {
                        hasPressure = true
                        break
                    }
                }

                if (!hasPressure || mark.isHighlighter) {
                    configureStrokePaint(mark.colorArgb, widthDp, drawAlpha)
                    buildSmoothPath(mark.points, w, h, reusablePath)
                    canvas.drawPath(reusablePath, strokePaint)
                } else {
                    strokePaint.color = OverlayStyle.withAlpha(mark.colorArgb, drawAlpha)
                    val basePx = widthDp * density
                    for (i in 0 until mark.points.size - 1) {
                        val p0 = mark.points[i]
                        val p1 = mark.points[i + 1]
                        val pressureAvg = ((p0.pressure + p1.pressure) * 0.5f).coerceIn(0.45f, 1.45f)
                        strokePaint.strokeWidth = max(1.5f * density, basePx * pressureAvg)
                        canvas.drawLine(p0.x * w, p0.y * h, p1.x * w, p1.y * h, strokePaint)
                    }
                }
            }

            is MarkObject.ShapeMark -> {
                drawShapeGeometry(
                    canvas = canvas,
                    kind = mark.kind,
                    x1 = mark.startX * w,
                    y1 = mark.startY * h,
                    x2 = mark.endX * w,
                    y2 = mark.endY * h,
                    colorArgb = mark.colorArgb,
                    strokeWidthDp = mark.strokeWidthDp,
                    alpha = mark.alpha * fadeMultiplier,
                    filled = mark.filled,
                )
            }

            is MarkObject.NumberMarkerMark -> {
                val cx = mark.x * w
                val cy = mark.y * h
                val radiusPx = mark.radiusDp * density
                val effectiveAlpha = (mark.alpha * fadeMultiplier).coerceIn(0f, 1f)

                fillPaint.color = OverlayStyle.withAlpha(mark.colorArgb, effectiveAlpha)
                canvas.drawCircle(cx, cy, radiusPx, fillPaint)

                haloPaint.alpha = (255 * effectiveAlpha).toInt()
                canvas.drawCircle(cx, cy, radiusPx, haloPaint)

                markerTextPaint.alpha = (255 * effectiveAlpha).toInt()
                markerTextPaint.textSize = radiusPx * 1.15f
                val fm = markerTextPaint.fontMetrics
                val textY = cy - (fm.ascent + fm.descent) * 0.5f
                canvas.drawText(mark.number.toString(), cx, textY, markerTextPaint)
            }

            is MarkObject.TextLabelMark -> {
                val cx = mark.x * w
                val cy = mark.y * h
                val effectiveAlpha = (mark.alpha * fadeMultiplier).coerceIn(0f, 1f)
                val fontPx = OverlayStyle.spToPx(context, mark.fontSizeSp)

                labelTextPaint.typeface = if (OverlayStyle.containsBengali(mark.text)) {
                    banglaTypeface
                } else {
                    interTypeface
                }
                labelTextPaint.textSize = fontPx
                labelTextPaint.color = OverlayStyle.withAlpha(Color.WHITE, effectiveAlpha)

                val textWidth = labelTextPaint.measureText(mark.text)
                val fm = labelTextPaint.fontMetrics
                val textHeight = fm.descent - fm.ascent
                val padH = 12f * density
                val padV = 6f * density

                reusableRect.set(
                    cx - textWidth * 0.5f - padH,
                    cy - textHeight * 0.5f - padV,
                    cx + textWidth * 0.5f + padH,
                    cy + textHeight * 0.5f + padV,
                )

                labelBgPaint.color = OverlayStyle.withAlpha(mark.colorArgb, (effectiveAlpha * 0.92f))
                val corner = 10f * density
                canvas.drawRoundRect(reusableRect, corner, corner, labelBgPaint)
                haloPaint.alpha = (220 * effectiveAlpha).toInt()
                canvas.drawRoundRect(reusableRect, corner, corner, haloPaint)

                val baselineY = cy - (fm.ascent + fm.descent) * 0.5f
                canvas.drawText(mark.text, cx, baselineY, labelTextPaint)
            }
        }
    }

    private fun drawShapeGeometry(
        canvas: Canvas,
        kind: ShapeKind,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        colorArgb: Int,
        strokeWidthDp: Float,
        alpha: Float,
        filled: Boolean,
    ) {
        val effectiveAlpha = alpha.coerceIn(0f, 1f)
        when (kind) {
            ShapeKind.RECTANGLE -> {
                reusableRect.set(min(x1, x2), min(y1, y2), max(x1, x2), max(y1, y2))
                if (filled) {
                    fillPaint.color = OverlayStyle.withAlpha(colorArgb, effectiveAlpha * 0.24f)
                    canvas.drawRoundRect(reusableRect, 4f * density, 4f * density, fillPaint)
                }
                configureStrokePaint(colorArgb, strokeWidthDp, effectiveAlpha)
                canvas.drawRoundRect(reusableRect, 4f * density, 4f * density, strokePaint)
            }

            ShapeKind.OVAL -> {
                reusableRect.set(min(x1, x2), min(y1, y2), max(x1, x2), max(y1, y2))
                if (filled) {
                    fillPaint.color = OverlayStyle.withAlpha(colorArgb, effectiveAlpha * 0.24f)
                    canvas.drawOval(reusableRect, fillPaint)
                }
                configureStrokePaint(colorArgb, strokeWidthDp, effectiveAlpha)
                canvas.drawOval(reusableRect, strokePaint)
            }

            ShapeKind.LINE -> {
                configureStrokePaint(colorArgb, strokeWidthDp, effectiveAlpha)
                canvas.drawLine(x1, y1, x2, y2, strokePaint)
            }

            ShapeKind.ARROW -> {
                configureStrokePaint(colorArgb, strokeWidthDp, effectiveAlpha)
                canvas.drawLine(x1, y1, x2, y2, strokePaint)
                val angle = atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())
                val headLen = max(14f * density, strokeWidthDp * density * 3.2f)
                val headAngle = Math.toRadians(28.0)
                val ax1 = (x2 - headLen * cos(angle - headAngle)).toFloat()
                val ay1 = (y2 - headLen * sin(angle - headAngle)).toFloat()
                val ax2 = (x2 - headLen * cos(angle + headAngle)).toFloat()
                val ay2 = (y2 - headLen * sin(angle + headAngle)).toFloat()
                canvas.drawLine(x2, y2, ax1, ay1, strokePaint)
                canvas.drawLine(x2, y2, ax2, ay2, strokePaint)
            }
        }
    }

    private fun drawSelectionOverlay(canvas: Canvas, mark: MarkObject, bounds: NormRect) {
        val left = bounds.left * width
        val top = bounds.top * height
        val right = bounds.right * width
        val bottom = bounds.bottom * height

        reusableRect.set(left, top, right, bottom)
        canvas.drawRoundRect(reusableRect, 6f * density, 6f * density, selectionBoxPaint)

        // Draw corner resize handles on ShapeMark
        if (mark is MarkObject.ShapeMark) {
            val r = 7f * density
            canvas.drawCircle(left, top, r, handleFillPaint)
            canvas.drawCircle(left, top, r, handleStrokePaint)
            canvas.drawCircle(right, top, r, handleFillPaint)
            canvas.drawCircle(right, top, r, handleStrokePaint)
            canvas.drawCircle(left, bottom, r, handleFillPaint)
            canvas.drawCircle(left, bottom, r, handleStrokePaint)
            canvas.drawCircle(right, bottom, r, handleFillPaint)
            canvas.drawCircle(right, bottom, r, handleStrokePaint)
        }

        // Draw floating Delete pill cleanly above or below selection box
        val pillW = max(72f * density, deleteLabelText.length * 10f * density + 24f * density)
        val pillH = 30f * density
        val pillCenterX = ((left + right) * 0.5f).coerceIn(pillW * 0.5f + 12f * density, width - pillW * 0.5f - 12f * density)
        val pillTop = if (top > pillH + 20f * density) {
            top - pillH - 12f * density
        } else {
            min(height - pillH - 16f * density, bottom + 12f * density)
        }
        deletePillRect.set(
            pillCenterX - pillW * 0.5f,
            pillTop,
            pillCenterX + pillW * 0.5f,
            pillTop + pillH,
        )
        canvas.drawRoundRect(deletePillRect, pillH * 0.5f, pillH * 0.5f, deletePillBgPaint)
        val fm = deletePillTextPaint.fontMetrics
        val textY = deletePillRect.centerY() - (fm.ascent + fm.descent) * 0.5f
        canvas.drawText(deleteLabelText, deletePillRect.centerX(), textY, deletePillTextPaint)
    }

    private fun drawLaserTrail(canvas: Canvas, nowMs: Long): Boolean {
        val iterator = laserPoints.iterator()
        while (iterator.hasNext()) {
            if (nowMs - iterator.next().timestampMs > laserFadeDurationMs) {
                iterator.remove()
            }
        }
        if (laserPoints.isEmpty()) return false

        val color = uiState.activeColorArgb
        for (i in 0 until laserPoints.size - 1) {
            val a = laserPoints[i]
            val b = laserPoints[i + 1]
            val life = 1f - ((nowMs - b.timestampMs).toFloat() / laserFadeDurationMs.toFloat()).coerceIn(0f, 1f)
            if (life <= 0f) continue
            laserGlowPaint.color = OverlayStyle.withAlpha(color, life * 0.5f)
            laserGlowPaint.strokeWidth = (10f * density) * life
            canvas.drawLine(a.x * width, a.y * height, b.x * width, b.y * height, laserGlowPaint)
        }

        val head = laserPoints.last()
        val headLife = 1f - ((nowMs - head.timestampMs).toFloat() / laserFadeDurationMs.toFloat()).coerceIn(0f, 1f)
        if (headLife > 0f) {
            val hx = head.x * width
            val hy = head.y * height
            laserCorePaint.color = OverlayStyle.withAlpha(color, 0.35f * headLife)
            canvas.drawCircle(hx, hy, 14f * density, laserCorePaint)
            laserCorePaint.color = OverlayStyle.withAlpha(color, 0.95f * headLife)
            canvas.drawCircle(hx, hy, 6f * density, laserCorePaint)
            laserCorePaint.color = OverlayStyle.withAlpha(Color.WHITE, headLife)
            canvas.drawCircle(hx, hy, 2.5f * density, laserCorePaint)
        }
        return laserPoints.isNotEmpty()
    }

    private fun configureStrokePaint(colorArgb: Int, widthDp: Float, alpha: Float) {
        strokePaint.color = OverlayStyle.withAlpha(colorArgb, alpha)
        strokePaint.strokeWidth = max(1.5f * density, widthDp * density)
    }

    private fun buildSmoothPath(points: List<NormalizedPoint>, w: Int, h: Int, outPath: Path) {
        outPath.reset()
        if (points.isEmpty()) return
        val firstX = points[0].x * w
        val firstY = points[0].y * h
        outPath.moveTo(firstX, firstY)
        var prevX = firstX
        var prevY = firstY
        for (i in 1 until points.size) {
            val curX = points[i].x * w
            val curY = points[i].y * h
            val midX = (prevX + curX) * 0.5f
            val midY = (prevY + curY) * 0.5f
            outPath.quadTo(prevX, prevY, midX, midY)
            prevX = curX
            prevY = curY
        }
        outPath.lineTo(prevX, prevY)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (uiState.mode != OverlayMode.DRAW) return false
        if (width <= 0 || height <= 0) return false

        if (stylusOnly) {
            val toolType = event.getToolType(0)
            if (toolType != MotionEvent.TOOL_TYPE_STYLUS && toolType != MotionEvent.TOOL_TYPE_ERASER) {
                return false
            }
        }

        val x = event.x.coerceIn(0f, width.toFloat())
        val y = event.y.coerceIn(0f, height.toFloat())
        val normX = GeometryMath.toNormalizedX(x, width)
        val normY = GeometryMath.toNormalizedY(y, height)
        val nowMs = SystemClock.uptimeMillis()

        return when (uiState.activeTool) {
            DrawingTool.PEN, DrawingTool.HIGHLIGHTER -> handleStrokeTouch(event, x, y, nowMs)
            DrawingTool.SHAPE_RECTANGLE,
            DrawingTool.SHAPE_OVAL,
            DrawingTool.SHAPE_LINE,
            DrawingTool.SHAPE_ARROW -> handleShapeTouch(event, normX, normY, nowMs)
            DrawingTool.MOVE_SELECT -> handleMoveSelectTouch(event, x, y, normX, normY)
            DrawingTool.ERASER -> handleEraserTouch(event, normX, normY)
            DrawingTool.NUMBER_MARKER -> handleNumberMarkerTouch(event, normX, normY, nowMs)
            DrawingTool.TEXT_LABEL -> handleTextLabelTouch(event, normX, normY)
            DrawingTool.LASER -> handleLaserTouch(event, normX, normY, nowMs)
        }
    }

    private fun handleStrokeTouch(event: MotionEvent, x: Float, y: Float, nowMs: Long): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                isDrawingStroke = true
                activePoints.clear()
                activePath.reset()
                activePath.moveTo(x, y)
                lastTouchX = x
                lastTouchY = y
                activePoints.add(
                    NormalizedPoint(
                        x = GeometryMath.toNormalizedX(x, width),
                        y = GeometryMath.toNormalizedY(y, height),
                        pressure = event.pressure,
                    ),
                )
                postInvalidateOnAnimation()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (!isDrawingStroke) return false
                // Batch all historical MotionEvent points for 120fps low-latency smoothness
                val historySize = event.historySize
                for (h in 0 until historySize) {
                    val hx = event.getHistoricalX(h).coerceIn(0f, width.toFloat())
                    val hy = event.getHistoricalY(h).coerceIn(0f, height.toFloat())
                    val hp = event.getHistoricalPressure(h)
                    appendStrokePoint(hx, hy, hp)
                }
                appendStrokePoint(x, y, event.pressure)
                postInvalidateOnAnimation()
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (!isDrawingStroke) return false
                appendStrokePoint(x, y, event.pressure)
                activePath.lineTo(x, y)
                isDrawingStroke = false
                if (activePoints.isNotEmpty()) {
                    val isHighlighter = uiState.activeTool == DrawingTool.HIGHLIGHTER
                    onCommitMark(
                        MarkObject.StrokeMark(
                            points = activePoints.toList(),
                            colorArgb = uiState.activeColorArgb,
                            strokeWidthDp = uiState.brushSizeDp,
                            alpha = uiState.opacity,
                            isHighlighter = isHighlighter,
                            createdAtMs = nowMs,
                        ),
                    )
                }
                activePoints.clear()
                activePath.reset()
                postInvalidateOnAnimation()
                return true
            }
        }
        return false
    }

    private fun appendStrokePoint(x: Float, y: Float, pressure: Float) {
        val dx = x - lastTouchX
        val dy = y - lastTouchY
        if (dx * dx + dy * dy < 4f) return
        val midX = (lastTouchX + x) * 0.5f
        val midY = (lastTouchY + y) * 0.5f
        activePath.quadTo(lastTouchX, lastTouchY, midX, midY)
        lastTouchX = x
        lastTouchY = y
        activePoints.add(
            NormalizedPoint(
                x = GeometryMath.toNormalizedX(x, width),
                y = GeometryMath.toNormalizedY(y, height),
                pressure = pressure,
            ),
        )
    }

    private fun handleShapeTouch(event: MotionEvent, normX: Float, normY: Float, nowMs: Long): Boolean {
        val kind = uiState.activeTool.toShapeKindOrNull() ?: return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                isDrawingShape = true
                shapeStartX = normX
                shapeStartY = normY
                shapeEndX = normX
                shapeEndY = normY
                postInvalidateOnAnimation()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (!isDrawingShape) return false
                shapeEndX = normX
                shapeEndY = normY
                postInvalidateOnAnimation()
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (!isDrawingShape) return false
                shapeEndX = normX
                shapeEndY = normY
                isDrawingShape = false
                val spanPx = hypot((shapeEndX - shapeStartX) * width, (shapeEndY - shapeStartY) * height)
                if (spanPx >= 8f * density) {
                    onCommitMark(
                        MarkObject.ShapeMark(
                            kind = kind,
                            startX = shapeStartX,
                            startY = shapeStartY,
                            endX = shapeEndX,
                            endY = shapeEndY,
                            colorArgb = uiState.activeColorArgb,
                            strokeWidthDp = uiState.brushSizeDp,
                            alpha = uiState.opacity,
                            filled = uiState.shapeFilled,
                            createdAtMs = nowMs,
                        ),
                    )
                }
                postInvalidateOnAnimation()
                return true
            }
        }
        return false
    }

    private fun handleMoveSelectTouch(
        event: MotionEvent,
        px: Float,
        py: Float,
        normX: Float,
        normY: Float,
    ): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val currentSelected = uiState.selectedMark
                if (currentSelected != null && deletePillRect.contains(px, py)) {
                    onDeleteMark(currentSelected.id)
                    return true
                }

                if (currentSelected is MarkObject.ShapeMark) {
                    val bounds = GeometryMath.computeBounds(currentSelected, width, height, density)
                    val handle = GeometryMath.hitTestResizeHandle(bounds, normX, normY, width, height, density)
                    if (handle != null) {
                        dragMode = DragMode.RESIZE_SHAPE
                        activeHandle = handle
                        moveSnapshotMarks = uiState.marks
                        workingMark = currentSelected
                        dragLastNormX = normX
                        dragLastNormY = normY
                        return true
                    }
                }

                if (currentSelected != null &&
                    GeometryMath.hitTestMark(currentSelected, normX, normY, width, height, density, touchSlop)
                ) {
                    dragMode = DragMode.MOVE_MARK
                    moveSnapshotMarks = uiState.marks
                    workingMark = currentSelected
                    dragLastNormX = normX
                    dragLastNormY = normY
                    return true
                }

                val hit = GeometryMath.hitTestTopMost(
                    marks = uiState.marks,
                    normX = normX,
                    normY = normY,
                    widthPx = width,
                    heightPx = height,
                    density = density,
                    touchSlopPx = touchSlop,
                )
                onSelectMark(hit?.id)
                if (hit != null) {
                    dragMode = DragMode.MOVE_MARK
                    moveSnapshotMarks = uiState.marks
                    workingMark = hit
                    dragLastNormX = normX
                    dragLastNormY = normY
                } else {
                    dragMode = DragMode.NONE
                    workingMark = null
                    moveSnapshotMarks = null
                }
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val current = workingMark ?: return false
                when (dragMode) {
                    DragMode.MOVE_MARK -> {
                        val dx = normX - dragLastNormX
                        val dy = normY - dragLastNormY
                        dragLastNormX = normX
                        dragLastNormY = normY
                        val moved = GeometryMath.moveMark(current, dx, dy)
                        workingMark = moved
                        onPreviewMarkEdit(moved)
                    }

                    DragMode.RESIZE_SHAPE -> {
                        val handle = activeHandle ?: return false
                        if (current is MarkObject.ShapeMark) {
                            val resized = GeometryMath.resizeShape(current, handle, normX, normY)
                            workingMark = resized
                            onPreviewMarkEdit(resized)
                        }
                    }

                    DragMode.NONE -> Unit
                }
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val finished = workingMark
                val snapshot = moveSnapshotMarks
                if (finished != null && snapshot != null && dragMode != DragMode.NONE) {
                    onCommitMarkEdit(finished, snapshot)
                }
                dragMode = DragMode.NONE
                activeHandle = null
                workingMark = null
                moveSnapshotMarks = null
                return true
            }
        }
        return false
    }

    private fun handleEraserTouch(event: MotionEvent, normX: Float, normY: Float): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                val hit = GeometryMath.hitTestTopMost(
                    marks = uiState.marks,
                    normX = normX,
                    normY = normY,
                    widthPx = width,
                    heightPx = height,
                    density = density,
                    touchSlopPx = max(touchSlop, 18f * density),
                )
                if (hit != null) {
                    onDeleteMark(hit.id)
                }
                return true
            }
        }
        return false
    }

    private fun handleNumberMarkerTouch(event: MotionEvent, normX: Float, normY: Float, nowMs: Long): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            onCommitMark(
                MarkObject.NumberMarkerMark(
                    number = uiState.history.nextMarkerNumber,
                    x = normX,
                    y = normY,
                    radiusDp = (13f + uiState.brushSizeDp * 0.35f).coerceIn(14f, 26f),
                    colorArgb = uiState.activeColorArgb,
                    alpha = uiState.opacity,
                    createdAtMs = nowMs,
                ),
            )
            return true
        }
        return event.actionMasked == MotionEvent.ACTION_UP
    }

    private fun handleTextLabelTouch(event: MotionEvent, normX: Float, normY: Float): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            onRequestTextLabel(NormalizedPoint(normX, normY))
            return true
        }
        return event.actionMasked == MotionEvent.ACTION_UP
    }

    private fun handleLaserTouch(event: MotionEvent, normX: Float, normY: Float, nowMs: Long): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                val historySize = event.historySize
                for (h in 0 until historySize) {
                    val hx = GeometryMath.toNormalizedX(event.getHistoricalX(h), width)
                    val hy = GeometryMath.toNormalizedY(event.getHistoricalY(h), height)
                    laserPoints.add(LaserTrailPoint(hx, hy, nowMs))
                }
                laserPoints.add(LaserTrailPoint(normX, normY, nowMs))
                postInvalidateOnAnimation()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                laserPoints.add(LaserTrailPoint(normX, normY, nowMs))
                postInvalidateOnAnimation()
                return true
            }
        }
        return false
    }
}
