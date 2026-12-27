package io.github.lycoreco_neneko.monotone

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.SeekBar
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import io.github.lycoreco_neneko.monotone.databinding.ActivityPlayerBinding
import io.github.lycoreco_neneko.monotone.playback.PlaybackPreferences
import io.github.lycoreco_neneko.monotone.playback.PlaybackQueueState
import io.github.lycoreco_neneko.monotone.playback.PlayerConnection
import io.github.lycoreco_neneko.monotone.ui.BaseActivity
import io.github.lycoreco_neneko.monotone.ui.configure
import io.github.lycoreco_neneko.monotone.util.PermissionHelper
import io.github.lycoreco_neneko.monotone.util.QueueOrder
import io.github.lycoreco_neneko.monotone.util.TrackFormat

/**
 * 单色播放页。界面只观察和控制 MediaController，真正的解码与后台播放由 PlaybackService 承担。
 */
class PlayerActivity : BaseActivity() {
    private lateinit var binding: ActivityPlayerBinding
    private val handler = Handler(Looper.getMainLooper())
    private var connection: PlayerConnection? = null
    private var controller: MediaController? = null
    private var userSeeking = false
    private var activityStarted = false
    private var askedNotificationPermission = false

    private val ticker = object : Runnable {
        override fun run() {
            if (!activityStarted) return
            updateProgress()
            if (controller?.isPlaying == true) {
                handler.postDelayed(this, TICK_INTERVAL_MS)
            }
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (player.playbackState == Player.STATE_READY) {
                binding.playerError.visibility = View.GONE
            }
            updateUi()
        }

        override fun onPlayerError(error: PlaybackException) {
            binding.playerError.visibility = View.VISIBLE
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPlayerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.header.configure(this, getString(R.string.player_title))
        binding.header.actionButton.apply {
            visibility = View.VISIBLE
            setImageResource(R.drawable.ic_queue)
            contentDescription = getString(R.string.queue)
            setOnClickListener { startActivity(Intent(this@PlayerActivity, QueueActivity::class.java)) }
        }

        binding.playPauseButton.setOnClickListener { togglePlayPause() }
        binding.previousButton.setOnClickListener { goPrevious() }
        binding.nextButton.setOnClickListener { goNext() }
        binding.shuffleButton.setOnClickListener { toggleShuffle() }
        binding.repeatButton.setOnClickListener { cycleRepeatMode() }
        binding.seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    binding.currentTime.text = positionText(progress.toLong())
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {
                userSeeking = true
            }

            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                userSeeking = false
                val activeController = controller ?: return
                val duration = activeController.duration
                val target = seekBar?.progress?.toLong() ?: 0L
                if (duration > 0L && duration != C.TIME_UNSET) {
                    activeController.seekTo(target.coerceIn(0L, duration))
                    updateProgress()
                }
            }
        })
        updateUi()
    }

    override fun onStart() {
        super.onStart()
        if (!askedNotificationPermission) {
            askedNotificationPermission = true
            PermissionHelper.requestNotificationIfNeeded(this)
        }
        val newConnection = PlayerConnection(
            context = this,
            onConnected = { connected ->
                if (destroyedOrFinishing()) {
                    connected.release()
                } else {
                    controller = connected
                    connected.addListener(playerListener)
                    updateUi()
                }
            },
            onConnectionFailed = {
                controller = null
                updateUi()
            },
        )
        connection = newConnection
        newConnection.start()
        activityStarted = true
        updateUi()
    }

    override fun onStop() {
        activityStarted = false
        handler.removeCallbacks(ticker)
        connection?.stop()
        connection = null
        controller = null
        userSeeking = false
        super.onStop()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        connection?.stop()
        connection = null
        super.onDestroy()
    }

    private fun destroyedOrFinishing(): Boolean = isFinishing || isDestroyed

    private fun togglePlayPause() {
        val activeController = controller ?: return
        if (activeController.isPlaying) {
            activeController.pause()
            return
        }
        if (activeController.mediaItemCount == 0) return
        when (activeController.playbackState) {
            Player.STATE_IDLE -> activeController.prepare()
            Player.STATE_ENDED -> activeController.seekTo(0, 0L)
        }
        activeController.play()
    }

    private fun goPrevious() {
        val activeController = controller ?: return
        if (activeController.currentPosition > RESTART_THRESHOLD_MS) {
            activeController.seekTo(0L)
            return
        }
        when {
            activeController.hasPreviousMediaItem() -> activeController.seekToPreviousMediaItem()
            activeController.repeatMode == Player.REPEAT_MODE_ALL && activeController.mediaItemCount > 0 ->
                activeController.seekTo(activeController.mediaItemCount - 1, 0L)
            else -> activeController.seekTo(0L)
        }
    }

    private fun goNext() {
        val activeController = controller ?: return
        when {
            activeController.hasNextMediaItem() -> activeController.seekToNextMediaItem()
            activeController.repeatMode == Player.REPEAT_MODE_ALL && activeController.mediaItemCount > 0 ->
                activeController.seekTo(0, 0L)
        }
    }

    private fun toggleShuffle() {
        applyShuffleOrder(!PlaybackPreferences.isShuffleEnabled(this))
    }

    /**
     * 随机模式由应用直接重排队列：
     * - 开启时把当前歌曲放在第一位，其余歌曲随机排列，确保“下一首”能遍历剩余曲目；
     * - 关闭时恢复原始顺序，并把当前歌曲定位回原队列位置；
     * - 保持当前播放位置与播放/暂停状态。
     */
    private fun applyShuffleOrder(shuffleOn: Boolean) {
        val activeController = controller
        PlaybackPreferences.setShuffleEnabled(this, shuffleOn)
        if (activeController == null) {
            updateUi()
            return
        }
        val count = activeController.mediaItemCount
        val currentItem = activeController.currentMediaItem
        if (count <= 1 || currentItem == null) {
            updateUi()
            return
        }

        val currentIndex = activeController.currentMediaItemIndex
        val position = activeController.currentPosition.coerceAtLeast(0L)
        val wasPlaying = activeController.isPlaying
        val currentOrder = (0 until count).map { activeController.getMediaItemAt(it) }

        val newItems: List<MediaItem>
        val newIndex: Int
        if (shuffleOn) {
            newItems = QueueOrder.withCurrentFirst(currentOrder, currentIndex)
            newIndex = 0
        } else {
            val original = PlaybackQueueState.originalItems
            val originalIndex = original.indexOfFirst { it.mediaId == currentItem.mediaId }
            if (original.isNotEmpty() && originalIndex >= 0) {
                newItems = original
                newIndex = originalIndex
            } else {
                newItems = currentOrder
                newIndex = currentIndex
            }
        }

        activeController.shuffleModeEnabled = false
        activeController.setMediaItems(newItems, newIndex, position)
        activeController.prepare()
        if (wasPlaying) activeController.play()
        updateUi()
    }

    private fun cycleRepeatMode() {
        val activeController = controller ?: return
        activeController.repeatMode = when (activeController.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        updateUi()
    }

    private fun updateUi() {
        val activeController = controller
        if (activeController == null) {
            binding.trackTitle.setText(R.string.connecting_player)
            binding.trackArtist.text = ""
            binding.trackAlbum.text = ""
            binding.modeText.text = ""
            setControlsEnabled(false)
            binding.playPauseButton.setImageResource(R.drawable.ic_play)
            binding.playPauseButton.contentDescription = getString(R.string.play)
            refreshTicker()
            return
        }

        val item = activeController.currentMediaItem
        if (item == null) {
            binding.trackTitle.setText(R.string.nothing_playing)
            binding.trackArtist.text = ""
            binding.trackAlbum.text = ""
            binding.modeText.text = ""
            binding.playerError.visibility = View.GONE
            setControlsEnabled(false)
            binding.seekBar.max = 1
            binding.seekBar.progress = 0
            binding.currentTime.text = "00:00"
            binding.totalTime.setText(R.string.duration_unknown)
            binding.playPauseButton.setImageResource(R.drawable.ic_play)
            binding.playPauseButton.contentDescription = getString(R.string.play)
            refreshTicker()
            return
        }

        val metadata = item.mediaMetadata
        binding.trackTitle.text = metadata.title?.toString()?.takeIf { it.isNotBlank() }
            ?: getString(R.string.unknown_title)
        binding.trackArtist.text = metadata.artist?.toString()?.takeIf { it.isNotBlank() }
            ?: getString(R.string.unknown_artist)
        binding.trackAlbum.text = metadata.albumTitle?.toString()?.takeIf { it.isNotBlank() }
            ?: getString(R.string.unknown_album)

        val isPlaying = activeController.isPlaying
        binding.playPauseButton.isEnabled = true
        binding.playPauseButton.setImageResource(if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play)
        binding.playPauseButton.contentDescription = getString(if (isPlaying) R.string.pause else R.string.play)

        val repeatMode = activeController.repeatMode
        val repeatLabelRes = when (repeatMode) {
            Player.REPEAT_MODE_ALL -> R.string.repeat_all
            Player.REPEAT_MODE_ONE -> R.string.repeat_one
            else -> R.string.repeat_off
        }
        val shuffleOn = PlaybackPreferences.isShuffleEnabled(this)
        binding.shuffleButton.isEnabled = true
        binding.shuffleButton.isSelected = shuffleOn
        binding.shuffleButton.contentDescription = getString(
            if (shuffleOn) R.string.shuffle_on else R.string.shuffle_off,
        )
        binding.repeatButton.isEnabled = true
        binding.repeatButton.isSelected = repeatMode != Player.REPEAT_MODE_OFF
        binding.repeatButton.setImageResource(
            if (repeatMode == Player.REPEAT_MODE_ONE) R.drawable.ic_repeat_one else R.drawable.ic_repeat,
        )
        binding.repeatButton.contentDescription = getString(R.string.repeat_mode, getString(repeatLabelRes))
        binding.modeText.text = getString(
            R.string.mode_status,
            getString(if (shuffleOn) R.string.shuffle_on else R.string.shuffle_off),
            getString(repeatLabelRes),
        )

        binding.previousButton.isEnabled = activeController.hasPreviousMediaItem() ||
            activeController.currentPosition > 0L ||
            (repeatMode == Player.REPEAT_MODE_ALL && activeController.mediaItemCount > 1)
        binding.nextButton.isEnabled = activeController.hasNextMediaItem() ||
            (repeatMode == Player.REPEAT_MODE_ALL && activeController.mediaItemCount > 1)
        binding.seekBar.isEnabled = true
        updateProgress()
        refreshTicker()
    }

    /**
     * 只在真正播放时按 0.5 秒刷新进度；暂停或结束时停止定时刷新，
     * 避免低端设备做无意义的布局导致界面无法进入空闲状态。
     */
    private fun refreshTicker() {
        handler.removeCallbacks(ticker)
        if (activityStarted && controller?.isPlaying == true) {
            handler.post(ticker)
        }
    }

    private fun setControlsEnabled(enabled: Boolean) {
        binding.playPauseButton.isEnabled = enabled
        binding.previousButton.isEnabled = enabled
        binding.nextButton.isEnabled = enabled
        binding.shuffleButton.isEnabled = enabled
        binding.repeatButton.isEnabled = enabled
        binding.seekBar.isEnabled = enabled
        binding.shuffleButton.isSelected = false
        binding.repeatButton.isSelected = false
    }

    private fun updateProgress() {
        val activeController = controller ?: return
        val duration = activeController.duration
        val position = activeController.currentPosition.coerceAtLeast(0L)
        if (userSeeking) return

        if (duration > 0L && duration != C.TIME_UNSET) {
            val safeMax = duration.coerceAtMost(Int.MAX_VALUE.toLong()).toInt().coerceAtLeast(1)
            if (binding.seekBar.max != safeMax) binding.seekBar.max = safeMax
            val progress = position.coerceIn(0L, safeMax.toLong()).toInt()
            if (binding.seekBar.progress != progress) binding.seekBar.progress = progress
            val currentLabel = positionText(position)
            if (binding.currentTime.text.toString() != currentLabel) {
                binding.currentTime.text = currentLabel
            }
            val totalLabel = TrackFormat.formatDuration(duration)
            if (binding.totalTime.text.toString() != totalLabel) {
                binding.totalTime.text = totalLabel
            }
        } else {
            if (binding.seekBar.max != 1) binding.seekBar.max = 1
            if (binding.seekBar.progress != 0) binding.seekBar.progress = 0
            val currentLabel = positionText(position)
            if (binding.currentTime.text.toString() != currentLabel) {
                binding.currentTime.text = currentLabel
            }
            val unknownDuration = getString(R.string.duration_unknown)
            if (binding.totalTime.text.toString() != unknownDuration) {
                binding.totalTime.text = unknownDuration
            }
        }
    }

    private fun positionText(positionMs: Long): String {
        if (positionMs <= 0L) return "00:00"
        return TrackFormat.formatDuration(positionMs)
    }

    companion object {
        private const val TICK_INTERVAL_MS = 500L
        private const val RESTART_THRESHOLD_MS = 3_000L
    }
}
