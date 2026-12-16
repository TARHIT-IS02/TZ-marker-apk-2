package com.tzerone.tzmarker

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.tzerone.tzmarker.data.SettingsRepository
import com.tzerone.tzmarker.domain.DrawingTool
import com.tzerone.tzmarker.domain.OverlayMode
import com.tzerone.tzmarker.domain.OverlayStateHolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class OverlayStateMachineTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `mode switching and bubble tap toggle cleanly between DRAW with popup and PASS_THROUGH`() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { File(tempFolder.root, "test_prefs.preferences_pb") },
        )
        val repo = SettingsRepository(dataStore)
        val holder = OverlayStateHolder(repo)
        delay(50)

        val initial = holder.uiState.value
        assertEquals(OverlayMode.IDLE, initial.mode)
        assertFalse(initial.serviceRunning)
        assertFalse(initial.toolbarExpanded)

        // Default 8-tool lineup (Pen, Shapes, Number, Move, Color, Size, Auto-fade, Clear) + autoFadeEnabled are ON; extras are OFF
        assertTrue(initial.toolPenEnabled)
        assertTrue(initial.toolShapesEnabled)
        assertTrue(initial.toolNumberEnabled)
        assertTrue(initial.toolMoveEnabled)
        assertTrue(initial.toolColorEnabled)
        assertTrue(initial.toolSizeEnabled)
        assertTrue(initial.toolAutoFadeEnabled)
        assertTrue(initial.toolClearEnabled)
        assertFalse(initial.toolUndoEnabled)
        assertFalse(initial.toolRedoEnabled)
        assertFalse(initial.toolEraserEnabled)
        assertFalse(initial.toolHighlightEnabled)
        assertFalse(initial.toolTextEnabled)
        assertFalse(initial.toolLaserEnabled)
        assertTrue(initial.autoFadeEnabled)

        // Starting service opens popup and enters DRAW mode
        holder.onServiceStarted(OverlayMode.DRAW)
        assertTrue(holder.uiState.value.serviceRunning)
        assertEquals(OverlayMode.DRAW, holder.uiState.value.mode)
        assertTrue(holder.uiState.value.toolbarExpanded)

        // Adding a mark populates canvas history
        holder.addMark(
            com.tzerone.tzmarker.domain.MarkObject.StrokeMark(
                id = "mark-1",
                points = listOf(
                    com.tzerone.tzmarker.domain.NormalizedPoint(0.1f, 0.1f),
                    com.tzerone.tzmarker.domain.NormalizedPoint(0.5f, 0.5f),
                ),
                colorArgb = initial.activeColorArgb,
                strokeWidthDp = 6f,
                alpha = 1f,
                isHighlighter = false,
                createdAtMs = 1000L,
            ),
        )
        assertTrue(holder.uiState.value.hasMarks)
        assertTrue(holder.uiState.value.canUndo)

        // Tapping bubble closes popup and enters PASS_THROUGH mode
        holder.onBubbleTap()
        assertEquals(OverlayMode.PASS_THROUGH, holder.uiState.value.mode)
        assertFalse(holder.uiState.value.toolbarExpanded)

        // Tapping bubble again opens popup and restores DRAW mode
        holder.onBubbleTap()
        assertEquals(OverlayMode.DRAW, holder.uiState.value.mode)
        assertTrue(holder.uiState.value.toolbarExpanded)

        // Long-pressing bubble when closed reopens popup and enters DRAW mode
        holder.setToolbarExpanded(false)
        assertEquals(OverlayMode.PASS_THROUGH, holder.uiState.value.mode)
        holder.onBubbleLongPress()
        assertTrue(holder.uiState.value.toolbarExpanded)
        assertEquals(OverlayMode.DRAW, holder.uiState.value.mode)

        // Selecting a tool in PASS_THROUGH switches back to DRAW
        holder.setToolbarExpanded(false)
        repo.setToolHighlightEnabled(true)
        delay(50)
        holder.selectTool(DrawingTool.HIGHLIGHTER)
        assertEquals(OverlayMode.DRAW, holder.uiState.value.mode)
        assertEquals(DrawingTool.HIGHLIGHTER, holder.uiState.value.activeTool)

        // Disabling that optional tool falls back safely to PEN
        repo.setToolHighlightEnabled(false)
        delay(50)
        assertEquals(DrawingTool.PEN, holder.uiState.value.activeTool)

        // Enabling Move allows MOVE_SELECT + mark selection; disabling Move falls back to PEN & clears selection
        repo.setToolMoveEnabled(true)
        delay(50)
        assertTrue(holder.uiState.value.toolMoveEnabled)
        holder.selectTool(DrawingTool.MOVE_SELECT)
        holder.selectMark("mark-1")
        assertEquals(DrawingTool.MOVE_SELECT, holder.uiState.value.activeTool)
        assertEquals("mark-1", holder.uiState.value.selectedMarkId)

        repo.setToolMoveEnabled(false)
        delay(50)
        assertFalse(holder.uiState.value.toolMoveEnabled)
        assertEquals(DrawingTool.PEN, holder.uiState.value.activeTool)
        assertEquals(null, holder.uiState.value.selectedMarkId)

        // Reset restores defaults cleanly while keeping active service usable
        holder.resetToDefaults()
        assertFalse(holder.uiState.value.toolHighlightEnabled)
        assertTrue(holder.uiState.value.toolMoveEnabled)
        assertTrue(holder.uiState.value.toolNumberEnabled)
        assertTrue(holder.uiState.value.autoFadeEnabled)
        assertEquals(DrawingTool.PEN, holder.uiState.value.activeTool)

        // Stopping clears existing marks so next session starts with a fresh canvas
        holder.onServiceStopped(permissionRevoked = true)
        assertFalse(holder.uiState.value.serviceRunning)
        assertEquals(OverlayMode.IDLE, holder.uiState.value.mode)
        assertFalse(holder.uiState.value.toolbarExpanded)
        assertTrue(holder.uiState.value.overlayPermissionRevoked)
        assertFalse(holder.uiState.value.hasMarks)
        assertFalse(holder.uiState.value.canUndo)
        assertFalse(holder.uiState.value.canRedo)

        holder.onServiceStarted(OverlayMode.DRAW)
        assertFalse(holder.uiState.value.hasMarks)
    }
}
