package com.tzerone.tzmarker.data

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import android.view.ContextThemeWrapper
import com.tzerone.tzmarker.R
import java.util.Locale

object LocaleHelper {
    private const val PREF_LOCALE_SYNC = "tz_locale_sync"
    private const val KEY_LANGUAGE = "language_name"

    fun applyAppLocale(context: Context, language: AppLanguage) {
        context.getSharedPreferences(PREF_LOCALE_SYNC, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, language.name)
            .apply()
    }

    fun getSavedLanguageSync(context: Context): AppLanguage {
        val raw = context.getSharedPreferences(PREF_LOCALE_SYNC, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, null)
        return runCatching { raw?.let { AppLanguage.valueOf(it) } }.getOrNull() ?: AppLanguage.SYSTEM
    }

    fun resolveLocale(base: Context, language: AppLanguage): Locale {
        val tag = language.tag
        if (tag != null) return Locale.forLanguageTag(tag)
        return Resources.getSystem().configuration.locales.get(0)
            ?: base.resources.configuration.locales.get(0)
            ?: Locale.getDefault()
    }

    fun wrapContext(base: Context, language: AppLanguage): Context {
        if (language == AppLanguage.SYSTEM) {
            val systemLocale = Resources.getSystem().configuration.locales.get(0)
            val currentLocale = base.resources.configuration.locales.get(0)
            if (systemLocale == null || systemLocale == currentLocale) {
                return base
            }
            val config = Configuration(base.resources.configuration).apply {
                setLocale(systemLocale)
                setLocales(LocaleList(systemLocale))
                setLayoutDirection(systemLocale)
            }
            return base.createConfigurationContext(config)
        }
        val locale = resolveLocale(base, language)
        val config = Configuration(base.resources.configuration).apply {
            setLocale(locale)
            setLocales(LocaleList(locale))
            setLayoutDirection(locale)
        }
        return base.createConfigurationContext(config)
    }

    /**
     * Wraps an Activity context preserving both Activity identity (in baseContext) and Theme.TzMarker
     * using applyOverrideConfiguration so Compose sheets, dialogs, and resource lookups stay
     * completely consistent and crash-free when switching languages in-process.
     */
    fun wrapActivityContext(activity: Context, language: AppLanguage): Context {
        val locale = resolveLocale(activity, language)
        val config = Configuration(activity.resources.configuration).apply {
            setLocale(locale)
            setLocales(LocaleList(locale))
            setLayoutDirection(locale)
        }
        return ContextThemeWrapper(activity, R.style.Theme_TzMarker).apply {
            applyOverrideConfiguration(config)
        }
    }

    fun isBanglaActive(context: Context, language: AppLanguage): Boolean {
        return when (language) {
            AppLanguage.BANGLA -> true
            AppLanguage.ENGLISH -> false
            AppLanguage.SYSTEM -> {
                val activeLocale = resolveLocale(context, AppLanguage.SYSTEM)
                activeLocale.language.equals("bn", ignoreCase = true)
            }
        }
    }
}
