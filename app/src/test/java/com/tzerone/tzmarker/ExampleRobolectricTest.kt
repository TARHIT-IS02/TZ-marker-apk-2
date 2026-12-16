package com.tzerone.tzmarker

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.tzerone.tzmarker.data.AppLanguage
import com.tzerone.tzmarker.data.LocaleHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("TZ Marker", appName)
    }

    @Test
    fun `bangla locale resolves localized strings and wrapActivityContext preserves Activity identity`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java)
        val activity = controller.get()
        val bnWrapped = LocaleHelper.wrapActivityContext(activity, AppLanguage.BANGLA)
        assertEquals("হোম", bnWrapped.getString(R.string.tab_home))
        assertEquals("মার্কার শুরু করুন", bnWrapped.getString(R.string.home_start_marker))

        var unwrapped: Context? = bnWrapped
        while (unwrapped is ContextWrapper && unwrapped !is Activity) {
            unwrapped = unwrapped.baseContext
        }
        assertSame(activity, unwrapped)

        val sysWrapped = LocaleHelper.wrapActivityContext(activity, AppLanguage.SYSTEM)
        assertEquals("TZ Marker", sysWrapped.getString(R.string.app_name))
    }

    @Test
    fun `manifest does not declare unnecessary internet microphone or storage permissions`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS,
        )
        val perms = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertFalse(perms.contains(android.Manifest.permission.INTERNET))
        assertFalse(perms.contains(android.Manifest.permission.RECORD_AUDIO))
        assertFalse(perms.contains(android.Manifest.permission.READ_EXTERNAL_STORAGE))
        assertFalse(perms.contains(android.Manifest.permission.WRITE_EXTERNAL_STORAGE))
    }

    @Test
    fun `toolbar popup has no header, shows 8-tool default lineup, and collapses to single row for 4 or fewer tools`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val toolbar = com.tzerone.tzmarker.overlay.ToolbarView(
            context = context,
            onSelectTool = {},
            onToggleShapeFill = {},
            onSelectColor = {},
            onChangeBrushSize = {},
            onToggleAutoFade = {},
            onUndo = {},
            onRedo = {},
            onClear = {},
            onDeleteSelected = {},
            onLayoutSizeChanged = {},
        )

        fun collectDescriptions(grid: android.widget.LinearLayout): List<String> {
            return (0 until grid.childCount).flatMap { r ->
                val row = grid.getChildAt(r) as android.widget.LinearLayout
                (0 until row.childCount).mapNotNull { c -> row.getChildAt(c).contentDescription?.toString() }
            }
        }

        // Default 8-tile state -> 2 rows x 4 cols in exact order:
        // Row 1: Pen, Shapes, Number, Move
        // Row 2: Color, Size, Auto-fade, Clear
        toolbar.updateState(
            state = com.tzerone.tzmarker.domain.OverlayUiState(serviceRunning = true, toolbarExpanded = true),
            isDark = true,
            toolbarSize = com.tzerone.tzmarker.data.ToolbarSize.MEDIUM,
            confirmBeforeClear = false,
        )
        val defaultGrid = toolbar.getChildAt(0) as android.widget.LinearLayout
        assertEquals(2, defaultGrid.childCount)
        assertEquals(4, (defaultGrid.getChildAt(0) as android.widget.LinearLayout).childCount)
        assertEquals(4, (defaultGrid.getChildAt(1) as android.widget.LinearLayout).childCount)

        val defaultDescriptions = collectDescriptions(defaultGrid)
        assertEquals(
            listOf(
                context.getString(R.string.tool_pen),
                context.getString(R.string.tool_shapes),
                context.getString(R.string.more_number_marker),
                context.getString(R.string.tool_move),
                context.getString(R.string.tool_color),
                context.getString(R.string.tool_size),
                context.getString(R.string.more_auto_fade),
                context.getString(R.string.tool_clear),
            ),
            defaultDescriptions,
        )

        val widthPx = toolbar.getPreferredWidthPx()
        val maxScreenH = 2400
        toolbar.measure(
            android.view.View.MeasureSpec.makeMeasureSpec(widthPx, android.view.View.MeasureSpec.EXACTLY),
            android.view.View.MeasureSpec.makeMeasureSpec(maxScreenH, android.view.View.MeasureSpec.AT_MOST),
        )
        assertTrue(
            "Expected compact toolbar height (< 350px), got ${toolbar.measuredHeight}",
            toolbar.measuredHeight in 80..350,
        )

        // Disabling 4 tools leaves 4 tiles -> renders in 1 single row
        toolbar.updateState(
            state = com.tzerone.tzmarker.domain.OverlayUiState(
                serviceRunning = true,
                toolbarExpanded = true,
                toolNumberEnabled = false,
                toolMoveEnabled = false,
                toolAutoFadeEnabled = false,
                toolClearEnabled = false,
            ),
            isDark = true,
            toolbarSize = com.tzerone.tzmarker.data.ToolbarSize.MEDIUM,
            confirmBeforeClear = false,
        )
        val singleRowGrid = toolbar.getChildAt(0) as android.widget.LinearLayout
        assertEquals(1, singleRowGrid.childCount)
        assertEquals(4, (singleRowGrid.getChildAt(0) as android.widget.LinearLayout).childCount)
        val singleRowDescriptions = collectDescriptions(singleRowGrid)
        assertEquals(4, singleRowDescriptions.size)
        assertFalse(singleRowDescriptions.contains(context.getString(R.string.tool_move)))
    }

    @Test
    fun `onboarding completes directly to home, language switching to Bangla and back is crash-free, and tabs switch cleanly`() {
        // First launch starts at onboarding; complete via Skip
        if (composeRule.onAllNodesWithTag("onboarding_skip_button").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("onboarding_skip_button").performClick()
        }
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("start_marker_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("start_marker_button").assertIsDisplayed()

        // Navigate across tabs cleanly: Home -> Settings -> Help -> Settings
        composeRule.onNodeWithTag("nav_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tool_toggle_move").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("tool_toggle_move").performClick()

        // Switch language to Bangla and open bottom sheet + navigate to Help & Home without crash
        composeRule.onNodeWithTag("language_segment_1").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("nav_tab_1").fetchSemanticsNodes()
                .firstOrNull()?.config?.getOrNull(SemanticsProperties.Text)
                ?.any { it.text == "সেটিংস" } == true
        }
        val tab1Node = composeRule.onNodeWithTag("nav_tab_1").fetchSemanticsNode()
        assertTrue(
            "Expected nav_tab_1 to have non-empty bounds, was ${tab1Node.boundsInRoot}",
            tab1Node.boundsInRoot.width > 0f && tab1Node.boundsInRoot.height > 0f,
        )
        composeRule.onNodeWithText("সেটিংস").assertIsDisplayed()

        // Open color sheet in Bangla and pick a swatch
        composeRule.onNodeWithTag("settings_color_row").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("color_preset_0").performClick()
        composeRule.waitForIdle()

        // Switch to Help tab in Bangla
        composeRule.onNodeWithTag("nav_tab_2").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("সহায়তা").assertIsDisplayed()

        // Switch to Home tab in Bangla
        composeRule.onNodeWithTag("nav_tab_0").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("start_marker_button").assertIsDisplayed()

        // Back to Settings and switch to English, then System
        composeRule.onNodeWithTag("nav_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("language_segment_0").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("nav_tab_1").fetchSemanticsNodes()
                .firstOrNull()?.config?.getOrNull(SemanticsProperties.Text)
                ?.any { it.text == "Settings" } == true
        }
        composeRule.onNodeWithText("Settings").assertIsDisplayed()

        composeRule.onNodeWithTag("language_segment_2").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Open Credits dialog from Settings -> About and verify it displays and closes cleanly
        composeRule.onNodeWithTag("settings_credits_row").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("credits_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Tzerone - Tarhit", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("credits_close_button").performClick()
        composeRule.waitForIdle()

        // Wait briefly for IO commit then verify startup snapshot keeps onboardingCompleted = true
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.activity.settingsRepository.getStartupSnapshot().onboardingCompleted
        }
        assertTrue(composeRule.activity.settingsRepository.getStartupSnapshot().onboardingCompleted)
    }
}
