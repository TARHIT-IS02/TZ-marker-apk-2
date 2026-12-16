package com.tzerone.tzmarker.domain

import com.tzerone.tzmarker.data.SettingsRepository
import com.tzerone.tzmarker.data.UserSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

data class OverlayUiState(
    val serviceRunning: Boolean = false,
    val mode: OverlayMode = OverlayMode.IDLE,
    val toolbarExpanded: Boolean = false,
    val activeTool: DrawingTool = DrawingTool.PEN,
    val lastShapeTool: DrawingTool = DrawingTool.SHAPE_RECTANGLE,
    val shapeFilled: Boolean = false,
    val activeColorArgb: Int = PresetColors.Red,
    val brushSizeDp: Float = 6f,
    val opacity: Float = 1.0f,
    val autoFadeEnabled: Boolean = true,
    val autoFadeDurationSec: Int = 8,
    val bubbleEnabled: Boolean = true,
    val selectedMarkId: String? = null,
    val pendingTextPosition: NormalizedPoint? = null,
    val history: CanvasHistoryState = CanvasHistoryState(),
    val overlayPermissionRevoked: Boolean = false,
    val clearUndoAvailable: Boolean = false,
    val clearEventId: Long = 0L,
    // Toolbar tool visibility (default 8-tool lineup ON)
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
) {
    val marks: List<MarkObject> get() = history.marks
    val canUndo: Boolean get() = history.canUndo
    val canRedo: Boolean get() = history.canRedo
    val hasMarks: Boolean get() = history.hasMarks
    val selectedMark: MarkObject?
        get() = selectedMarkId?.let { id -> history.marks.firstOrNull { it.id == id } }
}

sealed interface OverlayEvent {
    data object ShowClearSnackbar : OverlayEvent
}

@Singleton
class OverlayStateHolder @Inject constructor(
    private val settingsRepository: SettingsRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _uiState = MutableStateFlow(OverlayUiState())
    val uiState: StateFlow<OverlayUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<OverlayEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<OverlayEvent> = _events.asSharedFlow()

    private var defaultsSyncedOnce = false

    init {
        scope.launch {
            settingsRepository.settings.collect { settings ->
                applySettingsToState(settings)
            }
        }
    }

    private fun applySettingsToState(settings: UserSettings) {
        _uiState.update { current ->
            val candidateTool = if (!defaultsSyncedOnce) {
                defaultsSyncedOnce = true
                settings.defaultTool.toDrawingTool()
            } else {
                current.activeTool
            }
            val resolvedTool = ensureToolAllowed(candidateTool, settings)
            current.copy(
                activeTool = resolvedTool,
                lastShapeTool = if (resolvedTool.isShape) resolvedTool else current.lastShapeTool,
                activeColorArgb = settings.defaultColorArgb,
                brushSizeDp = settings.defaultBrushSizeDp,
                opacity = settings.opacity,
                autoFadeEnabled = settings.autoFadeEnabled,
                autoFadeDurationSec = settings.autoFadeDurationSec,
                bubbleEnabled = settings.bubbleEnabled,
                selectedMarkId = if (!settings.toolMoveEnabled) null else current.selectedMarkId,
                toolPenEnabled = settings.toolPenEnabled,
                toolShapesEnabled = settings.toolShapesEnabled,
                toolNumberEnabled = settings.toolNumberEnabled,
                toolMoveEnabled = settings.toolMoveEnabled,
                toolColorEnabled = settings.toolColorEnabled,
                toolSizeEnabled = settings.toolSizeEnabled,
                toolAutoFadeEnabled = settings.toolAutoFadeEnabled,
                toolClearEnabled = settings.toolClearEnabled,
                toolHighlightEnabled = settings.toolHighlightEnabled,
                toolEraserEnabled = settings.toolEraserEnabled,
                toolTextEnabled = settings.toolTextEnabled,
                toolLaserEnabled = settings.toolLaserEnabled,
                toolUndoEnabled = settings.toolUndoEnabled,
                toolRedoEnabled = settings.toolRedoEnabled,
            )
        }
    }

    private fun isToolEnabled(tool: DrawingTool, settings: UserSettings): Boolean {
        return when (tool) {
            DrawingTool.PEN -> settings.toolPenEnabled
            DrawingTool.SHAPE_RECTANGLE,
            DrawingTool.SHAPE_OVAL,
            DrawingTool.SHAPE_LINE,
            DrawingTool.SHAPE_ARROW -> settings.toolShapesEnabled
            DrawingTool.MOVE_SELECT -> settings.toolMoveEnabled
            DrawingTool.HIGHLIGHTER -> settings.toolHighlightEnabled
            DrawingTool.ERASER -> settings.toolEraserEnabled
            DrawingTool.NUMBER_MARKER -> settings.toolNumberEnabled
            DrawingTool.TEXT_LABEL -> settings.toolTextEnabled
            DrawingTool.LASER -> settings.toolLaserEnabled
        }
    }

    private fun ensureToolAllowed(tool: DrawingTool, settings: UserSettings): DrawingTool {
        if (isToolEnabled(tool, settings)) return tool
        val fallbacks = listOf(
            DrawingTool.PEN,
            DrawingTool.HIGHLIGHTER,
            DrawingTool.SHAPE_RECTANGLE,
            DrawingTool.NUMBER_MARKER,
            DrawingTool.MOVE_SELECT,
            DrawingTool.TEXT_LABEL,
            DrawingTool.LASER,
            DrawingTool.ERASER,
        )
        return fallbacks.firstOrNull { isToolEnabled(it, settings) } ?: DrawingTool.PEN
    }

    fun onServiceStarted(initialMode: OverlayMode = OverlayMode.DRAW) {
        val effectiveMode = if (initialMode == OverlayMode.IDLE) OverlayMode.DRAW else initialMode
        _uiState.update {
            it.copy(
                serviceRunning = true,
                mode = effectiveMode,
                toolbarExpanded = effectiveMode == OverlayMode.DRAW,
                history = CanvasHistoryState(),
                selectedMarkId = null,
                pendingTextPosition = null,
                clearUndoAvailable = false,
                overlayPermissionRevoked = false,
            )
        }
    }

    fun onServiceStopped(permissionRevoked: Boolean = false) {
        _uiState.update {
            it.copy(
                serviceRunning = false,
                mode = OverlayMode.IDLE,
                toolbarExpanded = false,
                history = CanvasHistoryState(),
                selectedMarkId = null,
                pendingTextPosition = null,
                clearUndoAvailable = false,
                overlayPermissionRevoked = permissionRevoked,
            )
        }
    }

    fun clearPermissionRevokedFlag() {
        _uiState.update { it.copy(overlayPermissionRevoked = false) }
    }

    fun setMode(mode: OverlayMode) {
        _uiState.update { current ->
            val target = if (!current.serviceRunning) OverlayMode.IDLE else mode
            current.copy(
                mode = target,
                toolbarExpanded = target == OverlayMode.DRAW,
                selectedMarkId = if (target != OverlayMode.DRAW) null else current.selectedMarkId,
                pendingTextPosition = if (target != OverlayMode.DRAW) null else current.pendingTextPosition,
            )
        }
    }

    /**
     * Tapping the floating bubble opens/closes the popup toolbar and directly toggles
     * Draw mode (when popup is open) vs Touch/Pass-through mode (when popup is closed).
     */
    fun onBubbleTap() {
        _uiState.update { current ->
            if (!current.serviceRunning) return@update current
            val nextExpanded = !current.toolbarExpanded
            val nextMode = if (nextExpanded) OverlayMode.DRAW else OverlayMode.PASS_THROUGH
            current.copy(
                toolbarExpanded = nextExpanded,
                mode = nextMode,
                selectedMarkId = if (nextMode != OverlayMode.DRAW) null else current.selectedMarkId,
                pendingTextPosition = if (nextMode != OverlayMode.DRAW) null else current.pendingTextPosition,
            )
        }
    }

    /**
     * Long-pressing the bubble when closed/dismissed reopens the popup and enables Draw mode.
     */
    fun onBubbleLongPress() {
        _uiState.update { current ->
            if (!current.serviceRunning) return@update current
            if (!current.toolbarExpanded) {
                current.copy(
                    toolbarExpanded = true,
                    mode = OverlayMode.DRAW,
                )
            } else {
                current
            }
        }
    }

    fun setToolbarExpanded(expanded: Boolean) {
        _uiState.update { current ->
            val nextMode = if (!current.serviceRunning) {
                OverlayMode.IDLE
            } else if (expanded) {
                OverlayMode.DRAW
            } else {
                OverlayMode.PASS_THROUGH
            }
            current.copy(
                toolbarExpanded = if (current.serviceRunning) expanded else false,
                mode = nextMode,
                selectedMarkId = if (nextMode != OverlayMode.DRAW) null else current.selectedMarkId,
                pendingTextPosition = if (nextMode != OverlayMode.DRAW) null else current.pendingTextPosition,
            )
        }
    }

    fun selectTool(tool: DrawingTool) {
        _uiState.update { current ->
            current.copy(
                activeTool = tool,
                lastShapeTool = if (tool.isShape) tool else current.lastShapeTool,
                mode = if (current.serviceRunning) OverlayMode.DRAW else current.mode,
                selectedMarkId = if (tool == DrawingTool.MOVE_SELECT) current.selectedMarkId else null,
            )
        }
    }

    fun toggleShapeFilled() {
        _uiState.update { it.copy(shapeFilled = !it.shapeFilled) }
    }

    fun selectColor(colorArgb: Int) {
        _uiState.update { it.copy(activeColorArgb = colorArgb) }
    }

    fun setBrushSizeDp(sizeDp: Float) {
        _uiState.update { it.copy(brushSizeDp = sizeDp.coerceIn(2f, 40f)) }
    }

    fun setOpacity(opacity: Float) {
        _uiState.update { it.copy(opacity = opacity.coerceIn(0.2f, 1.0f)) }
    }

    fun setAutoFadeEnabled(enabled: Boolean) {
        _uiState.update { it.copy(autoFadeEnabled = enabled) }
        scope.launch {
            settingsRepository.setAutoFadeEnabled(enabled)
        }
    }

    fun resetToDefaults() {
        _uiState.update { current ->
            current.copy(
                activeTool = DrawingTool.PEN,
                lastShapeTool = DrawingTool.SHAPE_RECTANGLE,
                shapeFilled = false,
                activeColorArgb = PresetColors.Red,
                brushSizeDp = 6f,
                opacity = 1.0f,
                autoFadeEnabled = true,
                autoFadeDurationSec = 8,
                bubbleEnabled = true,
                selectedMarkId = null,
                pendingTextPosition = null,
                toolPenEnabled = true,
                toolShapesEnabled = true,
                toolNumberEnabled = true,
                toolMoveEnabled = true,
                toolColorEnabled = true,
                toolSizeEnabled = true,
                toolAutoFadeEnabled = true,
                toolClearEnabled = true,
                toolHighlightEnabled = false,
                toolEraserEnabled = false,
                toolTextEnabled = false,
                toolLaserEnabled = false,
                toolUndoEnabled = false,
                toolRedoEnabled = false,
            )
        }
    }

    fun selectMark(markId: String?) {
        _uiState.update { it.copy(selectedMarkId = markId) }
    }

    fun addMark(mark: MarkObject) {
        _uiState.update { current ->
            current.copy(
                history = CanvasHistoryReducer.addMark(current.history, mark),
                clearUndoAvailable = false,
            )
        }
    }

    fun commitMarkEdit(updatedMark: MarkObject, originalSnapshot: List<MarkObject>? = null) {
        _uiState.update { current ->
            val newMarks = current.history.marks.map { if (it.id == updatedMark.id) updatedMark else it }
            val nextHistory = if (originalSnapshot != null && originalSnapshot != newMarks) {
                current.history.copy(
                    marks = newMarks,
                    undoStack = (current.history.undoStack + listOf(originalSnapshot)).takeLast(50),
                    redoStack = emptyList(),
                    lastClearedSnapshot = null,
                )
            } else {
                CanvasHistoryReducer.replaceMark(current.history, updatedMark, pushUndo = true)
            }
            current.copy(history = nextHistory, clearUndoAvailable = false)
        }
    }

    fun updateMarkPreview(updatedMark: MarkObject) {
        _uiState.update { current ->
            current.copy(
                history = CanvasHistoryReducer.replaceMark(current.history, updatedMark, pushUndo = false),
            )
        }
    }

    fun deleteMark(markId: String) {
        _uiState.update { current ->
            current.copy(
                history = CanvasHistoryReducer.deleteMark(current.history, markId),
                selectedMarkId = if (current.selectedMarkId == markId) null else current.selectedMarkId,
                clearUndoAvailable = false,
            )
        }
    }

    fun deleteSelectedMark() {
        val selected = _uiState.value.selectedMarkId ?: return
        deleteMark(selected)
    }

    fun undo() {
        _uiState.update { current ->
            val nextHistory = CanvasHistoryReducer.undo(current.history)
            val validSelection = current.selectedMarkId?.takeIf { id ->
                nextHistory.marks.any { it.id == id }
            }
            current.copy(
                history = nextHistory,
                selectedMarkId = validSelection,
                clearUndoAvailable = false,
            )
        }
    }

    fun redo() {
        _uiState.update { current ->
            val nextHistory = CanvasHistoryReducer.redo(current.history)
            val validSelection = current.selectedMarkId?.takeIf { id ->
                nextHistory.marks.any { it.id == id }
            }
            current.copy(
                history = nextHistory,
                selectedMarkId = validSelection,
                clearUndoAvailable = false,
            )
        }
    }

    fun clearAll() {
        val current = _uiState.value
        if (!current.hasMarks) return
        _uiState.update {
            it.copy(
                history = CanvasHistoryReducer.clearAll(it.history),
                selectedMarkId = null,
                clearUndoAvailable = true,
                clearEventId = it.clearEventId + 1L,
            )
        }
        _events.tryEmit(OverlayEvent.ShowClearSnackbar)
    }

    fun undoClearAll() {
        _uiState.update {
            it.copy(
                history = CanvasHistoryReducer.restoreCleared(it.history),
                clearUndoAvailable = false,
            )
        }
    }

    fun pruneExpiredMarks(nowMs: Long) {
        val current = _uiState.value
        if (!current.autoFadeEnabled || current.marks.isEmpty()) return
        val fadeMs = current.autoFadeDurationSec * 1000L
        val pruned = CanvasHistoryReducer.pruneExpired(current.history, nowMs, fadeMs)
        if (pruned !== current.history) {
            val validSelection = current.selectedMarkId?.takeIf { id ->
                pruned.marks.any { it.id == id }
            }
            _uiState.update { it.copy(history = pruned, selectedMarkId = validSelection) }
        }
    }

    fun requestTextLabelAt(point: NormalizedPoint) {
        _uiState.update { it.copy(pendingTextPosition = point) }
    }

    fun cancelTextLabel() {
        _uiState.update { it.copy(pendingTextPosition = null) }
    }

    fun placeTextLabel(text: String, nowMs: Long) {
        val pos = _uiState.value.pendingTextPosition ?: NormalizedPoint(0.5f, 0.45f)
        val trimmed = text.trim()
        _uiState.update { it.copy(pendingTextPosition = null) }
        if (trimmed.isEmpty()) return
        val current = _uiState.value
        addMark(
            MarkObject.TextLabelMark(
                text = trimmed,
                x = pos.x,
                y = pos.y,
                fontSizeSp = (14f + current.brushSizeDp * 0.45f).coerceIn(14f, 30f),
                colorArgb = current.activeColorArgb,
                alpha = current.opacity,
                createdAtMs = nowMs,
            ),
        )
    }
}
