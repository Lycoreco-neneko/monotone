package io.github.lycoreco_neneko.monotone.ui

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowInsets

/**
 * 单色页面共用的系统栏适配。
 *
 * Android 9–14 默认由系统把内容放在状态栏下方；Android 15 起 targetSdk 35+
 * 会强制全面屏，因此在较新系统上为根布局补上系统栏内边距，避免内容被遮挡。
 */
abstract class BaseActivity : Activity() {
    override fun startActivity(intent: Intent?) {
        super.startActivity(intent)
        applyInternalTransition(intent)
    }

    override fun startActivity(intent: Intent?, options: Bundle?) {
        super.startActivity(intent, options)
        applyInternalTransition(intent)
    }

    override fun finish() {
        super.finish()
        applyPendingTransition()
    }

    /** 只覆盖单色自己的页面切换；打开系统设置、浏览器等外部页面时保持系统默认行为。 */
    private fun applyInternalTransition(intent: Intent?) {
        if (intent == null) return
        val targetPackage = intent.component?.packageName
            ?: intent.resolveActivity(packageManager)?.packageName
        if (targetPackage != packageName) return
        applyPendingTransition()
    }

    @Suppress("DEPRECATION")
    private fun applyPendingTransition() {
        if (AppearancePreferences.areInAppAnimationsEnabled(this)) {
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        } else {
            overridePendingTransition(0, 0)
        }
    }

    override fun setContentView(view: View?) {
        super.setContentView(view)
        if (view != null && Build.VERSION.SDK_INT >= 35) {
            applySystemBarInsets(view)
        }
    }

    private fun applySystemBarInsets(root: View) {
        val baseLeft = root.paddingLeft
        val baseTop = root.paddingTop
        val baseRight = root.paddingRight
        val baseBottom = root.paddingBottom
        root.setOnApplyWindowInsetsListener { view, insets ->
            val bars = insets.getInsets(WindowInsets.Type.systemBars())
            view.setPadding(
                baseLeft + bars.left,
                baseTop + bars.top,
                baseRight + bars.right,
                baseBottom + bars.bottom,
            )
            insets
        }
        root.requestApplyInsets()
    }
}
