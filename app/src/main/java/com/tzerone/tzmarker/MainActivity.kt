package com.tzerone.tzmarker

import android.Manifest
import android.content.Context
import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.tzerone.tzmarker.data.AppThemeMode
import com.tzerone.tzmarker.data.LocaleHelper
import com.tzerone.tzmarker.data.SettingsRepository
import com.tzerone.tzmarker.domain.OverlayEvent
import com.tzerone.tzmarker.ui.components.AppTopBar
import com.tzerone.tzmarker.ui.components.StudioIcons
import com.tzerone.tzmarker.ui.screens.HelpScreen
import com.tzerone.tzmarker.ui.screens.HomeScreen
import com.tzerone.tzmarker.ui.screens.OnboardingScreen
import com.tzerone.tzmarker.ui.screens.SettingsScreen
import com.tzerone.tzmarker.ui.theme.KineColors
import com.tzerone.tzmarker.ui.theme.StudioTheme
import com.tzerone.tzmarker.ui.theme.TzMarkerTheme
import com.tzerone.tzmarker.ui.viewmodel.MainViewModel
import com.tzerone.tzmarker.util.PermissionHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

private enum class AppTab {
    HOME,
    SETTINGS,
    HELP,
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    private var overlayWatchJob: Job? = null

    override fun attachBaseContext(newBase: Context) {
        val lang = LocaleHelper.getSavedLanguageSync(newBase)
        super.attachBaseContext(LocaleHelper.wrapContext(newBase, lang))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashScreenView ->
                splashScreenView.remove()
            }
        }

        // Apply initial window background immediately from synchronous snapshot to eliminate launch flashes
        val startup = settingsRepository.getStartupSnapshot()
        val nightMask = resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
        val systemDarkInitial = nightMask == android.content.res.Configuration.UI_MODE_NIGHT_YES
        val initialDark = when (startup.themeMode) {
            AppThemeMode.LIGHT -> false
            AppThemeMode.DARK -> true
            AppThemeMode.SYSTEM -> systemDarkInitial
        }
        window.setBackgroundDrawable(
            ColorDrawable(
                if (initialDark) KineColors.DarkBackground.toArgb() else KineColors.LightBackground.toArgb(),
            ),
        )
        applySystemBarAppearance(initialDark)

        setContent {
            val viewModel: MainViewModel = hiltViewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val overlayState by viewModel.overlayState.collectAsStateWithLifecycle()
            val permissions by viewModel.permissions.collectAsStateWithLifecycle()

            val systemDark = isSystemInDarkTheme()
            val isDark = when (settings.themeMode) {
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
                AppThemeMode.SYSTEM -> systemDark
            }

            // Keep window background and system bar icon contrast synced to active theme without startup config churn
            LaunchedEffect(isDark) {
                window.setBackgroundDrawable(
                    ColorDrawable(
                        if (isDark) KineColors.DarkBackground.toArgb() else KineColors.LightBackground.toArgb(),
                    ),
                )
                applySystemBarAppearance(isDark)
            }

            // Preserve Activity identity & Theme.TzMarker while reactively swapping resources for selected language
            val currentActivityConfig = LocalConfiguration.current
            val localizedContext = remember(settings.language, currentActivityConfig) {
                LocaleHelper.wrapActivityContext(this@MainActivity, settings.language)
            }
            val localizedConfig = localizedContext.resources.configuration
            val isBangla = LocaleHelper.isBanglaActive(localizedContext, settings.language)

            // Refresh permissions whenever MainActivity resumes
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        overlayWatchJob?.cancel()
                        viewModel.refreshPermissions()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            // Request POST_NOTIFICATIONS when starting overlay on Android 13+
            var pendingStartAfterNotif by remember { mutableStateOf(false) }
            val notifPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
                onResult = {
                    viewModel.refreshPermissions()
                    if (pendingStartAfterNotif) {
                        pendingStartAfterNotif = false
                        viewModel.startOrStopMarker()
                    }
                },
            )

            val launchOverlaySettingsAndAutoReturn: () -> Unit = {
                startOverlayGrantWatcher()
                startActivitySafely(PermissionHelper.createOverlaySettingsIntent(this))
            }

            val launchNotificationFix: () -> Unit = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
                ) {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    startActivitySafely(PermissionHelper.createNotificationSettingsIntent(this))
                }
            }

            val snackbarHostState = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedConfig,
            ) {
                val clearedText = stringResource(R.string.snackbar_cleared)
                val undoText = stringResource(R.string.snackbar_undo)

                LaunchedEffect(clearedText, undoText) {
                    var dismissTimerJob: Job? = null
                    viewModel.overlayEvents.collect { event ->
                        if (event is OverlayEvent.ShowClearSnackbar) {
                            dismissTimerJob?.cancel()
                            snackbarHostState.currentSnackbarData?.dismiss()
                            scope.launch {
                                val shownJob = launch {
                                    val result = snackbarHostState.showSnackbar(
                                        message = clearedText,
                                        actionLabel = undoText,
                                        duration = SnackbarDuration.Indefinite,
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        viewModel.undoClearAll()
                                    }
                                }
                                dismissTimerJob = launch {
                                    delay(5000L)
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    shownJob.cancel()
                                }
                            }
                        }
                    }
                }

                LaunchedEffect(localizedContext) {
                    viewModel.toastMessageRes.collect { resId ->
                        snackbarHostState.showSnackbar(
                            message = localizedContext.getString(resId),
                            duration = SnackbarDuration.Short,
                        )
                    }
                }

                TzMarkerTheme(darkTheme = isDark, useBanglaFont = isBangla) {
                    if (!settings.onboardingCompleted) {
                        OnboardingScreen(
                            overlayPermissionGranted = permissions.overlayGranted,
                            onRequestOverlayPermission = launchOverlaySettingsAndAutoReturn,
                            onCompleteOnboarding = { viewModel.completeOnboarding() },
                        )
                    } else {
                        MainScaffold(
                            settings = settings,
                            overlayState = overlayState,
                            permissions = permissions,
                            snackbarHostState = snackbarHostState,
                            onStartOrStopMarker = {
                                if (!overlayState.serviceRunning &&
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !PermissionHelper.hasNotificationPermission(this)
                                ) {
                                    pendingStartAfterNotif = true
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.startOrStopMarker()
                                }
                            },
                            onFixOverlayPermission = launchOverlaySettingsAndAutoReturn,
                            onFixNotificationPermission = launchNotificationFix,
                            onFixBatteryOptimization = {
                                startActivitySafely(PermissionHelper.createBatteryOptimizationIntent(this))
                            },
                            viewModel = viewModel,
                        )
                    }
                }
            }
        }
    }

    private fun applySystemBarAppearance(isDark: Boolean) {
        val transparent = Color.Transparent.toArgb()
        enableEdgeToEdge(
            statusBarStyle = if (isDark) {
                SystemBarStyle.dark(transparent)
            } else {
                SystemBarStyle.light(transparent, transparent)
            },
            navigationBarStyle = if (isDark) {
                SystemBarStyle.dark(transparent)
            } else {
                SystemBarStyle.light(transparent, transparent)
            },
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = !isDark
        controller.isAppearanceLightNavigationBars = !isDark
    }

    private fun startActivitySafely(intent: Intent) {
        runCatching { startActivity(intent) }.onFailure {
            runCatching { startActivity(PermissionHelper.createAppDetailsIntent(this)) }
        }
    }

    private fun startOverlayGrantWatcher() {
        overlayWatchJob?.cancel()
        if (PermissionHelper.hasOverlayPermission(this)) return
        overlayWatchJob = lifecycleScope.launch {
            repeat(200) {
                delay(300L)
                if (!isActive) return@launch
                if (PermissionHelper.hasOverlayPermission(this@MainActivity)) {
                    val returnIntent = Intent(this@MainActivity, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                    startActivity(returnIntent)
                    return@launch
                }
            }
        }
    }

    override fun onDestroy() {
        overlayWatchJob?.cancel()
        super.onDestroy()
    }
}

@Composable
private fun MainScaffold(
    settings: com.tzerone.tzmarker.data.UserSettings,
    overlayState: com.tzerone.tzmarker.domain.OverlayUiState,
    permissions: com.tzerone.tzmarker.ui.viewmodel.PermissionSnapshot,
    snackbarHostState: SnackbarHostState,
    onStartOrStopMarker: () -> Unit,
    onFixOverlayPermission: () -> Unit,
    onFixNotificationPermission: () -> Unit,
    onFixBatteryOptimization: () -> Unit,
    viewModel: MainViewModel,
) {
    val palette = StudioTheme.palette
    var currentTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    val saveableStateHolder = rememberSaveableStateHolder()

    BackHandler(enabled = currentTab != AppTab.HOME) {
        currentTab = AppTab.HOME
    }

    val navItems = listOf(
        Triple(AppTab.HOME, StudioIcons.Home, R.string.tab_home),
        Triple(AppTab.SETTINGS, StudioIcons.Settings, R.string.tab_settings),
        Triple(AppTab.HELP, StudioIcons.Help, R.string.tab_help),
    )

    val navigateTab: (AppTab) -> Unit = { tab ->
        if (currentTab != tab) {
            currentTab = tab
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = palette.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(14.dp),
                        containerColor = if (palette.isDark) Color(0xFF1F2937) else Color(0xFF1A1F29),
                        contentColor = Color(0xFFF9FAFB),
                        actionColor = Color(0xFF60A5FA),
                    )
                }
            },
            topBar = {
                AppTopBar()
            },
            bottomBar = {
                if (!useRail) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.surface)
                            .windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        HorizontalDivider(thickness = 1.dp, color = palette.border)
                        NavigationBar(
                            containerColor = palette.surface,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets(0, 0, 0, 0),
                        ) {
                            navItems.forEachIndexed { idx, (tab, icon, labelRes) ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTab(tab) },
                                    modifier = Modifier.testTag("nav_tab_$idx"),
                                    icon = {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = stringResource(labelRes),
                                            modifier = Modifier.size(22.dp),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(labelRes),
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = palette.accent,
                                        selectedTextColor = palette.accent,
                                        indicatorColor = palette.accentSoft,
                                        unselectedIconColor = palette.textMuted,
                                        unselectedTextColor = palette.textMuted,
                                    ),
                                )
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = palette.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        navItems.forEachIndexed { idx, (tab, icon, labelRes) ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(tab) },
                                modifier = Modifier.testTag("nav_rail_$idx"),
                                icon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = stringResource(labelRes),
                                        modifier = Modifier.size(22.dp),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = palette.accent,
                                    selectedTextColor = palette.accent,
                                    indicatorColor = palette.accentSoft,
                                    unselectedIconColor = palette.textMuted,
                                    unselectedTextColor = palette.textMuted,
                                ),
                            )
                        }
                    }
                    VerticalDivider(thickness = 1.dp, color = palette.border)
                }

                // Smooth crossfade tab switching with state preservation (zero overlap / zero flicker)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.background),
                ) {
                    Crossfade(
                        targetState = currentTab,
                        animationSpec = tween(durationMillis = 150),
                        label = "main_tab_crossfade",
                    ) { tab ->
                        saveableStateHolder.SaveableStateProvider(key = tab) {
                            when (tab) {
                                AppTab.HOME -> HomeScreen(
                                    settings = settings,
                                    overlayState = overlayState,
                                    permissions = permissions,
                                    onStartOrStopMarker = onStartOrStopMarker,
                                    onFixOverlayPermission = onFixOverlayPermission,
                                    onSetBubbleEnabled = viewModel::setBubbleEnabled,
                                    onSelectColor = viewModel::setDefaultColor,
                                    onChangeBrushSize = viewModel::setDefaultBrushSize,
                                )

                                AppTab.SETTINGS -> SettingsScreen(
                                    settings = settings,
                                    permissions = permissions,
                                    versionName = BuildConfig.VERSION_NAME,
                                    onSetThemeMode = viewModel::setThemeMode,
                                    onSetBubbleEnabled = viewModel::setBubbleEnabled,
                                    onSetDefaultColor = viewModel::setDefaultColor,
                                    onSetDefaultBrushSize = viewModel::setDefaultBrushSize,
                                    onSetBubbleSize = viewModel::setBubbleSize,
                                    onSetLanguage = viewModel::setLanguage,
                                    onSetToolPenEnabled = viewModel::setToolPenEnabled,
                                    onSetToolShapesEnabled = viewModel::setToolShapesEnabled,
                                    onSetToolNumberEnabled = viewModel::setToolNumberEnabled,
                                    onSetToolMoveEnabled = viewModel::setToolMoveEnabled,
                                    onSetToolColorEnabled = viewModel::setToolColorEnabled,
                                    onSetToolSizeEnabled = viewModel::setToolSizeEnabled,
                                    onSetToolAutoFadeEnabled = viewModel::setToolAutoFadeEnabled,
                                    onSetToolClearEnabled = viewModel::setToolClearEnabled,
                                    onSetToolHighlightEnabled = viewModel::setToolHighlightEnabled,
                                    onSetToolEraserEnabled = viewModel::setToolEraserEnabled,
                                    onSetToolTextEnabled = viewModel::setToolTextEnabled,
                                    onSetToolLaserEnabled = viewModel::setToolLaserEnabled,
                                    onSetToolUndoEnabled = viewModel::setToolUndoEnabled,
                                    onSetToolRedoEnabled = viewModel::setToolRedoEnabled,
                                    onSetDefaultTool = viewModel::setDefaultTool,
                                    onSetOpacity = viewModel::setOpacity,
                                    onSetAutoFadeEnabled = viewModel::setAutoFadeEnabled,
                                    onSetAutoFadeDuration = viewModel::setAutoFadeDuration,
                                    onSetStylusOnly = viewModel::setStylusOnly,
                                    onSetConfirmBeforeClear = viewModel::setConfirmBeforeClear,
                                    onSetToolbarSize = viewModel::setToolbarSize,
                                    onSetBubbleOpacity = viewModel::setBubbleOpacity,
                                    onSetBubbleIconPreset = viewModel::setBubbleIconPreset,
                                    onPickCustomBubblePhoto = viewModel::setCustomBubblePhoto,
                                    onSetAppIconPreset = viewModel::setAppIconPreset,
                                    onResetDefaults = viewModel::resetToDefaults,
                                    onFixOverlayPermission = onFixOverlayPermission,
                                    onFixNotificationPermission = onFixNotificationPermission,
                                    onFixBatteryOptimization = onFixBatteryOptimization,
                                )

                                AppTab.HELP -> HelpScreen()
                            }
                        }
                    }
                }
            }
        }
    }
}
