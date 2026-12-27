package io.github.lycoreco_neneko.monotone

import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.lycoreco_neneko.monotone.databinding.ActivityMainBinding
import io.github.lycoreco_neneko.monotone.databinding.ViewMenuItemBinding
import io.github.lycoreco_neneko.monotone.ui.BaseActivity
import io.github.lycoreco_neneko.monotone.util.PermissionHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : BaseActivity() {
    private lateinit var binding: ActivityMainBinding
    private val handler = Handler(Looper.getMainLooper())
    private val timeFormatter = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val dateFormatter = SimpleDateFormat("M月d日 EEE", Locale.SIMPLIFIED_CHINESE)
    private var pendingLibraryMode: String? = null

    private val clockRunnable = object : Runnable {
        override fun run() {
            updateStatus()
            handler.postDelayed(this, CLOCK_INTERVAL_MS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        buildMenu()
    }

    private fun buildMenu() {
        addMenuItem(R.string.menu_music, R.drawable.ic_menu_music) {
            openLibrary(LibraryActivity.MODE_LIBRARY)
        }
        addMenuItem(R.string.menu_camera, R.drawable.ic_menu_camera) {
            startActivity(
                PlaceholderActivity.createIntent(
                    this,
                    R.string.menu_camera,
                    R.drawable.ic_menu_camera,
                    R.string.placeholder_camera_detail,
                ),
            )
        }
        addMenuItem(R.string.menu_recorder, R.drawable.ic_menu_mic) {
            startActivity(
                PlaceholderActivity.createIntent(
                    this,
                    R.string.menu_recorder,
                    R.drawable.ic_menu_mic,
                    R.string.placeholder_recorder_detail,
                ),
            )
        }
        addMenuItem(R.string.menu_remote, R.drawable.ic_menu_remote) {
            startActivity(
                PlaceholderActivity.createIntent(
                    this,
                    R.string.menu_remote,
                    R.drawable.ic_menu_remote,
                    R.string.placeholder_remote_detail,
                ),
            )
        }
        addMenuItem(R.string.menu_files, R.drawable.ic_menu_folder) {
            openLibrary(LibraryActivity.MODE_FILES)
        }
        addMenuItem(R.string.menu_settings, R.drawable.ic_menu_settings) {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
    }

    private fun addMenuItem(
        @StringRes titleRes: Int,
        @DrawableRes iconRes: Int,
        onClick: () -> Unit,
    ) {
        val itemBinding = ViewMenuItemBinding.inflate(layoutInflater, binding.menuContainer, false)
        val title = getString(titleRes)
        itemBinding.itemIcon.setImageResource(iconRes)
        itemBinding.itemTitle.setText(titleRes)
        itemBinding.root.contentDescription = title
        itemBinding.root.setOnClickListener { onClick() }
        binding.menuContainer.addView(itemBinding.root)
    }

    private fun openLibrary(mode: String) {
        if (PermissionHelper.hasAudioPermission(this)) {
            startLibrary(mode)
            return
        }
        pendingLibraryMode = mode
        PermissionHelper.requestAudioPermission(this)
    }

    private fun startLibrary(mode: String) {
        startActivity(LibraryActivity.createIntent(this, mode))
    }

    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != PermissionHelper.REQUEST_AUDIO) return
        val mode = pendingLibraryMode
        pendingLibraryMode = null
        val granted = grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED
        if (mode == null) return
        if (granted) {
            startLibrary(mode)
        } else {
            Toast.makeText(this, R.string.permission_denied, Toast.LENGTH_LONG).show()
            if (!shouldShowRequestPermissionRationale(PermissionHelper.audioPermission())) {
                // 已被永久拒绝或系统未弹窗：进入列表页展示明确的权限说明和系统设置入口。
                startLibrary(mode)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        handler.removeCallbacks(clockRunnable)
        handler.post(clockRunnable)
    }

    override fun onStop() {
        super.onStop()
        handler.removeCallbacks(clockRunnable)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun updateStatus() {
        val now = Date()
        val time = timeFormatter.format(now)
        val date = dateFormatter.format(now)
        binding.timeText.text = time
        binding.dateText.text = date
        binding.clockGroup.contentDescription = getString(R.string.cd_current_time, time, date)

        val batteryIntent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (batteryIntent != null) {
            val level = batteryIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = batteryIntent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            if (level >= 0 && scale > 0) {
                binding.batteryView.setLevel(level * 100 / scale)
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // 作为桌面时，返回键不退出应用，而是把任务放到后台。
        moveTaskToBack(true)
    }

    companion object {
        private const val CLOCK_INTERVAL_MS = 15_000L
    }
}
