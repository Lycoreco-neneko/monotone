package io.github.lycoreco_neneko.monotone

import android.os.Bundle
import android.view.View
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.recyclerview.widget.LinearLayoutManager
import io.github.lycoreco_neneko.monotone.databinding.ActivityQueueBinding
import io.github.lycoreco_neneko.monotone.playback.PlayerConnection
import io.github.lycoreco_neneko.monotone.ui.BaseActivity
import io.github.lycoreco_neneko.monotone.ui.QueueAdapter
import io.github.lycoreco_neneko.monotone.ui.configure

/**
 * 当前播放队列。直接读取 MediaController 的 timeline，因此会跟随后台切歌同步更新。
 */
class QueueActivity : BaseActivity() {
    private lateinit var binding: ActivityQueueBinding
    private lateinit var adapter: QueueAdapter
    private var connection: PlayerConnection? = null
    private var controller: MediaController? = null

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            refreshQueue()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityQueueBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.header.configure(this, getString(R.string.queue_title))
        binding.queueList.layoutManager = LinearLayoutManager(this)
        binding.queueList.itemAnimator = null
        adapter = QueueAdapter { position -> playQueueItem(position) }
        binding.queueList.adapter = adapter
    }

    override fun onStart() {
        super.onStart()
        val newConnection = PlayerConnection(
            context = this,
            onConnected = { connected ->
                if (isFinishing || isDestroyed) {
                    connected.release()
                } else {
                    controller = connected
                    connected.addListener(playerListener)
                    refreshQueue()
                }
            },
            onConnectionFailed = {
                controller = null
                showState(getString(R.string.connecting_player))
            },
        )
        connection = newConnection
        newConnection.start()
        showState(getString(R.string.connecting_player))
    }

    override fun onStop() {
        connection?.stop()
        connection = null
        controller = null
        super.onStop()
    }

    override fun onDestroy() {
        connection?.stop()
        connection = null
        super.onDestroy()
    }

    private fun refreshQueue() {
        val activeController = controller ?: return
        val count = activeController.mediaItemCount
        if (count == 0) {
            binding.queueSummary.text = ""
            adapter.submit(emptyList(), -1)
            showState(getString(R.string.queue_empty))
            return
        }
        val items = (0 until count).map { activeController.getMediaItemAt(it) }
        adapter.submit(items, activeController.currentMediaItemIndex)
        binding.queueSummary.text = getString(R.string.queue_count, count)
        binding.queueState.visibility = View.GONE
        binding.queueList.visibility = View.VISIBLE
    }

    private fun showState(message: String) {
        binding.queueSummary.text = ""
        binding.queueList.visibility = View.GONE
        binding.queueState.visibility = View.VISIBLE
        binding.queueState.text = message
    }

    private fun playQueueItem(position: Int) {
        val activeController = controller ?: return
        if (position !in 0 until activeController.mediaItemCount) return
        activeController.seekTo(position, 0L)
        activeController.play()
        refreshQueue()
    }
}
