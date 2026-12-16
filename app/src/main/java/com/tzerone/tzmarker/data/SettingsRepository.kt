package com.tzerone.tzmarker.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    @ApplicationContext private val appContext: Context? = null,
) {
    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val BUBBLE_ENABLED = booleanPreferencesKey("bubble_enabled")
        val DEFAULT_COLOR = intPreferencesKey("default_color")
        val DEFAULT_BRUSH_SIZE = floatPreferencesKey("default_brush_size")
        val BUBBLE_SIZE = floatPreferencesKey("bubble_size")
        val LANGUAGE = stringPreferencesKey("language")
        val DEFAULT_TOOL = stringPreferencesKey("default_tool")
        val OPACITY = floatPreferencesKey("opacity")
        val AUTO_FADE_ENABLED = booleanPreferencesKey("auto_fade_enabled")
        val AUTO_FADE_DURATION_SEC = intPreferencesKey("auto_fade_duration_sec")
        val STYLUS_ONLY = booleanPreferencesKey("stylus_only")
        val CONFIRM_BEFORE_CLEAR = booleanPreferencesKey("confirm_before_clear")
        val TOOLBAR_SIZE = stringPreferencesKey("toolbar_size")
        val BUBBLE_OPACITY = floatPreferencesKey("bubble_opacity")
        val BUBBLE_ICON_PRESET = stringPreferencesKey("bubble_icon_preset")
        val CUSTOM_BUBBLE_IMAGE_PATH = stringPreferencesKey("custom_bubble_image_path")
        val APP_ICON_PRESET = stringPreferencesKey("app_icon_preset")

        val TOOL_PEN_ENABLED = booleanPreferencesKey("tool_pen_enabled")
        val TOOL_SHAPES_ENABLED = booleanPreferencesKey("tool_shapes_enabled")
        val TOOL_NUMBER_ENABLED = booleanPreferencesKey("tool_number_enabled")
        val TOOL_MOVE_ENABLED = booleanPreferencesKey("tool_move_enabled")
        val TOOL_COLOR_ENABLED = booleanPreferencesKey("tool_color_enabled")
        val TOOL_SIZE_ENABLED = booleanPreferencesKey("tool_size_enabled")
        val TOOL_AUTO_FADE_ENABLED = booleanPreferencesKey("tool_auto_fade_enabled")
        val TOOL_CLEAR_ENABLED = booleanPreferencesKey("tool_clear_enabled")
        val TOOL_UNDO_ENABLED = booleanPreferencesKey("tool_undo_enabled")
        val TOOL_REDO_ENABLED = booleanPreferencesKey("tool_redo_enabled")
        val TOOL_ERASER_ENABLED = booleanPreferencesKey("tool_eraser_enabled")
        val TOOL_HIGHLIGHT_ENABLED = booleanPreferencesKey("tool_highlight_enabled")
        val TOOL_TEXT_ENABLED = booleanPreferencesKey("tool_text_enabled")
        val TOOL_LASER_ENABLED = booleanPreferencesKey("tool_laser_enabled")
    }

    private fun startupPrefs() = appContext?.getSharedPreferences(PREFS_STARTUP, Context.MODE_PRIVATE)

    fun getStartupSnapshot(): UserSettings {
        val sp = startupPrefs() ?: return UserSettings()
        return UserSettings(
            onboardingCompleted = sp.getBoolean(KEY_ONBOARDED, false),
            themeMode = enumOrDefault(sp.getString(KEY_THEME, null), AppThemeMode.LIGHT),
            language = enumOrDefault(sp.getString(KEY_LANG, null), AppLanguage.SYSTEM),
        )
    }

    val settings: Flow<UserSettings> = dataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs ->
            val onboarded = prefs[Keys.ONBOARDING_COMPLETED] ?: false
            val themeMode = enumOrDefault(prefs[Keys.THEME_MODE], AppThemeMode.LIGHT)
            val language = enumOrDefault(prefs[Keys.LANGUAGE], AppLanguage.SYSTEM)
            syncStartupSnapshotIfOutdated(onboarded, themeMode, language)
            UserSettings(
                onboardingCompleted = onboarded,
                themeMode = themeMode,
                bubbleEnabled = prefs[Keys.BUBBLE_ENABLED] ?: true,
                defaultColorArgb = prefs[Keys.DEFAULT_COLOR] ?: 0xFFEF4444.toInt(),
                defaultBrushSizeDp = (prefs[Keys.DEFAULT_BRUSH_SIZE] ?: 6f).coerceIn(2f, 40f),
                bubbleSizeDp = (prefs[Keys.BUBBLE_SIZE] ?: 56f).coerceIn(40f, 96f),
                language = language,
                defaultTool = enumOrDefault(prefs[Keys.DEFAULT_TOOL], DefaultToolPreference.PEN),
                opacity = (prefs[Keys.OPACITY] ?: 1.0f).coerceIn(0.2f, 1.0f),
                autoFadeEnabled = prefs[Keys.AUTO_FADE_ENABLED] ?: true,
                autoFadeDurationSec = (prefs[Keys.AUTO_FADE_DURATION_SEC] ?: 8).coerceIn(3, 30),
                stylusOnly = prefs[Keys.STYLUS_ONLY] ?: false,
                confirmBeforeClear = prefs[Keys.CONFIRM_BEFORE_CLEAR] ?: false,
                toolbarSize = enumOrDefault(prefs[Keys.TOOLBAR_SIZE], ToolbarSize.MEDIUM),
                bubbleOpacity = (prefs[Keys.BUBBLE_OPACITY] ?: 0.95f).coerceIn(0.4f, 1.0f),
                bubbleIconPreset = enumOrDefault(prefs[Keys.BUBBLE_ICON_PRESET], BubbleIconPreset.PEN),
                customBubbleImagePath = prefs[Keys.CUSTOM_BUBBLE_IMAGE_PATH],
                appIconPreset = enumOrDefault(prefs[Keys.APP_ICON_PRESET], AppIconPreset.COBALT),
                toolPenEnabled = prefs[Keys.TOOL_PEN_ENABLED] ?: true,
                toolShapesEnabled = prefs[Keys.TOOL_SHAPES_ENABLED] ?: true,
                toolNumberEnabled = prefs[Keys.TOOL_NUMBER_ENABLED] ?: true,
                toolMoveEnabled = prefs[Keys.TOOL_MOVE_ENABLED] ?: true,
                toolColorEnabled = prefs[Keys.TOOL_COLOR_ENABLED] ?: true,
                toolSizeEnabled = prefs[Keys.TOOL_SIZE_ENABLED] ?: true,
                toolAutoFadeEnabled = prefs[Keys.TOOL_AUTO_FADE_ENABLED] ?: true,
                toolClearEnabled = prefs[Keys.TOOL_CLEAR_ENABLED] ?: true,
                toolUndoEnabled = prefs[Keys.TOOL_UNDO_ENABLED] ?: false,
                toolRedoEnabled = prefs[Keys.TOOL_REDO_ENABLED] ?: false,
                toolEraserEnabled = prefs[Keys.TOOL_ERASER_ENABLED] ?: false,
                toolHighlightEnabled = prefs[Keys.TOOL_HIGHLIGHT_ENABLED] ?: false,
                toolTextEnabled = prefs[Keys.TOOL_TEXT_ENABLED] ?: false,
                toolLaserEnabled = prefs[Keys.TOOL_LASER_ENABLED] ?: false,
            )
        }

    private fun syncStartupSnapshotIfOutdated(
        onboarded: Boolean,
        themeMode: AppThemeMode,
        language: AppLanguage,
    ) {
        val sp = startupPrefs() ?: return
        if (sp.getBoolean(KEY_ONBOARDED, false) != onboarded ||
            sp.getString(KEY_THEME, null) != themeMode.name ||
            sp.getString(KEY_LANG, null) != language.name
        ) {
            sp.edit()
                .putBoolean(KEY_ONBOARDED, onboarded)
                .putString(KEY_THEME, themeMode.name)
                .putString(KEY_LANG, language.name)
                .apply()
        }
    }

    fun markOnboardingCompletedImmediateSync() {
        startupPrefs()?.edit()?.putBoolean(KEY_ONBOARDED, true)?.apply()
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        withContext(Dispatchers.IO) {
            startupPrefs()?.edit()?.putBoolean(KEY_ONBOARDED, completed)?.commit()
        }
        dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        withContext(Dispatchers.IO) {
            startupPrefs()?.edit()?.putString(KEY_THEME, mode.name)?.commit()
        }
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setBubbleEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.BUBBLE_ENABLED] = enabled }
    }

    suspend fun setDefaultColor(colorArgb: Int) {
        dataStore.edit { it[Keys.DEFAULT_COLOR] = colorArgb }
    }

    suspend fun setDefaultBrushSize(sizeDp: Float) {
        dataStore.edit { it[Keys.DEFAULT_BRUSH_SIZE] = sizeDp.coerceIn(2f, 40f) }
    }

    suspend fun setBubbleSize(sizeDp: Float) {
        dataStore.edit { it[Keys.BUBBLE_SIZE] = sizeDp.coerceIn(40f, 96f) }
    }

    suspend fun setLanguage(language: AppLanguage) {
        withContext(Dispatchers.IO) {
            startupPrefs()?.edit()?.putString(KEY_LANG, language.name)?.commit()
        }
        dataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setDefaultTool(tool: DefaultToolPreference) {
        dataStore.edit { it[Keys.DEFAULT_TOOL] = tool.name }
    }

    suspend fun setOpacity(opacity: Float) {
        dataStore.edit { it[Keys.OPACITY] = opacity.coerceIn(0.2f, 1.0f) }
    }

    suspend fun setAutoFadeEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_FADE_ENABLED] = enabled }
    }

    suspend fun setAutoFadeDurationSec(seconds: Int) {
        dataStore.edit { it[Keys.AUTO_FADE_DURATION_SEC] = seconds.coerceIn(3, 30) }
    }

    suspend fun setStylusOnly(enabled: Boolean) {
        dataStore.edit { it[Keys.STYLUS_ONLY] = enabled }
    }

    suspend fun setConfirmBeforeClear(enabled: Boolean) {
        dataStore.edit { it[Keys.CONFIRM_BEFORE_CLEAR] = enabled }
    }

    suspend fun setToolbarSize(size: ToolbarSize) {
        dataStore.edit { it[Keys.TOOLBAR_SIZE] = size.name }
    }

    suspend fun setBubbleOpacity(opacity: Float) {
        dataStore.edit { it[Keys.BUBBLE_OPACITY] = opacity.coerceIn(0.4f, 1.0f) }
    }

    suspend fun setBubbleIconPreset(preset: BubbleIconPreset) {
        dataStore.edit { it[Keys.BUBBLE_ICON_PRESET] = preset.name }
    }

    suspend fun setCustomBubbleImagePath(path: String?) {
        dataStore.edit {
            if (path == null) {
                it.remove(Keys.CUSTOM_BUBBLE_IMAGE_PATH)
            } else {
                it[Keys.CUSTOM_BUBBLE_IMAGE_PATH] = path
                it[Keys.BUBBLE_ICON_PRESET] = BubbleIconPreset.CUSTOM_PHOTO.name
            }
        }
    }

    suspend fun setAppIconPreset(preset: AppIconPreset) {
        dataStore.edit { it[Keys.APP_ICON_PRESET] = preset.name }
    }

    suspend fun setToolPenEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.TOOL_PEN_ENABLED] = enabled }
    }

    suspend fun setToolShapesEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.TOOL_SHAPES_ENABLED] = enabled }
    }

    suspend fun setToolNumberEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.TOOL_NUMBER_ENABLED] = enabled }
    }

    suspend fun setToolMoveEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.TOOL_MOVE_ENABLED] = enabled }
    }

    suspend fun setToolColorEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.TOOL_COLOR_ENABLED] = enabled }
    }

    suspend fun setToolSizeEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.TOOL_SIZE_ENABLED] = enabled }
    }

    suspend fun setToolAutoFadeEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.TOOL_AUTO_FADE_ENABLED] = enabled }
    }

    suspend fun setToolClearEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.TOOL_CLEAR_ENABLED] = enabled }
    }

    suspend fun setToolUndoEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.TOOL_UNDO_ENABLED] = enabled }
    }

    suspend fun setToolRedoEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.TOOL_REDO_ENABLED] = enabled }
    }

    suspend fun setToolEraserEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.TOOL_ERASER_ENABLED] = enabled }
    }

    suspend fun setToolHighlightEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.TOOL_HIGHLIGHT_ENABLED] = enabled }
    }

    suspend fun setToolTextEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.TOOL_TEXT_ENABLED] = enabled }
    }

    suspend fun setToolLaserEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.TOOL_LASER_ENABLED] = enabled }
    }

    suspend fun resetToDefaults() {
        var onboarded = true
        dataStore.edit { prefs ->
            onboarded = prefs[Keys.ONBOARDING_COMPLETED] ?: true
            prefs.clear()
            prefs[Keys.ONBOARDING_COMPLETED] = onboarded
        }
        withContext(Dispatchers.IO) {
            startupPrefs()?.edit()
                ?.putBoolean(KEY_ONBOARDED, onboarded)
                ?.putString(KEY_THEME, AppThemeMode.LIGHT.name)
                ?.putString(KEY_LANG, AppLanguage.SYSTEM.name)
                ?.commit()
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw == null) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }

    companion object {
        private const val PREFS_STARTUP = "tz_startup_prefs"
        private const val KEY_ONBOARDED = "onboarded"
        private const val KEY_THEME = "theme"
        private const val KEY_LANG = "lang"
    }
}
