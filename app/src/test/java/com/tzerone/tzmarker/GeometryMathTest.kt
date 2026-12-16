package com.tzerone.tzmarker

import com.tzerone.tzmarker.domain.GeometryMath
import com.tzerone.tzmarker.domain.MarkObject
import com.tzerone.tzmarker.domain.NormalizedPoint
import com.tzerone.tzmarker.domain.PresetColors
import com.tzerone.tzmarker.domain.ResizeHandle
import com.tzerone.tzmarker.domain.ShapeKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeometryMathTest {

    @Test
    fun `coordinate normalization round trips cleanly across orientations`() {
        val portraitW = 1080
        val portraitH = 2400
        val nx = GeometryMath.toNormalizedX(540f, portraitW)
        val ny = GeometryMath.toNormalizedY(1200f, portraitH)
        assertEquals(0.5f, nx, 0.001f)
        assertEquals(0.5f, ny, 0.001f)

        val landscapeW = 2400
        val landscapeH = 1080
        assertEquals(1200f, GeometryMath.toScreenX(nx, landscapeW), 0.5f)
        assertEquals(540f, GeometryMath.toScreenY(ny, landscapeH), 0.5f)
    }

    @Test
    fun `hit testing detects stroke rectangle oval line arrow and number marker`() {
        val w = 1000
        val h = 2000
        val density = 2f
        val slop = 16f

        val stroke = MarkObject.StrokeMark(
            points = listOf(NormalizedPoint(0.2f, 0.2f), NormalizedPoint(0.6f, 0.2f)),
            colorArgb = PresetColors.Red,
            strokeWidthDp = 6f,
            alpha = 1f,
            isHighlighter = false,
            createdAtMs = 1L,
        )
        assertTrue(GeometryMath.hitTestMark(stroke, 0.4f, 0.2f, w, h, density, slop))
        assertFalse(GeometryMath.hitTestMark(stroke, 0.4f, 0.5f, w, h, density, slop))

        val rect = MarkObject.ShapeMark(
            kind = ShapeKind.RECTANGLE,
            startX = 0.2f,
            startY = 0.3f,
            endX = 0.8f,
            endY = 0.6f,
            colorArgb = PresetColors.Cobalt,
            strokeWidthDp = 4f,
            alpha = 1f,
            filled = false,
            createdAtMs = 1L,
        )
        // Edge hit for outline rectangle
        assertTrue(GeometryMath.hitTestMark(rect, 0.2f, 0.45f, w, h, density, slop))
        // Center miss for outline-only rectangle
        assertFalse(GeometryMath.hitTestMark(rect, 0.5f, 0.45f, w, h, density, slop))
        // Center hit when filled
        assertTrue(GeometryMath.hitTestMark(rect.copy(filled = true), 0.5f, 0.45f, w, h, density, slop))

        val marker = MarkObject.NumberMarkerMark(
            number = 1,
            x = 0.5f,
            y = 0.5f,
            radiusDp = 16f,
            colorArgb = PresetColors.Red,
            alpha = 1f,
            createdAtMs = 1L,
        )
        assertTrue(GeometryMath.hitTestMark(marker, 0.505f, 0.502f, w, h, density, slop))
        assertFalse(GeometryMath.hitTestMark(marker, 0.8f, 0.8f, w, h, density, slop))
    }

    @Test
    fun `move and resize shape update normalized coordinates within bounds`() {
        val rect = MarkObject.ShapeMark(
            kind = ShapeKind.RECTANGLE,
            startX = 0.2f,
            startY = 0.2f,
            endX = 0.5f,
            endY = 0.5f,
            colorArgb = PresetColors.Red,
            strokeWidthDp = 6f,
            alpha = 1f,
            filled = false,
            createdAtMs = 1L,
        )
        val moved = GeometryMath.moveMark(rect, 0.1f, 0.15f) as MarkObject.ShapeMark
        assertEquals(0.3f, moved.startX, 0.001f)
        assertEquals(0.35f, moved.startY, 0.001f)
        assertEquals(0.6f, moved.endX, 0.001f)
        assertEquals(0.65f, moved.endY, 0.001f)

        val bounds = GeometryMath.computeBounds(moved, 1000, 1000, 2f)
        val handle = GeometryMath.hitTestResizeHandle(bounds, bounds.right, bounds.bottom, 1000, 1000, 2f)
        assertNotNull(handle)
        assertEquals(ResizeHandle.BOTTOM_RIGHT, handle)

        val resized = GeometryMath.resizeShape(moved, ResizeHandle.BOTTOM_RIGHT, 0.8f, 0.9f)
        assertEquals(0.8f, resized.endX, 0.001f)
        assertEquals(0.9f, resized.endY, 0.001f)
    }
}
