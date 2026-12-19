/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.music.vivi.utils

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.music.vivi.constants.AppIcon
import kotlin.system.exitProcess

@Synchronized
fun applyAppIcon(context: Context, selectedIcon: AppIcon) {
    val pm = context.packageManager
    // Enable target first so the launcher always sees at least one enabled MAIN/LAUNCHER alias.
    val targetComponent = ComponentName(context.packageName, selectedIcon.aliasName)
    if (!pm.isComponentEnabled(targetComponent, selectedIcon == AppIcon.DEFAULT)) {
        pm.setComponentEnabledSetting(
            targetComponent,
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
    }

    AppIcon.entries.forEach { icon ->
        if (icon != selectedIcon) {
            val component = ComponentName(context.packageName, icon.aliasName)
            if (pm.isComponentEnabled(component, icon == AppIcon.DEFAULT)) {
                pm.setComponentEnabledSetting(
                    component,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }
}

private fun PackageManager.isComponentEnabled(
    component: ComponentName,
    enabledByDefault: Boolean
): Boolean = when (getComponentEnabledSetting(component)) {
    PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
    PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> enabledByDefault
    else -> false
}

fun restartApp(context: Context) {
    val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    }
    if (intent != null) {
        context.startActivity(intent)
    }
    exitProcess(0)
}

