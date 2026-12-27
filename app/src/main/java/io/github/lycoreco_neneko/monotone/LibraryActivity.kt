package io.github.lycoreco_neneko.monotone

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Toast
import androidx.media3.session.MediaController
import androidx.recyclerview.widget.LinearLayoutManager
import io.github.lycoreco_neneko.monotone.data.FolderGroup
import io.github.lycoreco_neneko.monotone.data.MediaRepository
import io.github.lycoreco_neneko.monotone.data.Track
import io.github.lycoreco_neneko.monotone.databinding.ActivityLibraryBinding
import io.github.lycoreco_neneko.monotone.playback.PlaybackItems
import io.github.lycoreco_neneko.monotone.playback.PlayerConnection
import io.github.lycoreco_neneko.monotone.ui.BaseActivity
import io.github.lycoreco_neneko.monotone.ui.FolderAdapter
import io.github.lycoreco_neneko.monotone.ui.TrackAdapter
import io.github.lycoreco_neneko.monotone.ui.configure
import io.github.lycoreco_neneko.monotone.util.PermissionHelper
import java.util.concurrent.Executors

/**
 * 音乐、文件夹和文件三个入口共用的列表页面。
 *
 * MODE_LIBRARY：歌曲 / 文件夹切换；MODE_FILES：直接显示含音频的文件夹；
 * MODE_FOLDER：显示某个文件夹里的音频并作为播放队列。
 */
class LibraryActivity : BaseActivity() {
    private lateinit var binding: ActivityLibraryBinding
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scanExecutor = Executors.newSingleThreadExecutor()
    private lateinit var trackAdapter: TrackAdapter
    private lateinit var folderAdapter: FolderAdapter

    private var mode: String = MODE_LIBRARY
    private var folderPath: String = ""
    private var showingFolders = false
    private var allTracks: List<Track> = emptyList()
    private var folderGroups: List<FolderGroup> = emptyList()
    private var displayedTracks: List<Track> = emptyList()
    private var scanning = false
    private var hasLoaded = false
    private var destroyed = false

    private var connection: PlayerConnection? = null
    private var controller: MediaController? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mode = intent.getStringExtra(EXTRA_MODE) ?: MODE_LIBRARY
        folderPath = intent.getStringExtra(EXTRA_FOLDER_PATH).orEmpty()
        val folderName = intent.getStringExtra(EXTRA_FOLDER_NAME)
        showingFolders = mode == MODE_FILES

        binding = ActivityLibraryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val pageTitle = when (mode) {
            MODE_FILES -> getString(R.string.files_title)
            MODE_FOLDER -> folderName?.takeIf { it.isNotBlank() } ?: getString(R.string.unknown_folder)
            else -> getString(R.string.library_title)
        }
        binding.header.configure(this, pageTitle)
        binding.header.actionButton.apply {
            visibility = View.VISIBLE
            setImageResource(R.drawable.ic_refresh)
            contentDescription = getString(R.string.scan_again)
            setOnClickListener { onScanRequested() }
        }

        binding.tabsRow.visibility = if (mode == MODE_LIBRARY) View.VISIBLE else View.GONE
        binding.listView.layoutManager = LinearLayoutManager(this)
        binding.listView.itemAnimator = null

        trackAdapter = TrackAdapter { position, _ -> playFromDisplayed(position) }
        folderAdapter = FolderAdapter { folder ->
            startActivity(createIntent(this, MODE_FOLDER, folder.path, folder.name))
        }
        binding.tabSongs.setOnClickListener { switchTab(false) }
        binding.tabFolders.setOnClickListener { switchTab(true) }
        updateTabs()
    }

    override fun onStart() {
        super.onStart()
        val newConnection = PlayerConnection(
            context = this,
            onConnected = { connected ->
                if (destroyed || isFinishing) connected.release() else controller = connected
            },
            onConnectionFailed = { controller = null },
        )
        connection = newConnection
        newConnection.start()
    }

    override fun onResume() {
        super.onResume()
        if (PermissionHelper.hasAudioPermission(this)) {
            if (!hasLoaded && !scanning) startScan()
        } else {
            renderPermissionState()
        }
    }

    override fun onStop() {
        connection?.stop()
        connection = null
        controller = null
        super.onStop()
    }

    override fun onDestroy() {
        destroyed = true
        connection?.stop()
        connection = null
        controller = null
        mainHandler.removeCallbacksAndMessages(null)
        scanExecutor.shutdownNow()
        super.onDestroy()
    }

    private fun updateTabs() {
        binding.tabSongs.isSelected = !showingFolders
        binding.tabFolders.isSelected = showingFolders
    }

    private fun switchTab(folders: Boolean) {
        if (showingFolders == folders) return
        showingFolders = folders
        updateTabs()
        if (hasLoaded) renderContent()
    }

    private fun onScanRequested() {
        if (PermissionHelper.hasAudioPermission(this)) {
            startScan()
        } else {
            handleMissingPermission()
        }
    }

    private fun handleMissingPermission() {
        val permission = PermissionHelper.audioPermission()
        val permanentlyDenied = PermissionHelper.hasRequestedAudio(this) &&
            !shouldShowRequestPermissionRationale(permission)
        if (permanentlyDenied) {
            PermissionHelper.openAppSettings(this)
        } else {
            PermissionHelper.requestAudioPermission(this)
        }
    }

    private fun startScan() {
        if (!PermissionHelper.hasAudioPermission(this)) {
            renderPermissionState()
            return
        }
        if (scanning) return
        scanning = true
        hasLoaded = false
        renderLoadingState()

        scanExecutor.execute {
            val result = runCatching { MediaRepository.scan(applicationContext) }
            mainHandler.post {
                if (destroyed || isFinishing) return@post
                scanning = false
                result.onSuccess { tracks ->
                    allTracks = tracks
                    folderGroups = MediaRepository.folders(tracks, getString(R.string.unknown_folder))
                    hasLoaded = true
                    renderContent()
                }.onFailure {
                    hasLoaded = true
                    renderErrorState()
                }
            }
        }
    }

    private fun renderLoadingState() {
        binding.summaryText.text = ""
        showState(
            loading = true,
            message = getString(R.string.loading_library),
            actionTextRes = null,
            action = null,
        )
    }

    private fun renderPermissionState() {
        hasLoaded = false
        binding.summaryText.text = ""
        val permission = PermissionHelper.audioPermission()
        val permanentlyDenied = PermissionHelper.hasRequestedAudio(this) &&
            !shouldShowRequestPermissionRationale(permission)
        val actionTextRes = if (permanentlyDenied) {
            R.string.permission_open_settings
        } else {
            R.string.permission_grant
        }
        showState(
            loading = false,
            message = getString(R.string.permission_title) + "\n\n" + getString(R.string.permission_audio_message),
            actionTextRes = actionTextRes,
            action = { handleMissingPermission() },
        )
    }

    private fun renderErrorState() {
        binding.summaryText.text = ""
        showState(
            loading = false,
            message = getString(R.string.scan_failed),
            actionTextRes = R.string.scan_again,
            action = { startScan() },
        )
    }

    private fun renderContent() {
        if (showingFolders) {
            displayedTracks = emptyList()
            if (folderGroups.isEmpty()) {
                binding.summaryText.text = ""
                showState(false, getString(R.string.empty_library))
                return
            }
            binding.summaryText.text = getString(R.string.folder_total, folderGroups.size, allTracks.size)
            folderAdapter.submitItems(folderGroups)
            showList(folderAdapter)
            return
        }

        displayedTracks = if (mode == MODE_FOLDER) {
            allTracks.filter { it.folderPath == folderPath }
        } else {
            allTracks
        }

        if (displayedTracks.isEmpty()) {
            binding.summaryText.text = ""
            showState(
                false,
                getString(if (mode == MODE_FOLDER) R.string.empty_folder else R.string.empty_library),
            )
            return
        }
        binding.summaryText.text = getString(R.string.track_count, displayedTracks.size)
        trackAdapter.submitItems(displayedTracks)
        showList(trackAdapter)
    }

    private fun showList(adapter: androidx.recyclerview.widget.RecyclerView.Adapter<*>) {
        binding.stateContainer.visibility = View.GONE
        binding.listView.visibility = View.VISIBLE
        if (binding.listView.adapter !== adapter) {
            binding.listView.adapter = adapter
        }
    }

    private fun showState(
        loading: Boolean,
        message: String,
        actionTextRes: Int? = null,
        action: (() -> Unit)? = null,
    ) {
        binding.listView.visibility = View.GONE
        binding.stateContainer.visibility = View.VISIBLE
        binding.progress.visibility = if (loading) View.VISIBLE else View.GONE
        binding.stateMessage.text = message
        if (actionTextRes != null && action != null) {
            binding.stateAction.visibility = View.VISIBLE
            binding.stateAction.setText(actionTextRes)
            binding.stateAction.setOnClickListener { action() }
        } else {
            binding.stateAction.visibility = View.GONE
            binding.stateAction.setOnClickListener(null)
        }
    }

    private fun playFromDisplayed(position: Int) {
        val activeController = controller
        if (activeController == null) {
            Toast.makeText(this, R.string.connecting_player, Toast.LENGTH_SHORT).show()
            return
        }
        if (position !in displayedTracks.indices) return
        PlaybackItems.play(this, activeController, displayedTracks, position)
        startActivity(Intent(this, PlayerActivity::class.java))
    }

    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != PermissionHelper.REQUEST_AUDIO) return
        if (grantResults.firstOrNull() == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            startScan()
        } else {
            renderPermissionState()
        }
    }

    companion object {
        const val MODE_LIBRARY = "library"
        const val MODE_FILES = "files"
        const val MODE_FOLDER = "folder"
        const val EXTRA_MODE = "extra_mode"
        const val EXTRA_FOLDER_PATH = "extra_folder_path"
        const val EXTRA_FOLDER_NAME = "extra_folder_name"

        fun createIntent(
            context: Context,
            mode: String,
            folderPath: String? = null,
            folderName: String? = null,
        ): Intent = Intent(context, LibraryActivity::class.java)
            .putExtra(EXTRA_MODE, mode)
            .putExtra(EXTRA_FOLDER_PATH, folderPath)
            .putExtra(EXTRA_FOLDER_NAME, folderName)
    }
}
