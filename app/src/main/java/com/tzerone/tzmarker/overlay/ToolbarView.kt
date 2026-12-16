package com.tzerone.tzmarker.overlay

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Space
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import com.tzerone.tzmarker.R
import com.tzerone.tzmarker.data.ToolbarSize
import com.tzerone.tzmarker.domain.DrawingTool
import com.tzerone.tzmarker.domain.OverlayUiState
import com.tzerone.tzmarker.domain.PresetColors
import kotlin.math.roundToInt

class ToolbarView(
    context: Context,
    private val onSelectTool: (DrawingTool) -> Unit,
    private val onToggleShapeFill: () -> Unit,
    private val onSelectColor: (Int) -> Unit,
    private val onChangeBrushSize: (Float) -> Unit,
    private val onToggleAutoFade: (Boolean) -> Unit,
    private val onUndo: () -> Unit,
    private val onRedo: () -> Unit,
    private val onClear: () -> Unit,
    private val onDeleteSelected: () -> Unit,
    private val onLayoutSizeChanged: () -> Unit,
) : LinearLayout(context) {

    enum class SubPanel {
        NONE,
        SHAPES,
        COLOR,
        SIZE,
    }

    private var openSubPanel: SubPanel = SubPanel.NONE
    private var currentState: OverlayUiState = OverlayUiState()
    private var isDark: Boolean = false
    private var toolbarSize: ToolbarSize = ToolbarSize.MEDIUM
    private var confirmBeforeClear: Boolean = false
    private var clearConfirmArmed: Boolean = false
    private var lastGridSignature: String = ""
    private var currentGridCols: Int = 4

    private val clearDisarmRunnable = Runnable {
        clearConfirmArmed = false
        applyThemeAndSize()
    }

    private val interTypeface = OverlayStyle.interTypeface(context)
    private val banglaTypeface = OverlayStyle.banglaTypeface(context)
    private val monoTypeface = OverlayStyle.monoTypeface(context)

    private fun boldTypefaceFor(text: String): Typeface {
        val base = if (OverlayStyle.containsBengali(text)) banglaTypeface else interTypeface
        return Typeface.create(base, Typeface.BOLD)
    }

    private val cardBackground = GradientDrawable()

    private lateinit var gridContainer: LinearLayout

    // Default 8-tool lineup tiles (all individually toggleable in Settings -> Tools)
    private lateinit var penBtn: ToolTileButton
    private lateinit var shapesBtn: ToolTileButton
    private lateinit var numberBtn: ToolTileButton
    private lateinit var moveBtn: ToolTileButton
    private lateinit var colorBtn: ToolTileButton
    private lateinit var colorSwatchIndicator: View
    private val colorSwatchDrawable = GradientDrawable()
    private lateinit var sizeBtn: ToolTileButton
    private lateinit var autoFadeBtn: ToolTileButton
    private lateinit var clearBtn: ToolTileButton
    private lateinit var deleteSelectedBtn: ToolTileButton

    // Extra optional tiles (OFF by default, toggleable in Settings -> Tools)
    private lateinit var highlightBtn: ToolTileButton
    private lateinit var eraserBtn: ToolTileButton
    private lateinit var textBtn: ToolTileButton
    private lateinit var laserBtn: ToolTileButton
    private lateinit var undoBtn: ToolTileButton
    private lateinit var redoBtn: ToolTileButton

    // Subpanels
    private lateinit var divider2: View
    private lateinit var subPanelContainer: LinearLayout

    private lateinit var shapesPanel: LinearLayout
    private lateinit var rectBtn: ToolTileButton
    private lateinit var ovalBtn: ToolTileButton
    private lateinit var lineBtn: ToolTileButton
    private lateinit var arrowBtn: ToolTileButton
    private lateinit var fillBtn: ToolTileButton

    private lateinit var colorPanel: LinearLayout
    private val swatchViews = ArrayList<Triple<Int, FrameLayout, GradientDrawable>>(PresetColors.all.size)

    private lateinit var sizePanel: LinearLayout
    private lateinit var sizeSeekBar: SeekBar
    private lateinit var sizeMonoLabel: TextView
    private lateinit var sizePreviewDot: View
    private val sizePreviewDrawable = GradientDrawable()

    init {
        orientation = VERTICAL
        val pad = dp(10f)
        setPadding(pad, pad, pad, pad)
        elevation = 0f
        buildLayout()
        applyThemeAndSize()
    }

    private fun dp(value: Float): Int = OverlayStyle.dpToPxInt(context, value)

    private fun buildLayout() {
        penBtn = ToolTileButton(context, R.drawable.ic_tool_pen, R.string.tool_pen) {
            openSubPanel = SubPanel.NONE
            onSelectTool(DrawingTool.PEN)
            refreshSubPanels()
        }
        shapesBtn = ToolTileButton(context, R.drawable.ic_tool_shapes, R.string.tool_shapes) {
            if (!currentState.activeTool.isShape) {
                onSelectTool(currentState.lastShapeTool)
                openSubPanel = SubPanel.SHAPES
            } else {
                openSubPanel = if (openSubPanel == SubPanel.SHAPES) SubPanel.NONE else SubPanel.SHAPES
            }
            refreshSubPanels()
        }
        numberBtn = ToolTileButton(context, R.drawable.ic_more_number, R.string.more_number_marker) {
            openSubPanel = SubPanel.NONE
            onSelectTool(DrawingTool.NUMBER_MARKER)
            refreshSubPanels()
        }
        moveBtn = ToolTileButton(context, R.drawable.ic_tool_move, R.string.tool_move) {
            openSubPanel = SubPanel.NONE
            onSelectTool(DrawingTool.MOVE_SELECT)
            refreshSubPanels()
        }
        colorBtn = ToolTileButton(context, R.drawable.ic_palette, R.string.tool_color) {
            openSubPanel = if (openSubPanel == SubPanel.COLOR) SubPanel.NONE else SubPanel.COLOR
            refreshSubPanels()
        }
        colorSwatchIndicator = View(context).apply {
            layoutParams = FrameLayout.LayoutParams(dp(9f), dp(9f), Gravity.TOP or Gravity.END).apply {
                topMargin = dp(4f)
                marginEnd = dp(4f)
            }
            background = colorSwatchDrawable
        }
        colorBtn.addBadgeView(colorSwatchIndicator)

        sizeBtn = ToolTileButton(context, R.drawable.ic_size, R.string.tool_size) {
            openSubPanel = if (openSubPanel == SubPanel.SIZE) SubPanel.NONE else SubPanel.SIZE
            refreshSubPanels()
        }
        autoFadeBtn = ToolTileButton(context, R.drawable.ic_more_autofade, R.string.more_auto_fade) {
            onToggleAutoFade(!currentState.autoFadeEnabled)
        }
        clearBtn = ToolTileButton(context, R.drawable.ic_action_clear, R.string.tool_clear) {
            if (confirmBeforeClear && !clearConfirmArmed) {
                clearConfirmArmed = true
                removeCallbacks(clearDisarmRunnable)
                postDelayed(clearDisarmRunnable, 3000L)
                applyThemeAndSize()
            } else {
                removeCallbacks(clearDisarmRunnable)
                clearConfirmArmed = false
                onClear()
            }
        }
        deleteSelectedBtn = ToolTileButton(context, R.drawable.ic_action_clear, R.string.tool_delete) {
            onDeleteSelected()
        }

        // Extra optional tiles
        highlightBtn = ToolTileButton(context, R.drawable.ic_tool_highlighter, R.string.tool_highlighter) {
            openSubPanel = SubPanel.NONE
            onSelectTool(DrawingTool.HIGHLIGHTER)
            refreshSubPanels()
        }
        eraserBtn = ToolTileButton(context, R.drawable.ic_tool_eraser, R.string.tool_eraser) {
            openSubPanel = SubPanel.NONE
            onSelectTool(DrawingTool.ERASER)
            refreshSubPanels()
        }
        textBtn = ToolTileButton(context, R.drawable.ic_more_text, R.string.more_text_label) {
            openSubPanel = SubPanel.NONE
            onSelectTool(DrawingTool.TEXT_LABEL)
            refreshSubPanels()
        }
        laserBtn = ToolTileButton(context, R.drawable.ic_more_laser, R.string.more_laser) {
            openSubPanel = SubPanel.NONE
            onSelectTool(DrawingTool.LASER)
            refreshSubPanels()
        }
        undoBtn = ToolTileButton(context, R.drawable.ic_action_undo, R.string.tool_undo) {
            onUndo()
        }
        redoBtn = ToolTileButton(context, R.drawable.ic_action_redo, R.string.tool_redo) {
            onRedo()
        }

        gridContainer = LinearLayout(context).apply {
            orientation = VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }
        addView(gridContainer)
        rebuildToolGridIfNeeded()

        // Subpanel Container
        divider2 = View(context).apply {
            visibility = GONE
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(1f)).apply {
                topMargin = dp(7f)
                bottomMargin = dp(7f)
            }
        }
        addView(divider2)

        subPanelContainer = LinearLayout(context).apply {
            orientation = VERTICAL
            visibility = GONE
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }
        buildShapesSubPanel()
        buildColorSubPanel()
        buildSizeSubPanel()
        addView(subPanelContainer)
    }

    private fun rebuildToolGridIfNeeded(): Boolean {
        val signature = buildString {
            append(currentState.toolPenEnabled)
            append(currentState.toolShapesEnabled)
            append(currentState.toolNumberEnabled)
            append(currentState.toolMoveEnabled)
            append(currentState.toolColorEnabled)
            append(currentState.toolSizeEnabled)
            append(currentState.toolAutoFadeEnabled)
            append(currentState.toolClearEnabled)
            append(currentState.toolHighlightEnabled)
            append(currentState.toolEraserEnabled)
            append(currentState.toolTextEnabled)
            append(currentState.toolLaserEnabled)
            append(currentState.toolUndoEnabled)
            append(currentState.toolRedoEnabled)
            append(currentState.selectedMarkId != null)
        }
        if (signature == lastGridSignature) return false
        lastGridSignature = signature

        // Detach existing child tiles cleanly from prior row wrappers
        for (i in 0 until gridContainer.childCount) {
            (gridContainer.getChildAt(i) as? LinearLayout)?.removeAllViews()
        }
        gridContainer.removeAllViews()

        // Default 8-tool lineup order:
        // Row 1: Pen, Shapes, Number, Move
        // Row 2: Color, Size, Auto-fade, Clear
        val tiles = mutableListOf<View>()
        if (currentState.toolPenEnabled) tiles.add(penBtn)
        if (currentState.toolShapesEnabled) tiles.add(shapesBtn)
        if (currentState.toolNumberEnabled) tiles.add(numberBtn)
        if (currentState.toolMoveEnabled) tiles.add(moveBtn)
        if (currentState.toolColorEnabled) tiles.add(colorBtn)
        if (currentState.toolSizeEnabled) tiles.add(sizeBtn)
        if (currentState.toolAutoFadeEnabled) tiles.add(autoFadeBtn)
        if (currentState.toolClearEnabled) tiles.add(clearBtn)

        // Extra optional tools
        if (currentState.toolHighlightEnabled) tiles.add(highlightBtn)
        if (currentState.toolEraserEnabled) tiles.add(eraserBtn)
        if (currentState.toolTextEnabled) tiles.add(textBtn)
        if (currentState.toolLaserEnabled) tiles.add(laserBtn)
        if (currentState.toolUndoEnabled) tiles.add(undoBtn)
        if (currentState.toolRedoEnabled) tiles.add(redoBtn)
        if (currentState.selectedMarkId != null) tiles.add(deleteSelectedBtn)

        // Dynamic layout: <= 4 tiles stay in 1 single row; 5..6 -> 3 cols; 7..8 -> 4 cols; 9 -> 3 cols; >= 10 -> 4 cols
        val cols = when {
            tiles.size <= 4 -> tiles.size.coerceAtLeast(1)
            tiles.size <= 6 -> 3
            tiles.size <= 8 -> 4
            tiles.size == 9 -> 3
            else -> 4
        }
        currentGridCols = cols
        val rows = tiles.chunked(cols)

        rows.forEachIndexed { rowIndex, rowItems ->
            val row = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                    if (rowIndex > 0) topMargin = dp(5f)
                }
            }
            rowItems.forEach { tile -> row.addView(tile, equalWeightParams()) }
            repeat(cols - rowItems.size) {
                row.addView(Space(context), spacerWeightParams())
            }
            gridContainer.addView(row)
        }
        return true
    }

    private fun buildShapesSubPanel() {
        shapesPanel = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            visibility = GONE
        }
        rectBtn = ToolTileButton(context, R.drawable.ic_shape_rect, R.string.shape_rectangle) {
            onSelectTool(DrawingTool.SHAPE_RECTANGLE)
        }
        ovalBtn = ToolTileButton(context, R.drawable.ic_shape_oval, R.string.shape_oval) {
            onSelectTool(DrawingTool.SHAPE_OVAL)
        }
        lineBtn = ToolTileButton(context, R.drawable.ic_shape_line, R.string.shape_line) {
            onSelectTool(DrawingTool.SHAPE_LINE)
        }
        arrowBtn = ToolTileButton(context, R.drawable.ic_shape_arrow, R.string.shape_arrow) {
            onSelectTool(DrawingTool.SHAPE_ARROW)
        }
        fillBtn = ToolTileButton(context, R.drawable.ic_fill_toggle, R.string.shape_fill) {
            onToggleShapeFill()
        }
        listOf(rectBtn, ovalBtn, lineBtn, arrowBtn, fillBtn).forEach {
            shapesPanel.addView(
                it,
                LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(1.5f)
                    marginEnd = dp(1.5f)
                },
            )
        }
        subPanelContainer.addView(shapesPanel)
    }

    private fun buildColorSubPanel() {
        colorPanel = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            visibility = GONE
            setPadding(dp(2f), dp(4f), dp(2f), dp(4f))
        }
        swatchViews.clear()
        for (preset in PresetColors.all) {
            val ringDrawable = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.TRANSPARENT)
            }
            val container = FrameLayout(context).apply {
                layoutParams = LayoutParams(0, dp(30f), 1f)
                contentDescription = context.getString(R.string.cd_color_swatch, preset.name)
                setOnClickListener {
                    onSelectColor(preset.argb)
                }
            }
            val ringWrapper = FrameLayout(context).apply {
                val ringSize = dp(26f)
                layoutParams = FrameLayout.LayoutParams(ringSize, ringSize, Gravity.CENTER)
                background = ringDrawable
            }
            val dot = View(context).apply {
                val dotSize = dp(20f)
                layoutParams = FrameLayout.LayoutParams(dotSize, dotSize, Gravity.CENTER)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(preset.argb)
                    setStroke(dp(1.5f), 0x33111827)
                }
            }
            ringWrapper.addView(dot)
            container.addView(ringWrapper)
            swatchViews.add(Triple(preset.argb, container, ringDrawable))
            colorPanel.addView(container)
        }
        subPanelContainer.addView(colorPanel)
    }

    private fun buildSizeSubPanel() {
        sizePanel = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            visibility = GONE
            setPadding(dp(4f), dp(4f), dp(4f), dp(4f))
        }
        val previewHolder = FrameLayout(context).apply {
            layoutParams = LayoutParams(dp(24f), dp(24f)).apply { marginEnd = dp(8f) }
        }
        sizePreviewDot = View(context).apply {
            layoutParams = FrameLayout.LayoutParams(dp(12f), dp(12f), Gravity.CENTER)
            background = sizePreviewDrawable
        }
        previewHolder.addView(sizePreviewDot)

        sizeSeekBar = SeekBar(context).apply {
            max = 38
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val dpVal = (progress + 2).toFloat()
                    updateSizePreview(dpVal)
                    if (fromUser) {
                        onChangeBrushSize(dpVal)
                    }
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        }
        sizeMonoLabel = TextView(context).apply {
            typeface = monoTypeface
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            includeFontPadding = false
            gravity = Gravity.END
            layoutParams = LayoutParams(dp(38f), LayoutParams.WRAP_CONTENT).apply {
                marginStart = dp(6f)
            }
        }
        sizePanel.addView(previewHolder)
        sizePanel.addView(sizeSeekBar)
        sizePanel.addView(sizeMonoLabel)
        subPanelContainer.addView(sizePanel)
    }

    private fun equalWeightParams(): LayoutParams {
        return LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dp(2f)
            marginEnd = dp(2f)
        }
    }

    private fun spacerWeightParams(): LayoutParams {
        return LayoutParams(0, 1, 1f).apply {
            marginStart = dp(2f)
            marginEnd = dp(2f)
        }
    }

    fun updateState(
        state: OverlayUiState,
        isDark: Boolean,
        toolbarSize: ToolbarSize,
        confirmBeforeClear: Boolean,
    ): Boolean {
        this.currentState = state
        this.isDark = isDark
        this.toolbarSize = toolbarSize
        this.confirmBeforeClear = confirmBeforeClear
        if (!confirmBeforeClear || !state.hasMarks) {
            clearConfirmArmed = false
        }
        if ((openSubPanel == SubPanel.SHAPES && !state.toolShapesEnabled) ||
            (openSubPanel == SubPanel.COLOR && !state.toolColorEnabled) ||
            (openSubPanel == SubPanel.SIZE && !state.toolSizeEnabled)
        ) {
            openSubPanel = SubPanel.NONE
        }
        val gridChanged = rebuildToolGridIfNeeded()
        applyThemeAndSize()
        refreshSubPanels(notifyLayout = false)
        return gridChanged
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(clearDisarmRunnable)
        super.onDetachedFromWindow()
    }

    private fun applyThemeAndSize() {
        val c = OverlayStyle.colors(isDark)
        cardBackground.setColor(c.surfaceFloating)
        cardBackground.cornerRadius = dp(18f).toFloat()
        cardBackground.setStroke(dp(1f), c.border)
        background = cardBackground

        divider2.setBackgroundColor(c.divider)

        val tileHeightDp = when (toolbarSize) {
            ToolbarSize.SMALL -> 44f
            ToolbarSize.MEDIUM -> 50f
            ToolbarSize.LARGE -> 58f
        }
        val iconDp = when (toolbarSize) {
            ToolbarSize.SMALL -> 17f
            ToolbarSize.MEDIUM -> 19f
            ToolbarSize.LARGE -> 22f
        }
        val labelSp = when (toolbarSize) {
            ToolbarSize.SMALL -> 9.5f
            ToolbarSize.MEDIUM -> 10.5f
            ToolbarSize.LARGE -> 11.5f
        }

        val tool = currentState.activeTool
        penBtn.render(c, active = tool == DrawingTool.PEN, enabled = true, tileHeightDp, iconDp, labelSp)
        shapesBtn.render(c, active = tool.isShape || openSubPanel == SubPanel.SHAPES, enabled = true, tileHeightDp, iconDp, labelSp)
        numberBtn.render(c, active = tool == DrawingTool.NUMBER_MARKER, enabled = true, tileHeightDp, iconDp, labelSp)
        moveBtn.render(c, active = tool == DrawingTool.MOVE_SELECT, enabled = true, tileHeightDp, iconDp, labelSp)
        colorBtn.render(c, active = openSubPanel == SubPanel.COLOR, enabled = true, tileHeightDp, iconDp, labelSp)
        sizeBtn.render(c, active = openSubPanel == SubPanel.SIZE, enabled = true, tileHeightDp, iconDp, labelSp)
        autoFadeBtn.render(c, active = currentState.autoFadeEnabled, enabled = true, tileHeightDp, iconDp, labelSp)
        clearBtn.render(
            c,
            active = clearConfirmArmed,
            enabled = currentState.hasMarks,
            tileHeightDp,
            iconDp,
            labelSp,
            destructive = currentState.hasMarks,
        )

        highlightBtn.render(c, active = tool == DrawingTool.HIGHLIGHTER, enabled = true, tileHeightDp, iconDp, labelSp)
        eraserBtn.render(c, active = tool == DrawingTool.ERASER, enabled = true, tileHeightDp, iconDp, labelSp)
        textBtn.render(c, active = tool == DrawingTool.TEXT_LABEL, enabled = true, tileHeightDp, iconDp, labelSp)
        laserBtn.render(c, active = tool == DrawingTool.LASER, enabled = true, tileHeightDp, iconDp, labelSp)
        undoBtn.render(c, active = false, enabled = currentState.canUndo, tileHeightDp, iconDp, labelSp)
        redoBtn.render(c, active = false, enabled = currentState.canRedo, tileHeightDp, iconDp, labelSp)

        colorSwatchDrawable.shape = GradientDrawable.OVAL
        colorSwatchDrawable.setColor(currentState.activeColorArgb)
        colorSwatchDrawable.setStroke(dp(1f), c.border)

        if (currentState.selectedMarkId != null) {
            deleteSelectedBtn.render(c, active = false, enabled = true, tileHeightDp, iconDp, labelSp, destructive = true)
        }

        // Sub-panel tiles
        rectBtn.render(c, active = tool == DrawingTool.SHAPE_RECTANGLE, enabled = true, tileHeightDp, iconDp, labelSp)
        ovalBtn.render(c, active = tool == DrawingTool.SHAPE_OVAL, enabled = true, tileHeightDp, iconDp, labelSp)
        lineBtn.render(c, active = tool == DrawingTool.SHAPE_LINE, enabled = true, tileHeightDp, iconDp, labelSp)
        arrowBtn.render(c, active = tool == DrawingTool.SHAPE_ARROW, enabled = true, tileHeightDp, iconDp, labelSp)
        fillBtn.render(c, active = currentState.shapeFilled, enabled = true, tileHeightDp, iconDp, labelSp)

        for ((argb, _, ring) in swatchViews) {
            val selected = argb == currentState.activeColorArgb
            if (selected) {
                ring.setStroke(dp(2f), c.accent)
            } else {
                ring.setStroke(0, Color.TRANSPARENT)
            }
        }

        val targetProgress = (currentState.brushSizeDp.roundToInt() - 2).coerceIn(0, 38)
        if (sizeSeekBar.progress != targetProgress) {
            sizeSeekBar.progress = targetProgress
        }
        val accentTint = ColorStateList.valueOf(c.accent)
        sizeSeekBar.progressTintList = accentTint
        sizeSeekBar.thumbTintList = accentTint
        sizeSeekBar.progressBackgroundTintList = ColorStateList.valueOf(c.border)
        sizeMonoLabel.setTextColor(c.textPrimary)
        updateSizePreview(currentState.brushSizeDp)
    }

    private fun updateSizePreview(sizeDp: Float) {
        sizeMonoLabel.text = "${sizeDp.roundToInt()}dp"
        val previewPx = dp(sizeDp.coerceIn(4f, 20f))
        sizePreviewDrawable.shape = GradientDrawable.OVAL
        sizePreviewDrawable.setColor(currentState.activeColorArgb)
        sizePreviewDrawable.setSize(previewPx, previewPx)
        val lp = sizePreviewDot.layoutParams
        if (lp.width != previewPx || lp.height != previewPx) {
            lp.width = previewPx
            lp.height = previewPx
            sizePreviewDot.layoutParams = lp
        } else {
            sizePreviewDot.invalidate()
        }
    }

    private fun refreshSubPanels(notifyLayout: Boolean = true) {
        val visible = openSubPanel != SubPanel.NONE
        val prevVis = subPanelContainer.visibility
        subPanelContainer.visibility = if (visible) VISIBLE else GONE
        divider2.visibility = if (visible) VISIBLE else GONE
        shapesPanel.visibility = if (openSubPanel == SubPanel.SHAPES) VISIBLE else GONE
        colorPanel.visibility = if (openSubPanel == SubPanel.COLOR) VISIBLE else GONE
        sizePanel.visibility = if (openSubPanel == SubPanel.SIZE) VISIBLE else GONE
        applyThemeAndSize()
        if (notifyLayout || prevVis != subPanelContainer.visibility) {
            onLayoutSizeChanged()
        }
    }

    fun getPreferredWidthPx(): Int {
        val effectiveCols = if (openSubPanel != SubPanel.NONE) {
            maxOf(currentGridCols, 3)
        } else {
            currentGridCols
        }
        val dpWidth = when (effectiveCols) {
            1 -> when (toolbarSize) {
                ToolbarSize.SMALL -> 80f
                ToolbarSize.MEDIUM -> 86f
                ToolbarSize.LARGE -> 94f
            }
            2 -> when (toolbarSize) {
                ToolbarSize.SMALL -> 144f
                ToolbarSize.MEDIUM -> 156f
                ToolbarSize.LARGE -> 170f
            }
            3 -> when (toolbarSize) {
                ToolbarSize.SMALL -> 216f
                ToolbarSize.MEDIUM -> 232f
                ToolbarSize.LARGE -> 252f
            }
            else -> when (toolbarSize) {
                ToolbarSize.SMALL -> 244f
                ToolbarSize.MEDIUM -> 260f
                ToolbarSize.LARGE -> 284f
            }
        }
        val screenW = resources.displayMetrics.widthPixels
        return minOf(dp(dpWidth), (screenW * 0.88f).toInt())
    }

    private inner class ToolTileButton(
        context: Context,
        private val iconRes: Int,
        private val labelRes: Int,
        private val onClick: () -> Unit,
    ) : FrameLayout(context) {

        private val contentLayout = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER
        }
        private val iconView = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_INSIDE
        }
        private val labelView = TextView(context).apply {
            val labelText = context.getString(labelRes)
            text = labelText
            typeface = boldTypefaceFor(labelText)
            gravity = Gravity.CENTER
            includeFontPadding = false
            isSingleLine = true
            ellipsize = TextUtils.TruncateAt.END
        }
        private val bgDrawable = GradientDrawable()
        private val cachedDrawable = ContextCompat.getDrawable(context, iconRes)?.mutate()

        init {
            background = bgDrawable
            contentLayout.addView(iconView)
            contentLayout.addView(labelView)
            addView(contentLayout, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
            setOnClickListener {
                if (isEnabled) {
                    onClick()
                }
            }
        }

        fun addBadgeView(badge: View) {
            addView(badge)
        }

        fun render(
            c: OverlayThemeColors,
            active: Boolean,
            enabled: Boolean,
            tileHeightDp: Float,
            iconDp: Float,
            labelSp: Float,
            destructive: Boolean = false,
        ) {
            isEnabled = enabled
            alpha = if (enabled) 1.0f else 0.38f

            val targetH = dp(tileHeightDp)
            layoutParams?.let {
                if (it.height != targetH) {
                    it.height = targetH
                    layoutParams = it
                }
            }
            val targetIconPx = dp(iconDp)
            val iconLp = iconView.layoutParams as? LinearLayout.LayoutParams
            if (iconLp == null || iconLp.width != targetIconPx || iconLp.height != targetIconPx) {
                iconView.layoutParams = LinearLayout.LayoutParams(targetIconPx, targetIconPx)
            }
            labelView.setTextSize(TypedValue.COMPLEX_UNIT_SP, labelSp)
            labelView.setPadding(dp(2f), dp(2f), dp(2f), 0)

            bgDrawable.cornerRadius = dp(11f).toFloat()
            when {
                active -> {
                    bgDrawable.setColor(c.accentSoft)
                    bgDrawable.setStroke(dp(1.5f), c.accent)
                }
                destructive -> {
                    bgDrawable.setColor(c.dangerSoft)
                    bgDrawable.setStroke(dp(1f), c.border)
                }
                else -> {
                    bgDrawable.setColor(c.surface)
                    bgDrawable.setStroke(dp(1f), c.border)
                }
            }

            val tintColor = when {
                active -> c.accent
                destructive -> c.danger
                else -> c.textPrimary
            }
            cachedDrawable?.let { drawable ->
                DrawableCompat.setTint(drawable, tintColor)
                if (iconView.drawable !== drawable) {
                    iconView.setImageDrawable(drawable)
                }
            }
            labelView.setTextColor(
                when {
                    active -> c.accent
                    destructive -> c.danger
                    else -> c.textMuted
                },
            )
            contentDescription = context.getString(labelRes)
        }
    }
}
