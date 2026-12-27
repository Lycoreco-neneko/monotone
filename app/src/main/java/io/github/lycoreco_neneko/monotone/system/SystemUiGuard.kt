package io.github.lycoreco_neneko.monotone.system

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityManager

/**
 * 单色前台时的系统界面保护，统一管理两个开关与无障碍服务连接状态：
 * - 隐藏状态栏并拦截下拉；
 * - 隐藏三键 / 屏蔽底部全部导航手势。
 *
 * 两个拦截层都只在应用位于前台且用户开启对应开关时存在；
 * 切到系统桌面、其他应用或锁屏时立即移除。服务本身不读取屏幕内容。
 */
object SystemUiGuard {
    private const val PREFS_NAME = "monotone_ui"
    private const val KEY_BLOCK_STATUS_BAR = "block_status_bar_pull_down"
    private const val KEY_BLOCK_NAVIGATION = "block_bottom_navigation"
    private const val SECURE_FULL_SCREEN_GESTURE = "full_screen_gesture"

    private var accessibilityService: StatusBarAccessibilityService? = null
    private var appInForeground = false

    /** 新安装默认开启；未启用无障碍服务时不生效，由设置页引导用户启用。 */
    fun isStatusBarBlockEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_BLOCK_STATUS_BAR, true)

    fun setStatusBarBlockEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_BLOCK_STATUS_BAR, enabled).apply()
        sync(context)
    }

    /** 新安装默认开启；三键模式直接隐藏，全屏手势模式屏蔽底部全部导航手势。 */
    fun isNavigationBlockEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_BLOCK_NAVIGATION, true)

    fun setNavigationBlockEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_BLOCK_NAVIGATION, enabled).apply()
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

    /**
     * Qin2 的导航模式保存在系统 secure 设置 full_screen_gesture 中：
     * 1 为全屏手势，0 为三键虚拟按键。其他 Android 9 设备缺少该键时按三键处理。
     */
    fun isFullScreenGestureMode(context: Context): Boolean = try {
        Settings.Secure.getInt(
            context.applicationContext.contentResolver,
            SECURE_FULL_SCREEN_GESTURE,
            0,
        ) == 1
    } catch (_: Settings.SettingNotFoundException) {
        false
    }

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
        accessibilityService?.hideAllGuards()
    }

    fun sync(context: Context) {
        val service = accessibilityService ?: return
        if (!appInForeground) {
            service.hideAllGuards()
            return
        }
        val appContext = context.applicationContext
        service.syncGuards(
            showStatusBarGuard = isStatusBarBlockEnabled(appContext),
            showNavigationGuard = isNavigationBlockEnabled(appContext) &&
                !isFullScreenGestureMode(appContext),
        )
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
