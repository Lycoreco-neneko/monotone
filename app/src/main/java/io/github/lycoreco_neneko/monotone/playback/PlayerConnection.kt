package io.github.lycoreco_neneko.monotone.playback

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken

/**
 * 生命周期绑定：Activity 可见时连接 PlaybackService，离开时释放控制器但保留后台播放。
 * 回调始终在主线程执行。重复 start/stop 不会产生未释放的控制器。
 */
class PlayerConnection(
    context: Context,
    private val onConnected: (MediaController) -> Unit,
    private val onConnectionFailed: (Throwable) -> Unit = {},
) {
    private val appContext = context.applicationContext
    private val mainExecutor = ContextCompat.getMainExecutor(appContext)
    private var controller: MediaController? = null
    private var wanted = false
    private var connecting = false

    fun start() {
        if (wanted) return
        wanted = true
        controller?.let {
            onConnected(it)
            return
        }
        if (connecting) return
        connecting = true
        val token = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
        val future = MediaController.Builder(appContext, token).buildAsync()
        future.addListener(
            {
                connecting = false
                try {
                    val connected = future.get()
                    if (wanted) {
                        controller = connected
                        onConnected(connected)
                    } else {
                        connected.release()
                    }
                } catch (error: Throwable) {
                    if (wanted) onConnectionFailed(error)
                }
            },
            mainExecutor,
        )
    }

    fun stop() {
        wanted = false
        controller?.release()
        controller = null
    }

    fun current(): MediaController? = controller
}
