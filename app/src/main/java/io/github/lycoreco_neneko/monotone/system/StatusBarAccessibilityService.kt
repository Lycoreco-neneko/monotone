package io.github.lycoreco_neneko.monotone.system

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import io.github.lycoreco_neneko.monotone.R

/**
 * 只提供状态栏透明拦截层的无障碍服务。
 *
 * 无障碍配置中 canRetrieveWindowContent=false；本服务不读取窗口内容、不监听事件内容、
 * 不执行全局操作或手势。唯一用途是在单色位于前台且开关开启时，用顶层透明窗口消费状态栏触摸。
 */
class StatusBarAccessibilityService : AccessibilityService() {
    private var guardView: View? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        StatusBarGuard.onServiceConnected(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        StatusBarGuard.onServiceDisconnected(this)
        hideGuard()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        StatusBarGuard.onServiceDisconnected(this)
        hideGuard()
        super.onDestroy()
    }

    fun showGuard() {
        if (guardView != null) return
        val windowManager = getSystemService(WindowManager::class.java) ?: return
        val newView = View(this).apply {
            // 用与单色界面一致的深色不透明背景覆盖系统状态栏：
            // 前台时状态栏图标不可见，同时该区域消费所有触摸，阻止下拉。
            setBackgroundColor(getColor(R.color.mono_bg))
            isClickable = true
            isFocusable = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            setOnTouchListener { _, _ -> true }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            statusBarHeight(),
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.OPAQUE,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 0
            title = getString(R.string.status_bar_guard_window_title)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        try {
            windowManager.addView(newView, params)
            guardView = newView
        } catch (_: RuntimeException) {
            // 系统拒绝或撤销服务时保持安全降级：不拦截，也不让应用崩溃。
            guardView = null
        }
    }

    fun hideGuard() {
        val view = guardView ?: return
        guardView = null
        val windowManager = getSystemService(WindowManager::class.java)
        try {
            windowManager?.removeViewImmediate(view)
        } catch (_: RuntimeException) {
            // 系统可能已移除窗口，只需清理引用。
        }
    }

    private fun statusBarHeight(): Int {
        val resources = resources
        val id = resources.getIdentifier("status_bar_height", "dimen", "android")
        val height = if (id > 0) resources.getDimensionPixelSize(id) else 0
        return if (height > 0) height else (24f * resources.displayMetrics.density).toInt().coerceAtLeast(1)
    }
}
