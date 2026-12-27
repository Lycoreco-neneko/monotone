package io.github.lycoreco_neneko.monotone.system

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.database.ContentObserver
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.graphics.Color
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import io.github.lycoreco_neneko.monotone.R
import kotlin.math.roundToInt

/**
 * 只提供单色前台界面拦截层的无障碍服务：顶部隐藏状态栏并禁用下拉；
 * 系统处于三键模式时，底部隐藏三键并拦截点击。全屏手势模式不支持屏蔽。
 *
 * 无障碍配置中 canRetrieveWindowContent=false；本服务不读取窗口内容、不监听事件内容、
 * 不执行全局操作或手势。唯一用途是在单色位于前台且开关开启时，用顶层窗口消费状态栏与底部导航区域的触摸。
 */
class StatusBarAccessibilityService : AccessibilityService() {
    private var statusBarGuardView: View? = null
    private var navigationGuardView: View? = null

    private val navigationModeObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            SystemUiGuard.sync(this@StatusBarAccessibilityService)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        contentResolver.registerContentObserver(
            Settings.Secure.getUriFor(SECURE_FULL_SCREEN_GESTURE),
            false,
            navigationModeObserver,
        )
        SystemUiGuard.onServiceConnected(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        release()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        release()
        super.onDestroy()
    }

    private fun release() {
        SystemUiGuard.onServiceDisconnected(this)
        hideAllGuards()
        runCatching { contentResolver.unregisterContentObserver(navigationModeObserver) }
    }

    fun syncGuards(showStatusBarGuard: Boolean, showNavigationGuard: Boolean) {
        if (showStatusBarGuard) showStatusBarGuard() else hideStatusBarGuard()
        if (showNavigationGuard) showNavigationGuard() else hideNavigationGuard()
    }

    fun hideAllGuards() {
        hideStatusBarGuard()
        hideNavigationGuard()
    }

    private fun createGuardView(opaque: Boolean): View = View(this).apply {
        setBackgroundColor(if (opaque) getColor(R.color.mono_bg) else Color.TRANSPARENT)
        isClickable = true
        isFocusable = false
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        setOnTouchListener { _, _ -> true }
    }

    private fun guardParams(height: Int, gravity: Int, opaque: Boolean, title: String) =
        WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            height,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            if (opaque) PixelFormat.OPAQUE else PixelFormat.TRANSLUCENT,
        ).apply {
            this.gravity = gravity
            x = 0
            y = 0
            this.title = title
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

    private fun showStatusBarGuard() {
        if (statusBarGuardView != null) return
        val windowManager = getSystemService(WindowManager::class.java) ?: return
        val newView = createGuardView(opaque = true)
        val params = guardParams(
            height = statusBarHeight(),
            gravity = Gravity.TOP or Gravity.START,
            opaque = true,
            title = getString(R.string.status_bar_guard_window_title),
        )
        try {
            windowManager.addView(newView, params)
            statusBarGuardView = newView
        } catch (_: RuntimeException) {
            // 系统拒绝或撤销服务时保持安全降级：不拦截，也不让应用崩溃。
            statusBarGuardView = null
        }
    }

    private fun hideStatusBarGuard() {
        val view = statusBarGuardView ?: return
        statusBarGuardView = null
        val windowManager = getSystemService(WindowManager::class.java)
        try {
            windowManager?.removeViewImmediate(view)
        } catch (_: RuntimeException) {
            // 系统可能已移除窗口，只需清理引用。
        }
    }

    private fun showNavigationGuard() {
        if (navigationGuardView != null) return
        val windowManager = getSystemService(WindowManager::class.java) ?: return
        val newView = createGuardView(opaque = true)
        val height = navigationBarHeight()
        val params = guardParams(
            height = height,
            gravity = Gravity.TOP or Gravity.START,
            opaque = true,
            title = getString(R.string.navigation_guard_window_title),
        ).apply {
            // Gravity.BOTTOM 会对齐到应用可见区域底边（导航栏上方）。
            // 用屏幕绝对坐标放到真正的导航栏区域，覆盖三键并消费触摸。
            y = screenHeight() - height
        }
        try {
            windowManager.addView(newView, params)
            navigationGuardView = newView
        } catch (_: RuntimeException) {
            navigationGuardView = null
        }
    }

    private fun hideNavigationGuard() {
        val view = navigationGuardView
        navigationGuardView = null
        if (view == null) return
        val windowManager = getSystemService(WindowManager::class.java)
        try {
            windowManager?.removeViewImmediate(view)
        } catch (_: RuntimeException) {
            // 系统可能已移除窗口，只需清理引用。
        }
    }

    private fun dimensionHeight(name: String, fallbackDp: Float): Int {
        val id = resources.getIdentifier(name, "dimen", "android")
        val height = if (id > 0) resources.getDimensionPixelSize(id) else 0
        return if (height > 0) height else (fallbackDp * resources.displayMetrics.density).roundToInt()
    }

    private fun statusBarHeight(): Int {
        return dimensionHeight("status_bar_height", 24f).coerceAtLeast(1)
    }

    private fun navigationBarHeight(): Int {
        return dimensionHeight("navigation_bar_height", 48f).coerceAtLeast(1)
    }

    private fun screenHeight(): Int {
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        getSystemService(WindowManager::class.java)?.defaultDisplay?.getRealMetrics(metrics)
        val height = metrics.heightPixels
        return if (height > 0) height else resources.displayMetrics.heightPixels
    }

    companion object {
        private const val SECURE_FULL_SCREEN_GESTURE = "full_screen_gesture"
    }
}
