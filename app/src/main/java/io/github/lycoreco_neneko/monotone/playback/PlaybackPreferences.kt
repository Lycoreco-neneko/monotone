package io.github.lycoreco_neneko.monotone.playback

import android.content.Context
import androidx.media3.common.MediaItem

object PlaybackPreferences {
    private const val PREFS_NAME = "monotone_playback"
    private const val KEY_SHUFFLE_ENABLED = "shuffle_enabled"

    fun isShuffleEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SHUFFLE_ENABLED, false)

    fun setShuffleEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SHUFFLE_ENABLED, enabled)
            .apply()
    }
}

/**
 * 保存队列的原始顺序。随机模式由应用直接重排 MediaItem 列表实现，
 * 因此 Media3 自身的 shuffleModeEnabled 始终关闭，避免二次打乱。
 * 服务与界面处于同一应用进程，只在主线程访问。
 */
object PlaybackQueueState {
    var originalItems: List<MediaItem> = emptyList()
}
