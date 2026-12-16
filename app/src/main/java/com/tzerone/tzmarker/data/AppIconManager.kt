package com.tzerone.tzmarker.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppIconManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun applyAppIcon(preset: AppIconPreset) {
        val pm = context.packageManager
        val packageName = context.packageName

        // Always enable the target component FIRST so the system never sees zero enabled launcher aliases.
        val targetComponent = ComponentName(packageName, preset.aliasClassName)
        runCatching {
            if (pm.getComponentEnabledSetting(targetComponent) != PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                pm.setComponentEnabledSetting(
                    targetComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
        }

        AppIconPreset.entries.forEach { entry ->
            if (entry != preset) {
                val component = ComponentName(packageName, entry.aliasClassName)
                runCatching {
                    if (pm.getComponentEnabledSetting(component) != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                        pm.setComponentEnabledSetting(
                            component,
                            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                            PackageManager.DONT_KILL_APP,
                        )
                    }
                }
            }
        }
    }

    fun getCurrentPreset(): AppIconPreset {
        val pm = context.packageManager
        val packageName = context.packageName
        return AppIconPreset.entries.firstOrNull { entry ->
            val state = pm.getComponentEnabledSetting(ComponentName(packageName, entry.aliasClassName))
            state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } ?: AppIconPreset.COBALT
    }
}
