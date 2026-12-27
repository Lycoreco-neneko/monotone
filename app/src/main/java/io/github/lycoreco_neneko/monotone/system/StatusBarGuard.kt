package io.github.lycoreco_neneko.monotone.system

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityManager

/**
 * 单色前台时的状态栏下拉拦截。
 *
 * Android 9 上普通应用的 TYPE_APPLICATION_OVERLAY 位于状态栏窗口下方，无法拦截其触摸。
 * 这里使用无障碍服务的 TYPE_ACCESSIBILITY_OVERLAY 顶层透明窗口，仅消费状态栏区域的触摸，
 * 不读取窗口内容、不监听按键、不执行手势。只在应用位于前台且用户开启开关时存在，
 * 切到系统桌面或其他应用时立即移除。
 */
object StatusBarGuard {
    private const val PREFS_NAME = "monotone_ui"
    private const val KEY_BLOCK_PULL_DOWN = "block_status_bar_pull_down"

    private var accessibilityService: StatusBarAccessibilityService? = null
    private var appInForeground = false

    /** 新安装默认开启；未启用无障碍服务时不会生效，由设置页引导用户启用。 */
    fun isBlockEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_BLOCK_PULL_DOWN, true)

    fun setBlockEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_BLOCK_PULL_DOWN, enabled).apply()
        sync(context)
    }

    /** 查询系统无障碍列表，用于设置页显示授权状态。 */
    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val appContext = context.applicationContext
        val manager = appContext.getSystemService(AccessibilityManager::class.java) ?: return false
        val expected = ComponentName(appContext, StatusBarAccessibilityService::class.java)
        return manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { info ->
                val enabled = info.id?.let(ComponentName::unflattenFromString) ?: return@any false
                enabled.packageName == expected.packageName && enabled.className == expected.className
            }
    }

    fun accessibilitySettingsIntent(): Intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)

    fun onServiceConnected(service: StatusBarAccessibilityService) {
        accessibilityService = service
        sync(service)
    }

    fun onServiceDisconnected(service: StatusBarAccessibilityService) {
        if (accessibilityService === service) accessibilityService = null
    }

    fun onAppForeground(context: Context) {
        appInForeground = true
        sync(context)
    }

    fun onAppBackground(context: Context) {
        appInForeground = false
        accessibilityService?.hideGuard()
    }

    fun sync(context: Context) {
        val appContext = context.applicationContext
        val service = accessibilityService
        if (appInForeground && isBlockEnabled(appContext) && service != null) {
            service.showGuard()
        } else {
            service?.hideGuard()
        }
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
