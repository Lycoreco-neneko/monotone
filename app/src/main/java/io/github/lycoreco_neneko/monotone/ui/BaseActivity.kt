package io.github.lycoreco_neneko.monotone.ui

import android.app.Activity
import android.os.Build
import android.view.View
import android.view.WindowInsets

/**
 * 单色页面共用的系统栏适配。
 *
 * Android 9–14 默认由系统把内容放在状态栏下方；Android 15 起 targetSdk 35+
 * 会强制全面屏，因此在较新系统上为根布局补上系统栏内边距，避免内容被遮挡。
 */
abstract class BaseActivity : Activity() {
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
