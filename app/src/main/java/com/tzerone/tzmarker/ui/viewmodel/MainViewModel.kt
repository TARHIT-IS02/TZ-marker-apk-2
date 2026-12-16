package com.tzerone.tzmarker.ui.viewmodel

import android.app.UiModeManager
import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tzerone.tzmarker.R
import com.tzerone.tzmarker.data.AppIconManager
import com.tzerone.tzmarker.data.AppIconPreset
import com.tzerone.tzmarker.data.AppLanguage
import com.tzerone.tzmarker.data.AppThemeMode
import com.tzerone.tzmarker.data.BubbleIconPreset
import com.tzerone.tzmarker.data.DefaultToolPreference
import com.tzerone.tzmarker.data.LocaleHelper
import com.tzerone.tzmarker.data.SettingsRepository
import com.tzerone.tzmarker.data.ToolbarSize
import com.tzerone.tzmarker.data.UserSettings
import com.tzerone.tzmarker.domain.OverlayEvent
import com.tzerone.tzmarker.domain.OverlayStateHolder
import com.tzerone.tzmarker.domain.OverlayUiState
import com.tzerone.tzmarker.service.OverlayForegroundService
import com.tzerone.tzmarker.util.ImageCropper
import com.tzerone.tzmarker.util.PermissionHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class PermissionSnapshot(
    val overlayGranted: Boolean = false,
    val notificationGranted: Boolean = true,
    val batteryUnrestricted: Boolean = true,
)

@HiltViewModel
class MainViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val settingsRepository: SettingsRepository,
    private val stateHolder: OverlayStateHolder,
    private val appIconManager: AppIconManager,
) : ViewModel() {

    private val _onboardingCompletedImmediate = MutableStateFlow<Boolean?>(null)

    val settings: StateFlow<UserSettings> = combine(
        settingsRepository.settings,
        _onboardingCompletedImmediate,
    ) { repoSettings, immediateOnboarded ->
        if (immediateOnboarded == true && !repoSettings.onboardingCompleted) {
            repoSettings.copy(onboardingCompleted = true)
        } else {
            repoSettings
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = settingsRepository.getStartupSnapshot(),
    )

    val overlayState: StateFlow<OverlayUiState> = stateHolder.uiState

    val overlayEvents: SharedFlow<OverlayEvent> = stateHolder.events

    private val _permissions = MutableStateFlow(readPermissions())
    val permissions: StateFlow<PermissionSnapshot> = _permissions.asStateFlow()

    private val _toastMessageRes = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val toastMessageRes: SharedFlow<Int> = _toastMessageRes.asSharedFlow()

    fun refreshPermissions() {
        val snap = readPermissions()
        _permissions.value = snap
        if (snap.overlayGranted) {
            stateHolder.clearPermissionRevokedFlag()
        }
    }

    private fun readPermissions(): PermissionSnapshot {
        return PermissionSnapshot(
            overlayGranted = PermissionHelper.hasOverlayPermission(appContext),
            notificationGranted = PermissionHelper.hasNotificationPermission(appContext),
            batteryUnrestricted = PermissionHelper.isIgnoringBatteryOptimizations(appContext),
        )
    }

    fun startOrStopMarker() {
        val running = overlayState.value.serviceRunning
        if (running) {
            OverlayForegroundService.stop(appContext)
        } else {
            if (PermissionHelper.hasOverlayPermission(appContext)) {
                OverlayForegroundService.start(appContext)
            }
        }
    }

    fun undoClearAll() {
        stateHolder.undoClearAll()
    }

    fun completeOnboarding() {
        _onboardingCompletedImmediate.value = true
        settingsRepository.markOnboardingCompletedImmediateSync()
        viewModelScope.launch {
            withContext(NonCancellable) {
                settingsRepository.setOnboardingCompleted(true)
            }
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
            applyNightMode(mode)
        }
    }

    private fun applyNightMode(mode: AppThemeMode) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val uiModeManager = appContext.getSystemService(UiModeManager::class.java)
            val targetNight = when (mode) {
                AppThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
                AppThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
                AppThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
            }
            runCatching { uiModeManager?.setApplicationNightMode(targetNight) }
        }
    }

    fun setBubbleEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setBubbleEnabled(enabled) }
    }

    fun setDefaultColor(colorArgb: Int) {
        viewModelScope.launch {
            settingsRepository.setDefaultColor(colorArgb)
            stateHolder.selectColor(colorArgb)
        }
    }

    fun setDefaultBrushSize(sizeDp: Float) {
        viewModelScope.launch {
            settingsRepository.setDefaultBrushSize(sizeDp)
            stateHolder.setBrushSizeDp(sizeDp)
        }
    }

    fun setBubbleSize(sizeDp: Float) {
        viewModelScope.launch { settingsRepository.setBubbleSize(sizeDp) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            settingsRepository.setLanguage(language)
            LocaleHelper.applyAppLocale(appContext, language)
        }
    }

    fun setToolPenEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setToolPenEnabled(enabled) }
    }

    fun setToolShapesEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setToolShapesEnabled(enabled) }
    }

    fun setToolNumberEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setToolNumberEnabled(enabled) }
    }

    fun setToolMoveEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setToolMoveEnabled(enabled) }
    }

    fun setToolColorEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setToolColorEnabled(enabled) }
    }

    fun setToolSizeEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setToolSizeEnabled(enabled) }
    }

    fun setToolAutoFadeEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setToolAutoFadeEnabled(enabled) }
    }

    fun setToolClearEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setToolClearEnabled(enabled) }
    }

    fun setToolUndoEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setToolUndoEnabled(enabled) }
    }

    fun setToolRedoEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setToolRedoEnabled(enabled) }
    }

    fun setToolEraserEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setToolEraserEnabled(enabled) }
    }

    fun setToolHighlightEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setToolHighlightEnabled(enabled) }
    }

    fun setToolTextEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setToolTextEnabled(enabled) }
    }

    fun setToolLaserEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setToolLaserEnabled(enabled) }
    }

    fun setDefaultTool(tool: DefaultToolPreference) {
        viewModelScope.launch { settingsRepository.setDefaultTool(tool) }
    }

    fun setOpacity(opacity: Float) {
        viewModelScope.launch {
            settingsRepository.setOpacity(opacity)
            stateHolder.setOpacity(opacity)
        }
    }

    fun setAutoFadeEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAutoFadeEnabled(enabled) }
    }

    fun setAutoFadeDuration(seconds: Int) {
        viewModelScope.launch { settingsRepository.setAutoFadeDurationSec(seconds) }
    }

    fun setStylusOnly(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setStylusOnly(enabled) }
    }

    fun setConfirmBeforeClear(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setConfirmBeforeClear(enabled) }
    }

    fun setToolbarSize(size: ToolbarSize) {
        viewModelScope.launch { settingsRepository.setToolbarSize(size) }
    }

    fun setBubbleOpacity(opacity: Float) {
        viewModelScope.launch { settingsRepository.setBubbleOpacity(opacity) }
    }

    fun setBubbleIconPreset(preset: BubbleIconPreset) {
        viewModelScope.launch { settingsRepository.setBubbleIconPreset(preset) }
    }

    fun setCustomBubblePhoto(uri: Uri) {
        viewModelScope.launch {
            val savedPath = ImageCropper.saveCircularBubbleBitmap(appContext, uri)
            if (savedPath != null) {
                settingsRepository.setCustomBubbleImagePath(savedPath)
            } else {
                _toastMessageRes.tryEmit(R.string.error_image_load)
            }
        }
    }

    fun setAppIconPreset(preset: AppIconPreset) {
        viewModelScope.launch {
            settingsRepository.setAppIconPreset(preset)
            withContext(Dispatchers.IO) {
                appIconManager.applyAppIcon(preset)
            }
            _toastMessageRes.tryEmit(R.string.app_icon_updated_note)
        }
    }

    fun resetToDefaults() {
        viewModelScope.launch {
            settingsRepository.resetToDefaults()
            stateHolder.resetToDefaults()
            applyNightMode(AppThemeMode.LIGHT)
            LocaleHelper.applyAppLocale(appContext, AppLanguage.SYSTEM)
            withContext(Dispatchers.IO) {
                if (appIconManager.getCurrentPreset() != AppIconPreset.COBALT) {
                    appIconManager.applyAppIcon(AppIconPreset.COBALT)
                }
            }
            _toastMessageRes.tryEmit(R.string.settings_reset_done)
        }
    }
}
