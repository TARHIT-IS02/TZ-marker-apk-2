package com.tzerone.tzmarker.domain

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

data class NormRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) * 0.5f
    val centerY: Float get() = (top + bottom) * 0.5f
}

enum class ResizeHandle {
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
}

object GeometryMath {

    fun toNormalizedX(px: Float, widthPx: Int): Float {
        if (widthPx <= 0) return 0f
        return (px / widthPx.toFloat()).coerceIn(0f, 1f)
    }

    fun toNormalizedY(py: Float, heightPx: Int): Float {
        if (heightPx <= 0) return 0f
        return (py / heightPx.toFloat()).coerceIn(0f, 1f)
    }

    fun toScreenX(normX: Float, widthPx: Int): Float = normX * widthPx.toFloat()

    fun toScreenY(normY: Float, heightPx: Int): Float = normY * heightPx.toFloat()

    fun computeBounds(
        mark: MarkObject,
        widthPx: Int,
        heightPx: Int,
        density: Float,
    ): NormRect {
        val w = max(1, widthPx).toFloat()
        val h = max(1, heightPx).toFloat()
        return when (mark) {
            is MarkObject.StrokeMark -> {
                if (mark.points.isEmpty()) return NormRect(0f, 0f, 0f, 0f)
                var minX = Float.MAX_VALUE
                var minY = Float.MAX_VALUE
                var maxX = -Float.MAX_VALUE
                var maxY = -Float.MAX_VALUE
                for (pt in mark.points) {
                    if (pt.x < minX) minX = pt.x
                    if (pt.y < minY) minY = pt.y
                    if (pt.x > maxX) maxX = pt.x
                    if (pt.y > maxY) maxY = pt.y
                }
                val padX = (mark.strokeWidthDp * density * 0.6f) / w
                val padY = (mark.strokeWidthDp * density * 0.6f) / h
                NormRect(
                    left = (minX - padX).coerceIn(0f, 1f),
                    top = (minY - padY).coerceIn(0f, 1f),
                    right = (maxX + padX).coerceIn(0f, 1f),
                    bottom = (maxY + padY).coerceIn(0f, 1f),
                )
            }

            is MarkObject.ShapeMark -> {
                val padX = (mark.strokeWidthDp * density * 0.5f) / w
                val padY = (mark.strokeWidthDp * density * 0.5f) / h
                NormRect(
                    left = (min(mark.startX, mark.endX) - padX).coerceIn(0f, 1f),
                    top = (min(mark.startY, mark.endY) - padY).coerceIn(0f, 1f),
                    right = (max(mark.startX, mark.endX) + padX).coerceIn(0f, 1f),
                    bottom = (max(mark.startY, mark.endY) + padY).coerceIn(0f, 1f),
                )
            }

            is MarkObject.NumberMarkerMark -> {
                val rPx = mark.radiusDp * density
                val rx = rPx / w
                val ry = rPx / h
                NormRect(
                    left = (mark.x - rx).coerceIn(0f, 1f),
                    top = (mark.y - ry).coerceIn(0f, 1f),
                    right = (mark.x + rx).coerceIn(0f, 1f),
                    bottom = (mark.y + ry).coerceIn(0f, 1f),
                )
            }

            is MarkObject.TextLabelMark -> {
                val estWidthPx = max(64f * density, mark.text.length * mark.fontSizeSp * density * 0.58f + 24f * density)
                val estHeightPx = mark.fontSizeSp * density * 1.8f + 12f * density
                val halfW = (estWidthPx * 0.5f) / w
                val halfH = (estHeightPx * 0.5f) / h
                NormRect(
                    left = (mark.x - halfW).coerceIn(0f, 1f),
                    top = (mark.y - halfH).coerceIn(0f, 1f),
                    right = (mark.x + halfW).coerceIn(0f, 1f),
                    bottom = (mark.y + halfH).coerceIn(0f, 1f),
                )
            }
        }
    }

    fun hitTestMark(
        mark: MarkObject,
        normX: Float,
        normY: Float,
        widthPx: Int,
        heightPx: Int,
        density: Float,
        touchSlopPx: Float,
    ): Boolean {
        val w = max(1, widthPx).toFloat()
        val h = max(1, heightPx).toFloat()
        val px = normX * w
        val py = normY * h

        return when (mark) {
            is MarkObject.StrokeMark -> {
                val threshold = max(touchSlopPx, mark.strokeWidthDp * density * 0.75f + 12f * density)
                if (mark.points.size == 1) {
                    val p = mark.points[0]
                    hypot(px - p.x * w, py - p.y * h) <= threshold
                } else {
                    for (i in 0 until mark.points.size - 1) {
                        val a = mark.points[i]
                        val b = mark.points[i + 1]
                        if (distancePointToSegment(px, py, a.x * w, a.y * h, b.x * w, b.y * h) <= threshold) {
                            return true
                        }
                    }
                    false
                }
            }

            is MarkObject.ShapeMark -> {
                val threshold = max(touchSlopPx, mark.strokeWidthDp * density * 0.75f + 14f * density)
                val x1 = mark.startX * w
                val y1 = mark.startY * h
                val x2 = mark.endX * w
                val y2 = mark.endY * h
                when (mark.kind) {
                    ShapeKind.LINE, ShapeKind.ARROW -> {
                        distancePointToSegment(px, py, x1, y1, x2, y2) <= threshold
                    }

                    ShapeKind.RECTANGLE -> {
                        val left = min(x1, x2)
                        val right = max(x1, x2)
                        val top = min(y1, y2)
                        val bottom = max(y1, y2)
                        if (mark.filled) {
                            px in (left - threshold)..(right + threshold) &&
                                py in (top - threshold)..(bottom + threshold)
                        } else {
                            distancePointToSegment(px, py, left, top, right, top) <= threshold ||
                                distancePointToSegment(px, py, right, top, right, bottom) <= threshold ||
                                distancePointToSegment(px, py, right, bottom, left, bottom) <= threshold ||
                                distancePointToSegment(px, py, left, bottom, left, top) <= threshold
                        }
                    }

                    ShapeKind.OVAL -> {
                        val left = min(x1, x2)
                        val right = max(x1, x2)
                        val top = min(y1, y2)
                        val bottom = max(y1, y2)
                        val cx = (left + right) * 0.5f
                        val cy = (top + bottom) * 0.5f
                        val rx = max(8f, (right - left) * 0.5f)
                        val ry = max(8f, (bottom - top) * 0.5f)
                        val nx = (px - cx) / rx
                        val ny = (py - cy) / ry
                        val distNorm = hypot(nx, ny)
                        if (mark.filled) {
                            distNorm <= 1.15f
                        } else {
                            val radialTolerance = threshold / min(rx, ry)
                            abs(distNorm - 1.0f) <= max(0.18f, radialTolerance)
                        }
                    }
                }
            }

            is MarkObject.NumberMarkerMark -> {
                val radiusPx = max(24f * density, mark.radiusDp * density + 10f * density)
                hypot(px - mark.x * w, py - mark.y * h) <= radiusPx
            }

            is MarkObject.TextLabelMark -> {
                val bounds = computeBounds(mark, widthPx, heightPx, density)
                val padX = (12f * density) / w
                val padY = (12f * density) / h
                normX in (bounds.left - padX)..(bounds.right + padX) &&
                    normY in (bounds.top - padY)..(bounds.bottom + padY)
            }
        }
    }

    fun hitTestTopMost(
        marks: List<MarkObject>,
        normX: Float,
        normY: Float,
        widthPx: Int,
        heightPx: Int,
        density: Float,
        touchSlopPx: Float,
    ): MarkObject? {
        for (i in marks.indices.reversed()) {
            val mark = marks[i]
            if (hitTestMark(mark, normX, normY, widthPx, heightPx, density, touchSlopPx)) {
                return mark
            }
        }
        return null
    }

    fun hitTestResizeHandle(
        bounds: NormRect,
        normX: Float,
        normY: Float,
        widthPx: Int,
        heightPx: Int,
        density: Float,
    ): ResizeHandle? {
        val w = max(1, widthPx).toFloat()
        val h = max(1, heightPx).toFloat()
        val px = normX * w
        val py = normY * h
        val hitRadius = 24f * density

        val corners = listOf(
            ResizeHandle.TOP_LEFT to (bounds.left * w to bounds.top * h),
            ResizeHandle.TOP_RIGHT to (bounds.right * w to bounds.top * h),
            ResizeHandle.BOTTOM_LEFT to (bounds.left * w to bounds.bottom * h),
            ResizeHandle.BOTTOM_RIGHT to (bounds.right * w to bounds.bottom * h),
        )
        return corners.firstOrNull { (_, pt) ->
            hypot(px - pt.first, py - pt.second) <= hitRadius
        }?.first
    }

    fun moveMark(mark: MarkObject, dxNorm: Float, dyNorm: Float): MarkObject {
        return when (mark) {
            is MarkObject.StrokeMark -> mark.copy(
                points = mark.points.map { pt ->
                    pt.copy(
                        x = (pt.x + dxNorm).coerceIn(0f, 1f),
                        y = (pt.y + dyNorm).coerceIn(0f, 1f),
                    )
                },
            )

            is MarkObject.ShapeMark -> mark.copy(
                startX = (mark.startX + dxNorm).coerceIn(0f, 1f),
                startY = (mark.startY + dyNorm).coerceIn(0f, 1f),
                endX = (mark.endX + dxNorm).coerceIn(0f, 1f),
                endY = (mark.endY + dyNorm).coerceIn(0f, 1f),
            )

            is MarkObject.NumberMarkerMark -> mark.copy(
                x = (mark.x + dxNorm).coerceIn(0f, 1f),
                y = (mark.y + dyNorm).coerceIn(0f, 1f),
            )

            is MarkObject.TextLabelMark -> mark.copy(
                x = (mark.x + dxNorm).coerceIn(0f, 1f),
                y = (mark.y + dyNorm).coerceIn(0f, 1f),
            )
        }
    }

    fun resizeShape(
        mark: MarkObject.ShapeMark,
        handle: ResizeHandle,
        newNormX: Float,
        newNormY: Float,
    ): MarkObject.ShapeMark {
        val clampedX = newNormX.coerceIn(0f, 1f)
        val clampedY = newNormY.coerceIn(0f, 1f)
        return if (mark.kind == ShapeKind.LINE || mark.kind == ShapeKind.ARROW) {
            when (handle) {
                ResizeHandle.TOP_LEFT, ResizeHandle.BOTTOM_LEFT ->
                    mark.copy(startX = clampedX, startY = clampedY)
                ResizeHandle.TOP_RIGHT, ResizeHandle.BOTTOM_RIGHT ->
                    mark.copy(endX = clampedX, endY = clampedY)
            }
        } else {
            var left = min(mark.startX, mark.endX)
            var top = min(mark.startY, mark.endY)
            var right = max(mark.startX, mark.endX)
            var bottom = max(mark.startY, mark.endY)
            val minSpan = 0.02f
            when (handle) {
                ResizeHandle.TOP_LEFT -> {
                    left = min(clampedX, right - minSpan)
                    top = min(clampedY, bottom - minSpan)
                }
                ResizeHandle.TOP_RIGHT -> {
                    right = max(clampedX, left + minSpan)
                    top = min(clampedY, bottom - minSpan)
                }
                ResizeHandle.BOTTOM_LEFT -> {
                    left = min(clampedX, right - minSpan)
                    bottom = max(clampedY, top + minSpan)
                }
                ResizeHandle.BOTTOM_RIGHT -> {
                    right = max(clampedX, left + minSpan)
                    bottom = max(clampedY, top + minSpan)
                }
            }
            mark.copy(startX = left, startY = top, endX = right, endY = bottom)
        }
    }

    fun distancePointToSegment(
        px: Float,
        py: Float,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
    ): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        val lenSq = dx * dx + dy * dy
        if (lenSq <= 0.0001f) return hypot(px - x1, py - y1)
        val t = (((px - x1) * dx + (py - y1) * dy) / lenSq).coerceIn(0f, 1f)
        val projX = x1 + t * dx
        val projY = y1 + t * dy
        return hypot(px - projX, py - projY)
    }
}
