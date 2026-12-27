package io.github.lycoreco_neneko.monotone

import android.app.Activity
import android.app.Application
import android.os.Bundle
import io.github.lycoreco_neneko.monotone.system.StatusBarGuard

/**
 * 跟踪应用级前台状态，让状态栏拦截层只在本应用的界面可见时存在。
 * 任何单色 Activity 处于已启动状态都算前台；最后一个 Activity 停止后立即移除拦截层。
 */
class MonoToneApp : Application(), Application.ActivityLifecycleCallbacks {
    private var startedActivities = 0

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(this)
    }

    override fun onActivityStarted(activity: Activity) {
        startedActivities += 1
        if (startedActivities == 1) {
            StatusBarGuard.onAppForeground(this)
        } else {
            StatusBarGuard.sync(this)
        }
    }

    override fun onActivityStopped(activity: Activity) {
        startedActivities = (startedActivities - 1).coerceAtLeast(0)
        if (startedActivities == 0) {
            StatusBarGuard.onAppBackground(this)
        }
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit
}
