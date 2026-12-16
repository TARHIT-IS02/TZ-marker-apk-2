package com.tzerone.tzmarker

import com.tzerone.tzmarker.domain.CanvasHistoryReducer
import com.tzerone.tzmarker.domain.CanvasHistoryState
import com.tzerone.tzmarker.domain.MarkObject
import com.tzerone.tzmarker.domain.NormalizedPoint
import com.tzerone.tzmarker.domain.PresetColors
import com.tzerone.tzmarker.domain.ShapeKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CanvasHistoryTest {

    private fun sampleStroke(id: String, createdAt: Long = 1000L) = MarkObject.StrokeMark(
        id = id,
        points = listOf(NormalizedPoint(0.1f, 0.1f), NormalizedPoint(0.5f, 0.5f)),
        colorArgb = PresetColors.Red,
        strokeWidthDp = 6f,
        alpha = 1f,
        isHighlighter = false,
        createdAtMs = createdAt,
    )

    @Test
    fun `undo and redo restore marks accurately`() {
        var state = CanvasHistoryState()
        val s1 = sampleStroke("s1")
        val s2 = sampleStroke("s2")

        state = CanvasHistoryReducer.addMark(state, s1)
        state = CanvasHistoryReducer.addMark(state, s2)
        assertEquals(2, state.marks.size)
        assertTrue(state.canUndo)
        assertFalse(state.canRedo)

        state = CanvasHistoryReducer.undo(state)
        assertEquals(listOf(s1), state.marks)
        assertTrue(state.canRedo)

        state = CanvasHistoryReducer.undo(state)
        assertTrue(state.marks.isEmpty())
        assertFalse(state.canUndo)

        state = CanvasHistoryReducer.redo(state)
        assertEquals(listOf(s1), state.marks)
    }

    @Test
    fun `clearAll and restoreCleared support 5 second undo`() {
        var state = CanvasHistoryState()
        val s1 = sampleStroke("s1")
        val rect = MarkObject.ShapeMark(
            id = "r1",
            kind = ShapeKind.RECTANGLE,
            startX = 0.2f,
            startY = 0.2f,
            endX = 0.7f,
            endY = 0.7f,
            colorArgb = PresetColors.Cobalt,
            strokeWidthDp = 4f,
            alpha = 1f,
            filled = false,
            createdAtMs = 1000L,
        )
        state = CanvasHistoryReducer.addMark(state, s1)
        state = CanvasHistoryReducer.addMark(state, rect)
        assertEquals(2, state.marks.size)

        state = CanvasHistoryReducer.clearAll(state)
        assertTrue(state.marks.isEmpty())
        assertTrue(state.canUndo)

        state = CanvasHistoryReducer.restoreCleared(state)
        assertEquals(2, state.marks.size)
        assertEquals(listOf(s1, rect), state.marks)
    }

    @Test
    fun `number markers auto increment and recompute after undo`() {
        var state = CanvasHistoryState()
        val n1 = MarkObject.NumberMarkerMark(number = state.nextMarkerNumber, x = 0.2f, y = 0.2f, colorArgb = PresetColors.Red, alpha = 1f, createdAtMs = 100L)
        state = CanvasHistoryReducer.addMark(state, n1)
        assertEquals(2, state.nextMarkerNumber)

        val n2 = MarkObject.NumberMarkerMark(number = state.nextMarkerNumber, x = 0.4f, y = 0.4f, colorArgb = PresetColors.Red, alpha = 1f, createdAtMs = 200L)
        state = CanvasHistoryReducer.addMark(state, n2)
        assertEquals(3, state.nextMarkerNumber)

        state = CanvasHistoryReducer.undo(state)
        assertEquals(2, state.nextMarkerNumber)
    }

    @Test
    fun `pruneExpired removes marks older than fade duration`() {
        var state = CanvasHistoryState()
        state = CanvasHistoryReducer.addMark(state, sampleStroke("old", createdAt = 1000L))
        state = CanvasHistoryReducer.addMark(state, sampleStroke("fresh", createdAt = 9000L))

        val pruned = CanvasHistoryReducer.pruneExpired(state, nowMs = 11000L, fadeDurationMs = 5000L)
        assertEquals(1, pruned.marks.size)
        assertEquals("fresh", pruned.marks.first().id)
    }
}
