package io.github.lycoreco_neneko.monotone.ui

import android.content.Context

/** 单色界面偏好。默认关闭应用内页面切换动画。 */
object AppearancePreferences {
    private const val PREFS_NAME = "monotone_appearance"
    private const val KEY_IN_APP_ANIMATIONS = "in_app_animations_enabled"

    fun areInAppAnimationsEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_IN_APP_ANIMATIONS, false)

    fun setInAppAnimationsEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_IN_APP_ANIMATIONS, enabled)
            .apply()
    }
}
