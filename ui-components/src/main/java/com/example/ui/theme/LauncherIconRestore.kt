package com.example.ui.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * The themed launcher icons (activity-aliases per accent theme) are retired; IconDefault is the only
 * launcher alias left in the manifest. An install that had switched to a themed icon explicitly
 * disabled IconDefault, which would leave the app without a launcher entry after the other aliases
 * vanish, so this puts IconDefault back to its manifest state (enabled). A no-op when it already is.
 */
object LauncherIconRestore {
    const val STANDARD_ALIAS = "com.example.IconDefault"

    /** Returns true when the standard alias is enabled (or was just restored); never throws. */
    fun restoreStandard(context: Context): Boolean = runCatching {
        val pm = context.packageManager
        val cn = ComponentName(context.packageName, STANDARD_ALIAS)
        if (pm.getComponentEnabledSetting(cn) == PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
            pm.setComponentEnabledSetting(cn, PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, PackageManager.DONT_KILL_APP)
        }
        pm.getComponentEnabledSetting(cn) != PackageManager.COMPONENT_ENABLED_STATE_DISABLED
    }.getOrDefault(false)
}
