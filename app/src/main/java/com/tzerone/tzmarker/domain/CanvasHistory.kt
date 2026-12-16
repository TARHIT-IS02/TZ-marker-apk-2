package com.tzerone.tzmarker.domain

data class CanvasHistoryState(
    val marks: List<MarkObject> = emptyList(),
    val undoStack: List<List<MarkObject>> = emptyList(),
    val redoStack: List<List<MarkObject>> = emptyList(),
    val nextMarkerNumber: Int = 1,
    val lastClearedSnapshot: List<MarkObject>? = null,
    val lastClearedMarkerNumber: Int = 1,
) {
    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val hasMarks: Boolean get() = marks.isNotEmpty()
}

object CanvasHistoryReducer {
    private const val MAX_HISTORY = 50

    fun commit(state: CanvasHistoryState, newMarks: List<MarkObject>, nextNumber: Int = state.nextMarkerNumber): CanvasHistoryState {
        val nextUndo = (state.undoStack + listOf(state.marks)).takeLast(MAX_HISTORY)
        return state.copy(
            marks = newMarks,
            undoStack = nextUndo,
            redoStack = emptyList(),
            nextMarkerNumber = nextNumber,
            lastClearedSnapshot = null,
        )
    }

    fun addMark(state: CanvasHistoryState, mark: MarkObject): CanvasHistoryState {
        val nextNumber = if (mark is MarkObject.NumberMarkerMark) {
            maxOf(state.nextMarkerNumber, mark.number + 1)
        } else {
            state.nextMarkerNumber
        }
        return commit(state, state.marks + mark, nextNumber)
    }

    fun replaceMark(state: CanvasHistoryState, updated: MarkObject, pushUndo: Boolean = true): CanvasHistoryState {
        val replaced = state.marks.map { if (it.id == updated.id) updated else it }
        return if (pushUndo) {
            commit(state, replaced)
        } else {
            state.copy(marks = replaced)
        }
    }

    fun deleteMark(state: CanvasHistoryState, markId: String): CanvasHistoryState {
        val filtered = state.marks.filterNot { it.id == markId }
        if (filtered.size == state.marks.size) return state
        return commit(state, filtered)
    }

    fun undo(state: CanvasHistoryState): CanvasHistoryState {
        if (state.undoStack.isEmpty()) return state
        val previous = state.undoStack.last()
        val remainingUndo = state.undoStack.dropLast(1)
        val nextRedo = (state.redoStack + listOf(state.marks)).takeLast(MAX_HISTORY)
        val recomputedMarker = recomputeNextNumber(previous)
        return state.copy(
            marks = previous,
            undoStack = remainingUndo,
            redoStack = nextRedo,
            nextMarkerNumber = recomputedMarker,
        )
    }

    fun redo(state: CanvasHistoryState): CanvasHistoryState {
        if (state.redoStack.isEmpty()) return state
        val next = state.redoStack.last()
        val remainingRedo = state.redoStack.dropLast(1)
        val nextUndo = (state.undoStack + listOf(state.marks)).takeLast(MAX_HISTORY)
        val recomputedMarker = recomputeNextNumber(next)
        return state.copy(
            marks = next,
            undoStack = nextUndo,
            redoStack = remainingRedo,
            nextMarkerNumber = recomputedMarker,
        )
    }

    fun clearAll(state: CanvasHistoryState): CanvasHistoryState {
        if (state.marks.isEmpty()) return state
        val nextUndo = (state.undoStack + listOf(state.marks)).takeLast(MAX_HISTORY)
        return state.copy(
            marks = emptyList(),
            undoStack = nextUndo,
            redoStack = emptyList(),
            nextMarkerNumber = 1,
            lastClearedSnapshot = state.marks,
            lastClearedMarkerNumber = state.nextMarkerNumber,
        )
    }

    fun restoreCleared(state: CanvasHistoryState): CanvasHistoryState {
        val snapshot = state.lastClearedSnapshot ?: return state
        val nextUndo = if (state.undoStack.isNotEmpty() && state.undoStack.last() == snapshot) {
            state.undoStack.dropLast(1)
        } else {
            state.undoStack
        }
        return state.copy(
            marks = snapshot,
            undoStack = nextUndo,
            redoStack = emptyList(),
            nextMarkerNumber = state.lastClearedMarkerNumber,
            lastClearedSnapshot = null,
        )
    }

    fun pruneExpired(state: CanvasHistoryState, nowMs: Long, fadeDurationMs: Long): CanvasHistoryState {
        val remaining = state.marks.filter { (nowMs - it.createdAtMs) < fadeDurationMs }
        if (remaining.size == state.marks.size) return state
        return state.copy(
            marks = remaining,
            nextMarkerNumber = recomputeNextNumber(remaining),
        )
    }

    private fun recomputeNextNumber(marks: List<MarkObject>): Int {
        val maxNum = marks.filterIsInstance<MarkObject.NumberMarkerMark>().maxOfOrNull { it.number } ?: 0
        return maxNum + 1
    }
}
