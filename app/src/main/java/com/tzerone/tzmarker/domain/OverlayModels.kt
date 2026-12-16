package com.tzerone.tzmarker.domain

import com.tzerone.tzmarker.data.DefaultToolPreference
import java.util.UUID

enum class OverlayMode {
    IDLE,
    DRAW,
    PASS_THROUGH,
}

enum class ShapeKind {
    RECTANGLE,
    OVAL,
    LINE,
    ARROW,
}

enum class DrawingTool {
    PEN,
    HIGHLIGHTER,
    SHAPE_RECTANGLE,
    SHAPE_OVAL,
    SHAPE_LINE,
    SHAPE_ARROW,
    MOVE_SELECT,
    ERASER,
    NUMBER_MARKER,
    TEXT_LABEL,
    LASER;

    val isShape: Boolean
        get() = this == SHAPE_RECTANGLE || this == SHAPE_OVAL || this == SHAPE_LINE || this == SHAPE_ARROW

    fun toShapeKindOrNull(): ShapeKind? = when (this) {
        SHAPE_RECTANGLE -> ShapeKind.RECTANGLE
        SHAPE_OVAL -> ShapeKind.OVAL
        SHAPE_LINE -> ShapeKind.LINE
        SHAPE_ARROW -> ShapeKind.ARROW
        else -> null
    }
}

fun DefaultToolPreference.toDrawingTool(): DrawingTool = when (this) {
    DefaultToolPreference.PEN -> DrawingTool.PEN
    DefaultToolPreference.HIGHLIGHTER -> DrawingTool.HIGHLIGHTER
    DefaultToolPreference.RECTANGLE -> DrawingTool.SHAPE_RECTANGLE
    DefaultToolPreference.OVAL -> DrawingTool.SHAPE_OVAL
    DefaultToolPreference.LINE -> DrawingTool.SHAPE_LINE
    DefaultToolPreference.ARROW -> DrawingTool.SHAPE_ARROW
    DefaultToolPreference.NUMBER_MARKER -> DrawingTool.NUMBER_MARKER
    DefaultToolPreference.TEXT_LABEL -> DrawingTool.TEXT_LABEL
    DefaultToolPreference.LASER -> DrawingTool.LASER
}

fun DrawingTool.toDefaultPreferenceOrNull(): DefaultToolPreference? = when (this) {
    DrawingTool.PEN -> DefaultToolPreference.PEN
    DrawingTool.HIGHLIGHTER -> DefaultToolPreference.HIGHLIGHTER
    DrawingTool.SHAPE_RECTANGLE -> DefaultToolPreference.RECTANGLE
    DrawingTool.SHAPE_OVAL -> DefaultToolPreference.OVAL
    DrawingTool.SHAPE_LINE -> DefaultToolPreference.LINE
    DrawingTool.SHAPE_ARROW -> DefaultToolPreference.ARROW
    DrawingTool.NUMBER_MARKER -> DefaultToolPreference.NUMBER_MARKER
    DrawingTool.TEXT_LABEL -> DefaultToolPreference.TEXT_LABEL
    DrawingTool.LASER -> DefaultToolPreference.LASER
    DrawingTool.MOVE_SELECT, DrawingTool.ERASER -> null
}

data class NormalizedPoint(
    val x: Float,
    val y: Float,
    val pressure: Float = 1.0f,
)

sealed interface MarkObject {
    val id: String
    val colorArgb: Int
    val alpha: Float
    val createdAtMs: Long

    data class StrokeMark(
        override val id: String = UUID.randomUUID().toString(),
        val points: List<NormalizedPoint>,
        override val colorArgb: Int,
        val strokeWidthDp: Float,
        override val alpha: Float,
        val isHighlighter: Boolean,
        override val createdAtMs: Long,
    ) : MarkObject

    data class ShapeMark(
        override val id: String = UUID.randomUUID().toString(),
        val kind: ShapeKind,
        val startX: Float,
        val startY: Float,
        val endX: Float,
        val endY: Float,
        override val colorArgb: Int,
        val strokeWidthDp: Float,
        override val alpha: Float,
        val filled: Boolean,
        override val createdAtMs: Long,
    ) : MarkObject

    data class NumberMarkerMark(
        override val id: String = UUID.randomUUID().toString(),
        val number: Int,
        val x: Float,
        val y: Float,
        val radiusDp: Float = 16f,
        override val colorArgb: Int,
        override val alpha: Float,
        override val createdAtMs: Long,
    ) : MarkObject

    data class TextLabelMark(
        override val id: String = UUID.randomUUID().toString(),
        val text: String,
        val x: Float,
        val y: Float,
        val fontSizeSp: Float = 16f,
        override val colorArgb: Int,
        override val alpha: Float,
        override val createdAtMs: Long,
    ) : MarkObject
}

data class LaserTrailPoint(
    val x: Float,
    val y: Float,
    val timestampMs: Long,
)

data class ColorPreset(
    val name: String,
    val argb: Int,
)

object PresetColors {
    val Red = 0xFFEF4444.toInt()
    val Cobalt = 0xFF2563EB.toInt()
    val Emerald = 0xFF16A34A.toInt()
    val Amber = 0xFFF59E0B.toInt()
    val Violet = 0xFF7C3AED.toInt()
    val Cyan = 0xFF06B6D4.toInt()
    val White = 0xFFFFFFFF.toInt()
    val Ink = 0xFF111827.toInt()

    val all: List<ColorPreset> = listOf(
        ColorPreset("Red", Red),
        ColorPreset("Cobalt", Cobalt),
        ColorPreset("Emerald", Emerald),
        ColorPreset("Amber", Amber),
        ColorPreset("Violet", Violet),
        ColorPreset("Cyan", Cyan),
        ColorPreset("White", White),
        ColorPreset("Ink", Ink),
    )
}
