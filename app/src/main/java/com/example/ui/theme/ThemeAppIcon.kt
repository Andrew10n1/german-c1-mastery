package com.example.ui.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * Launcher icon per theme via activity-alias entries (see AndroidManifest). Exactly one alias is
 * enabled at any time. Switching uses DONT_KILL_APP, so the running app is not restarted; the
 * launcher refreshes the icon on its own schedule (a few seconds, some launchers need a home-screen
 * visit).
 */
object ThemeAppIcon {
    private const val PKG = "com.example"

    /** Alias class name for [style]; DEFAULT is the install-time icon. */
    fun aliasFor(style: AccentStyle): String = "$PKG." + when (style) {
        AccentStyle.DEFAULT -> "IconDefault"
        AccentStyle.PORSCHE_911 -> "IconPorsche911"
        AccentStyle.AMG_EQ -> "IconAmgEq"
        AccentStyle.BVB09 -> "IconBvb09"
    }

    /** Alias that must be enabled: the theme's icon when the toggle is on, otherwise DEFAULT. */
    fun targetAlias(style: AccentStyle, useThemeIcon: Boolean): String =
        aliasFor(if (useThemeIcon) style else AccentStyle.DEFAULT)

    /**
     * Enables [targetAlias] first, then disables the rest, so the app is never without a launcher
     * entry. A no-op for aliases already in the right state. Returns true only when the final state
     * was verified; a failed swap never crashes the app, the caller must surface it.
     */
    fun apply(context: Context, style: AccentStyle, useThemeIcon: Boolean): Boolean {
        val pm = context.packageManager
        val target = targetAlias(style, useThemeIcon)
        return runCatching {
            if (!isEnabled(pm, context, target)) setState(pm, context, target, true)
            AccentStyle.entries.map { aliasFor(it) }.filter { it != target }.forEach { other ->
                if (isEnabled(pm, context, other)) setState(pm, context, other, false)
            }
            // Verify, do not assume: exactly the target alias must be enabled now.
            isEnabled(pm, context, target) &&
                AccentStyle.entries.map { aliasFor(it) }.filter { it != target }.none { isEnabled(pm, context, it) }
        }.getOrDefault(false)
    }

    private fun isEnabled(pm: PackageManager, context: Context, cls: String): Boolean =
        when (pm.getComponentEnabledSetting(ComponentName(context.packageName, cls))) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED -> false
            // DEFAULT = manifest value: only IconDefault ships enabled.
            else -> cls == aliasFor(AccentStyle.DEFAULT)
        }

    private fun setState(pm: PackageManager, context: Context, cls: String, enabled: Boolean) {
        pm.setComponentEnabledSetting(
            ComponentName(context.packageName, cls),
            if (enabled) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP
        )
    }
}
