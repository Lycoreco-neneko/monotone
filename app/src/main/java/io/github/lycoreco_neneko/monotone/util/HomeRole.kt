package io.github.lycoreco_neneko.monotone.util

import android.app.Activity
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings

/**
 * 主屏幕角色的只读查询与系统界面入口。
 * 本项目不会调用 RoleManager.addRoleHolderAsUser 或任何静默设置默认桌面的方法。
 */
object HomeRole {
    fun isDefaultHome(context: Context): Boolean {
        val appContext = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = appContext.getSystemService(RoleManager::class.java)
            if (roleManager?.isRoleAvailable(RoleManager.ROLE_HOME) == true) {
                return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            }
        }
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = appContext.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolved?.activityInfo?.packageName == appContext.packageName
    }

    /**
     * 打开系统的主屏幕应用设置。不同 OEM 可能只支持通用默认应用设置，按可用性依次回退。
     */
    fun openHomeSettings(activity: Activity): Boolean {
        val candidates = listOf(
            Settings.ACTION_HOME_SETTINGS,
            Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS,
            Settings.ACTION_SETTINGS,
        )
        for (action in candidates) {
            try {
                activity.startActivity(Intent(action))
                return true
            } catch (_: ActivityNotFoundException) {
                // 尝试下一个系统设置入口。
            } catch (_: SecurityException) {
                // 某些定制系统不允许直接打开该入口，继续回退。
            }
        }
        return false
    }

    /**
     * 仅在单色不是默认桌面时调用，让系统回到当前默认桌面或弹出主屏幕选择器。
     */
    fun openSystemHome(activity: Activity): Boolean {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            activity.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
