package com.tzerone.tzmarker.overlay

import android.content.Context
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Point
import android.os.Build
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import com.tzerone.tzmarker.data.AppThemeMode
import com.tzerone.tzmarker.data.LocaleHelper
import com.tzerone.tzmarker.data.UserSettings
import com.tzerone.tzmarker.domain.OverlayMode
import com.tzerone.tzmarker.domain.OverlayStateHolder
import com.tzerone.tzmarker.domain.OverlayUiState
import com.tzerone.tzmarker.util.PermissionHelper
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.hypot
import kotlin.math.max

@Singleton
class OverlayManager @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val stateHolder: OverlayStateHolder,
) {
    private val windowManager = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private var drawingView: DrawingView? = null
    private var drawingParams: WindowManager.LayoutParams? = null

    private var bubbleView: BubbleView? = null
    private var bubbleParams: WindowManager.LayoutParams? = null

    private var toolbarView: ToolbarView? = null
    private var toolbarParams: WindowManager.LayoutParams? = null

    private var dismissTargetView: DismissTargetView? = null
    private var dismissTargetParams: WindowManager.LayoutParams? = null
    private var hoveringDismissTarget = false

    private var textPromptView: TextLabelOverlayView? = null

    private var isShown = false
    private var lastSettings: UserSettings = UserSettings()
    private var lastState: OverlayUiState = OverlayUiState()
    private var bubbleSnapToRight = true
    private var savedBubbleX: Int? = null
    private var savedBubbleY: Int? = null
    private var isBubbleDragging = false
    private var lastLocaleKey: String? = null
    private var onStopRequestedCallback: (() -> Unit)? = null

    fun setOnStopRequestedListener(listener: (() -> Unit)?) {
        onStopRequestedCallback = listener
    }

    fun show(settings: UserSettings, state: OverlayUiState): Boolean {
        if (!PermissionHelper.hasOverlayPermission(appContext)) {
            hide()
            return false
        }
        lastSettings = settings
        lastState = state

        val localizedContext = LocaleHelper.wrapContext(appContext, settings.language)
        val localeKey = settings.language.name
        if (isShown && lastLocaleKey != localeKey) {
            hide()
        }
        lastLocaleKey = localeKey

        if (!isShown) {
            createAndAttachDrawingView(localizedContext)
            createAndAttachBubbleView(localizedContext)
            isShown = true
        }
        sync(settings, state)
        return true
    }

    fun sync(settings: UserSettings, state: OverlayUiState) {
        lastSettings = settings
        lastState = state
        if (!isShown) return

        if (!PermissionHelper.hasOverlayPermission(appContext)) {
            hide()
            stateHolder.onServiceStopped(permissionRevoked = true)
            return
        }

        val localizedContext = LocaleHelper.wrapContext(appContext, settings.language)
        if (lastLocaleKey != settings.language.name) {
            lastLocaleKey = settings.language.name
            savedBubbleX = bubbleParams?.x
            savedBubbleY = bubbleParams?.y
            hideInternal(clearSavedPosition = false)
            show(settings, state)
            return
        }

        val isDark = resolveIsDark(settings)

        // 1. Update DrawingView touchability & state
        drawingView?.let { dv ->
            dv.updateState(
                newState = state,
                stylusOnly = settings.stylusOnly,
            )
            drawingParams?.let { lp ->
                val wantNotTouchable = state.mode != OverlayMode.DRAW
                val hasNotTouchable = (lp.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE) != 0
                if (wantNotTouchable != hasNotTouchable) {
                    lp.flags = if (wantNotTouchable) {
                        lp.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                    } else {
                        lp.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
                    }
                    safeUpdateLayout(dv, lp)
                }
            }
        }

        // 2. Update BubbleView visibility & appearance
        if (settings.bubbleEnabled) {
            if (bubbleView == null) {
                createAndAttachBubbleView(localizedContext)
            }
            bubbleView?.let { bv ->
                bv.visibility = View.VISIBLE
                bv.updateVisuals(
                    mode = state.mode,
                    bubbleSizeDp = settings.bubbleSizeDp,
                    bubbleOpacity = settings.bubbleOpacity,
                    isDark = isDark,
                        iconPreset = settings.bubbleIconPreset,
                    customImagePath = settings.customBubbleImagePath,
                )
                bubbleParams?.let { lp ->
                    val side = bv.getWindowSizePx()
                    if (lp.width != side || lp.height != side) {
                        lp.width = side
                        lp.height = side
                        clampBubblePosition(lp)
                        safeUpdateLayout(bv, lp)
                        repositionToolbarNextToBubble()
                    }
                }
            }
        } else {
            bubbleView?.visibility = View.GONE
        }

        // 3. Update ToolbarView visibility & dynamic positioning next to bubble
        if (state.toolbarExpanded && settings.bubbleEnabled) {
            val newlyCreated = if (toolbarView == null) {
                createAndAttachToolbarView(localizedContext, settings, state, isDark)
                true
            } else {
                false
            }
            toolbarView?.let { tv ->
                tv.visibility = View.VISIBLE
                val gridChanged = if (newlyCreated) {
                    false
                } else {
                    tv.updateState(
                        state = state,
                        isDark = isDark,
                        toolbarSize = settings.toolbarSize,
                                confirmBeforeClear = settings.confirmBeforeClear,
                    )
                }
                toolbarParams?.let { lp ->
                    val targetW = tv.getPreferredWidthPx()
                    if (newlyCreated || gridChanged || lp.width != targetW) {
                        lp.width = targetW
                        positionToolbarNextToBubble(tv, lp)
                        safeUpdateLayout(tv, lp)
                    }
                }
            }
        } else {
            removeToolbarView()
        }

        // 4. Text label focusable prompt overlay
        if (state.pendingTextPosition != null && state.mode == OverlayMode.DRAW) {
            if (textPromptView == null) {
                showTextPromptView(localizedContext, isDark)
            }
        } else {
            removeTextPromptView()
        }
    }

    fun onConfigurationChanged() {
        if (!isShown) return
        isBubbleDragging = false
        toolbarView?.alpha = 1.0f
        removeDismissTargetView()
        bubbleParams?.let { lp ->
            snapBubbleToEdgeImmediate(lp)
            bubbleView?.let { safeUpdateLayout(it, lp) }
        }
        repositionToolbarNextToBubble()
    }

    fun hide() {
        hideInternal(clearSavedPosition = true)
    }

    private fun hideInternal(clearSavedPosition: Boolean) {
        isShown = false
        isBubbleDragging = false
        hoveringDismissTarget = false
        if (clearSavedPosition) {
            savedBubbleX = null
            savedBubbleY = null
        }
        removeTextPromptView()
        removeToolbarView()
        removeDismissTargetView()
        bubbleView?.let { safeRemoveView(it) }
        bubbleView = null
        bubbleParams = null

        drawingView?.let {
            it.release()
            safeRemoveView(it)
        }
        drawingView = null
        drawingParams = null
    }

    private fun createAndAttachDrawingView(context: Context) {
        val view = DrawingView(
            context = context,
            onCommitMark = { mark -> stateHolder.addMark(mark) },
            onSelectMark = { id -> stateHolder.selectMark(id) },
            onPreviewMarkEdit = { mark -> stateHolder.updateMarkPreview(mark) },
            onCommitMarkEdit = { mark, snapshot -> stateHolder.commitMarkEdit(mark, snapshot) },
            onDeleteMark = { id -> stateHolder.deleteMark(id) },
            onRequestTextLabel = { pt -> stateHolder.requestTextLabelAt(pt) },
        )
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        if (safeAddView(view, params)) {
            drawingView = view
            drawingParams = params
        }
    }

    private fun createAndAttachBubbleView(context: Context) {
        val view = BubbleView(
            context = context,
            onTap = { stateHolder.onBubbleTap() },
            onLongPress = { stateHolder.onBubbleLongPress() },
            onDragStarted = {
                isBubbleDragging = true
            },
            onDragMoved = { dx, dy, rawX, rawY ->
                val lp = bubbleParams ?: return@BubbleView
                val bv = bubbleView ?: return@BubbleView
                lp.x += dx
                lp.y += dy
                clampBubblePosition(lp, allowBottomDismissZone = true)
                safeUpdateLayout(bv, lp)

                val (_, screenH) = screenSizePx()
                val (_, insetBottom) = safeVerticalInsetsPx()
                val enterThresholdY = screenH - insetBottom - OverlayStyle.dpToPx(appContext, 210f)
                val exitThresholdY = enterThresholdY - OverlayStyle.dpToPx(appContext, 24f)

                if (dismissTargetView == null && rawY >= enterThresholdY) {
                    showDismissTargetView(context, resolveIsDark(lastSettings))
                } else if (dismissTargetView != null && rawY < exitThresholdY) {
                    removeDismissTargetView()
                    toolbarView?.alpha = 1.0f
                }

                if (dismissTargetView != null) {
                    updateDismissHoverState(rawX, rawY)
                }
                repositionToolbarNextToBubble()
            },
            onDragFinished = { rawX, rawY ->
                isBubbleDragging = false
                toolbarView?.alpha = 1.0f
                val targetActive = dismissTargetView != null
                val shouldStop = targetActive && (isWithinDismissTarget(rawX, rawY) || hoveringDismissTarget)
                removeDismissTargetView()
                if (shouldStop) {
                    onStopRequestedCallback?.invoke()
                } else {
                    val lp = bubbleParams ?: return@BubbleView
                    val bv = bubbleView ?: return@BubbleView
                    clampBubblePosition(lp, allowBottomDismissZone = false)
                    val (screenW, _) = screenSizePx()
                    val margin = OverlayStyle.dpToPxInt(context, 8f)
                    val maxRightX = max(margin, screenW - lp.width - margin)
                    val centerX = lp.x + lp.width / 2
                    bubbleSnapToRight = centerX >= screenW / 2
                    val targetX = if (bubbleSnapToRight) maxRightX else margin
                    BubbleView.animateSnap(
                        startX = lp.x,
                        endX = targetX,
                        onStep = { stepX ->
                            if (bubbleView != null && bubbleParams != null) {
                                lp.x = stepX
                                savedBubbleX = lp.x
                                savedBubbleY = lp.y
                                safeUpdateLayout(bv, lp)
                                repositionToolbarNextToBubble()
                            }
                        },
                        onEnd = {
                            repositionToolbarNextToBubble()
                        },
                    )
                }
            },
        )
        val side = view.getWindowSizePx()
        val (screenW, screenH) = screenSizePx()
        val margin = OverlayStyle.dpToPxInt(context, 8f)
        val defaultX = if (bubbleSnapToRight) max(margin, screenW - side - margin) else margin
        val defaultY = (screenH * 0.35f).toInt()

        val params = WindowManager.LayoutParams(
            side,
            side,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = savedBubbleX ?: defaultX
            y = savedBubbleY ?: defaultY
            clampBubblePosition(this, allowBottomDismissZone = false)
        }
        if (safeAddView(view, params)) {
            bubbleView = view
            bubbleParams = params
        }
    }

    private fun createAndAttachToolbarView(
        context: Context,
        settings: UserSettings,
        state: OverlayUiState,
        isDark: Boolean,
    ) {
        val view = ToolbarView(
            context = context,
            onSelectTool = { tool -> stateHolder.selectTool(tool) },
            onToggleShapeFill = { stateHolder.toggleShapeFilled() },
            onSelectColor = { color -> stateHolder.selectColor(color) },
            onChangeBrushSize = { sizeDp -> stateHolder.setBrushSizeDp(sizeDp) },
            onToggleAutoFade = { enabled -> stateHolder.setAutoFadeEnabled(enabled) },
            onUndo = { stateHolder.undo() },
            onRedo = { stateHolder.redo() },
            onClear = { stateHolder.clearAll() },
            onDeleteSelected = { stateHolder.deleteSelectedMark() },
            onLayoutSizeChanged = {
                repositionToolbarNextToBubble()
            },
        )
        // Sync state BEFORE measuring & positioning so the popup opens at its exact compact size on frame 1
        view.updateState(
            state = state,
            isDark = isDark,
            toolbarSize = settings.toolbarSize,
            confirmBeforeClear = settings.confirmBeforeClear,
        )
        val widthPx = view.getPreferredWidthPx()
        val params = WindowManager.LayoutParams(
            widthPx,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }
        positionToolbarNextToBubble(view, params)
        if (safeAddView(view, params)) {
            toolbarView = view
            toolbarParams = params
        }
    }

    private fun repositionToolbarNextToBubble() {
        val tv = toolbarView ?: return
        val lp = toolbarParams ?: return
        lp.width = tv.getPreferredWidthPx()
        positionToolbarNextToBubble(tv, lp)
        safeUpdateLayout(tv, lp)
    }

    /**
     * Dynamically anchors the popup toolbar immediately adjacent to the floating bubble:
     * horizontally next to the bubble when space permits, otherwise neatly above or below it,
     * never leaving the visible safe screen bounds.
     */
    private fun positionToolbarNextToBubble(tv: ToolbarView, lp: WindowManager.LayoutParams) {
        val (screenW, screenH) = screenSizePx()
        val (insetTop, insetBottom) = safeVerticalInsetsPx()
        val margin = OverlayStyle.dpToPxInt(appContext, 8f)
        val gap = OverlayStyle.dpToPxInt(appContext, 6f)
        val safeTop = insetTop + OverlayStyle.dpToPxInt(appContext, 8f)
        val safeBottom = insetBottom + OverlayStyle.dpToPxInt(appContext, 8f)

        val tbW = lp.width.coerceAtLeast(OverlayStyle.dpToPxInt(appContext, 68f))
        val wSpec = View.MeasureSpec.makeMeasureSpec(tbW, View.MeasureSpec.EXACTLY)
        val maxAvailableH = max(OverlayStyle.dpToPxInt(appContext, 120f), screenH - safeTop - safeBottom)
        val hSpec = View.MeasureSpec.makeMeasureSpec(maxAvailableH, View.MeasureSpec.AT_MOST)
        tv.measure(wSpec, hSpec)
        val tbH = tv.measuredHeight.coerceIn(
            OverlayStyle.dpToPxInt(appContext, 96f),
            maxAvailableH,
        )

        val bLp = bubbleParams
        if (bLp == null) {
            lp.x = ((screenW - tbW) / 2).coerceIn(margin, max(margin, screenW - tbW - margin))
            lp.y = safeTop
            return
        }

        val bubbleCenterX = bLp.x + bLp.width / 2
        val bubbleCenterY = bLp.y + bLp.height / 2
        val onRightHalf = bubbleCenterX >= screenW / 2

        val spaceLeft = bLp.x - gap - margin
        val spaceRight = screenW - (bLp.x + bLp.width + gap + margin)

        if (onRightHalf && spaceLeft >= tbW) {
            lp.x = bLp.x - tbW - gap
            lp.y = (bubbleCenterY - tbH / 2).coerceIn(safeTop, max(safeTop, screenH - tbH - safeBottom))
        } else if (!onRightHalf && spaceRight >= tbW) {
            lp.x = bLp.x + bLp.width + gap
            lp.y = (bubbleCenterY - tbH / 2).coerceIn(safeTop, max(safeTop, screenH - tbH - safeBottom))
        } else if (spaceLeft >= tbW) {
            lp.x = bLp.x - tbW - gap
            lp.y = (bubbleCenterY - tbH / 2).coerceIn(safeTop, max(safeTop, screenH - tbH - safeBottom))
        } else if (spaceRight >= tbW) {
            lp.x = bLp.x + bLp.width + gap
            lp.y = (bubbleCenterY - tbH / 2).coerceIn(safeTop, max(safeTop, screenH - tbH - safeBottom))
        } else {
            // Stack immediately below or above the bubble, aligned to the bubble's side
            val alignedX = if (onRightHalf) bLp.x + bLp.width - tbW else bLp.x
            lp.x = alignedX.coerceIn(margin, max(margin, screenW - tbW - margin))
            val fitsBelow = bLp.y + bLp.height + gap + tbH <= screenH - safeBottom
            val fitsAbove = bLp.y - gap - tbH >= safeTop
            lp.y = when {
                fitsBelow -> bLp.y + bLp.height + gap
                fitsAbove -> bLp.y - gap - tbH
                else -> (screenH - tbH - safeBottom).coerceAtLeast(safeTop)
            }
        }
    }

    private fun showDismissTargetView(context: Context, isDark: Boolean) {
        if (dismissTargetView != null) {
            dismissTargetView?.setTheme(isDark)
            return
        }
        val (_, insetBottom) = safeVerticalInsetsPx()
        val view = DismissTargetView(context).apply {
            setTheme(isDark)
            alpha = 0f
        }
        val heightPx = view.getPreferredHeightPx(insetBottom)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            heightPx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.START
            x = 0
            y = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        if (safeAddView(view, params)) {
            dismissTargetView = view
            dismissTargetParams = params
            hoveringDismissTarget = false
            view.animate().alpha(1f).setDuration(140L).start()
        }
    }

    private fun updateDismissHoverState(rawX: Float, rawY: Float) {
        val hovering = isWithinDismissTarget(rawX, rawY)
        if (hovering != hoveringDismissTarget) {
            hoveringDismissTarget = hovering
            dismissTargetView?.setDropHovered(hovering)
            toolbarView?.alpha = if (hovering) 0.25f else 1.0f
        }
    }

    private fun isWithinDismissTarget(rawX: Float, rawY: Float): Boolean {
        val dv = dismissTargetView ?: return false
        val (screenW, screenH) = screenSizePx()
        val targetCenterX = screenW * 0.5f
        val targetCenterY = screenH - dv.getCircleCenterOffsetFromBottomPx()
        val hitRadius = OverlayStyle.dpToPx(appContext, 72f)
        return hypot(rawX - targetCenterX, rawY - targetCenterY) <= hitRadius
    }

    private fun removeDismissTargetView() {
        hoveringDismissTarget = false
        dismissTargetView?.let {
            it.animate().cancel()
            safeRemoveView(it)
        }
        dismissTargetView = null
        dismissTargetParams = null
    }

    private fun showTextPromptView(context: Context, isDark: Boolean) {
        val view = TextLabelOverlayView(
            context = context,
            isDark = isDark,
            onPlaceText = { text ->
                stateHolder.placeTextLabel(text, SystemClock.uptimeMillis())
            },
            onCancel = {
                stateHolder.cancelTextLabel()
            },
        )
        val (screenW, _) = screenSizePx()
        val widthPx = minOf(OverlayStyle.dpToPxInt(context, 320f), (screenW * 0.9f).toInt())
        val params = WindowManager.LayoutParams(
            widthPx,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_DIM_BEHIND,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.CENTER
            dimAmount = 0.25f
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
        }
        if (safeAddView(view, params)) {
            textPromptView = view
            view.focusAndShowKeyboard()
        }
    }

    private fun removeToolbarView() {
        toolbarView?.let { safeRemoveView(it) }
        toolbarView = null
        toolbarParams = null
    }

    private fun removeTextPromptView() {
        textPromptView?.let { safeRemoveView(it) }
        textPromptView = null
    }

    private fun clampBubblePosition(
        lp: WindowManager.LayoutParams,
        allowBottomDismissZone: Boolean = isBubbleDragging,
    ) {
        val (screenW, screenH) = screenSizePx()
        val (insetTop, insetBottom) = safeVerticalInsetsPx()
        val margin = OverlayStyle.dpToPxInt(appContext, 4f)
        val minY = insetTop + margin
        val bottomPad = if (allowBottomDismissZone) margin else insetBottom + margin
        val maxY = max(minY, screenH - lp.height - bottomPad)
        lp.x = lp.x.coerceIn(margin, max(margin, screenW - lp.width - margin))
        lp.y = lp.y.coerceIn(minY, maxY)
    }

    private fun snapBubbleToEdgeImmediate(lp: WindowManager.LayoutParams) {
        val (screenW, _) = screenSizePx()
        val margin = OverlayStyle.dpToPxInt(appContext, 8f)
        lp.x = if (bubbleSnapToRight) max(margin, screenW - lp.width - margin) else margin
        clampBubblePosition(lp, allowBottomDismissZone = false)
    }

    private fun safeVerticalInsetsPx(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val insets = windowManager.currentWindowMetrics.windowInsets.getInsetsIgnoringVisibility(
                WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout(),
            )
            insets.top to insets.bottom
        } else {
            OverlayStyle.dpToPxInt(appContext, 28f) to OverlayStyle.dpToPxInt(appContext, 36f)
        }
    }

    private fun screenSizePx(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            val pt = Point()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealSize(pt)
            pt.x to pt.y
        }
    }

    private fun resolveIsDark(settings: UserSettings): Boolean {
        return when (settings.themeMode) {
            AppThemeMode.LIGHT -> false
            AppThemeMode.DARK -> true
            AppThemeMode.SYSTEM -> {
                val nightMask = appContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                nightMask == Configuration.UI_MODE_NIGHT_YES
            }
        }
    }

    private fun safeAddView(view: View, params: WindowManager.LayoutParams): Boolean {
        return try {
            windowManager.addView(view, params)
            true
        } catch (_: SecurityException) {
            stateHolder.onServiceStopped(permissionRevoked = true)
            false
        } catch (_: WindowManager.BadTokenException) {
            false
        } catch (_: IllegalStateException) {
            false
        }
    }

    private fun safeUpdateLayout(view: View, params: WindowManager.LayoutParams) {
        if (!view.isAttachedToWindow) return
        try {
            windowManager.updateViewLayout(view, params)
        } catch (_: SecurityException) {
            hide()
            stateHolder.onServiceStopped(permissionRevoked = true)
        } catch (_: IllegalArgumentException) {
            // View not attached
        }
    }

    private fun safeRemoveView(view: View) {
        try {
            if (view.isAttachedToWindow) {
                windowManager.removeViewImmediate(view)
            }
        } catch (_: IllegalArgumentException) {
            // Already removed
        }
    }
}
