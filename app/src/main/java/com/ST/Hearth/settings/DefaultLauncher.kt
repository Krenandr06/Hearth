package com.ST.Hearth.settings

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings

object DefaultLauncher {
    /** True when Hearth is the app the system opens for Home. */
    fun isDefaultHome(context: Context): Boolean {
        val role = context.getSystemService(RoleManager::class.java)
        if (role != null && runCatching { role.isRoleAvailable(RoleManager.ROLE_HOME) }.getOrDefault(false)) {
            if (runCatching { role.isRoleHeld(RoleManager.ROLE_HOME) }.getOrDefault(false)) return true
        }
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = context.packageManager.resolveActivity(
            home, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
        )
        return resolved?.activityInfo?.packageName == context.packageName
    }

    /** The system's own "make this the home app" prompt, when the platform offers the home role. */
    fun requestRoleIntent(context: Context): Intent? {
        val role = context.getSystemService(RoleManager::class.java) ?: return null
        if (!runCatching { role.isRoleAvailable(RoleManager.ROLE_HOME) }.getOrDefault(false)) return null
        return runCatching { role.createRequestRoleIntent(RoleManager.ROLE_HOME) }.getOrNull()
    }

    /** The system's home-app settings page, if this device has one. */
    fun systemSettingsIntent(context: Context): Intent? {
        val i = Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return if (i.resolveActivity(context.packageManager) != null) i else null
    }

    /**
     * Steps shown when the device offers no settings page. These are the candidates to try, in order;
     * which one works on a given Google TV must be confirmed on the device (see README).
     */
    val steps: List<String> = listOf(
        "On the TV: Settings > System > About, tap Build 7 times, then enable USB/network debugging.",
        "On a computer: adb connect <TV-IP-address>",
        "adb shell cmd role add-role-holder android.app.role.HOME com.ST.Hearth",
        "If Home still opens the stock launcher: adb shell pm disable-user --user 0 com.google.android.apps.tv.launcherx",
        "Press Home on the remote. To undo: adb shell pm enable com.google.android.apps.tv.launcherx",
    )
}
