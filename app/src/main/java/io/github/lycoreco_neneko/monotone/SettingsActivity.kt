package io.github.lycoreco_neneko.monotone

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.LinearLayout
import android.widget.Toast
import androidx.annotation.StringRes
import io.github.lycoreco_neneko.monotone.data.MediaRepository
import io.github.lycoreco_neneko.monotone.databinding.ActivitySettingsBinding
import io.github.lycoreco_neneko.monotone.databinding.ViewSettingRowBinding
import io.github.lycoreco_neneko.monotone.ui.BaseActivity
import io.github.lycoreco_neneko.monotone.ui.configure
import io.github.lycoreco_neneko.monotone.util.HomeRole
import io.github.lycoreco_neneko.monotone.util.PermissionHelper
import java.util.concurrent.Executors

class SettingsActivity : BaseActivity() {
    private lateinit var binding: ActivitySettingsBinding
    private lateinit var rescanRow: ViewSettingRowBinding
    private lateinit var aboutRow: ViewSettingRowBinding
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scanExecutor = Executors.newSingleThreadExecutor()
    private var rescanning = false
    private var pendingRescanAfterPermission = false
    private var destroyed = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.header.configure(this, getString(R.string.settings_title))

        rescanRow = addRow(
            container = binding.rescanContainer,
            titleRes = R.string.settings_rescan,
            summary = getString(R.string.settings_rescan_unknown),
        ) { onRescanRequested() }

        addRow(
            container = binding.homeSettingsContainer,
            titleRes = R.string.settings_home_settings,
            summary = getString(R.string.settings_home_settings_summary),
        ) {
            if (!HomeRole.openHomeSettings(this)) {
                Toast.makeText(this, R.string.home_settings_unavailable, Toast.LENGTH_LONG).show()
            }
        }

        addRow(
            container = binding.exitHomeContainer,
            titleRes = R.string.settings_exit_home,
            summary = getString(R.string.settings_exit_home_summary),
        ) { exitHome() }

        aboutRow = addRow(
            container = binding.aboutContainer,
            titleRes = R.string.settings_about,
            summary = getString(R.string.settings_about_summary, BuildConfig.VERSION_NAME),
        ) {
            startActivity(Intent(this, AboutActivity::class.java))
        }
    }

    private fun addRow(
        container: LinearLayout,
        @StringRes titleRes: Int,
        summary: String,
        onClick: () -> Unit,
    ): ViewSettingRowBinding {
        val row = ViewSettingRowBinding.inflate(layoutInflater, container, false)
        val title = getString(titleRes)
        row.rowTitle.setText(titleRes)
        row.rowSummary.text = summary
        row.root.contentDescription = "$title，$summary"
        row.root.setOnClickListener { onClick() }
        container.addView(row.root)
        return row
    }

    override fun onResume() {
        super.onResume()
        refreshSummaries()
        if (pendingRescanAfterPermission && PermissionHelper.hasAudioPermission(this)) {
            pendingRescanAfterPermission = false
            startRescan()
        }
    }

    override fun onDestroy() {
        destroyed = true
        mainHandler.removeCallbacksAndMessages(null)
        scanExecutor.shutdownNow()
        super.onDestroy()
    }

    private fun refreshSummaries() {
        val count = MediaRepository.lastScanCount(this)
        rescanRow.rowSummary.text = if (count >= 0) {
            getString(R.string.settings_rescan_summary, count)
        } else {
            getString(R.string.settings_rescan_unknown)
        }
        rescanRow.root.contentDescription =
            getString(R.string.settings_rescan) + "，" + rescanRow.rowSummary.text
        aboutRow.rowSummary.text = getString(R.string.settings_about_summary, BuildConfig.VERSION_NAME)
        binding.homeRoleStatus.setText(
            if (HomeRole.isDefaultHome(this)) {
                R.string.default_home_detected
            } else {
                R.string.exit_home_not_default
            },
        )
    }

    private fun onRescanRequested() {
        if (PermissionHelper.hasAudioPermission(this)) {
            startRescan()
            return
        }
        val permission = PermissionHelper.audioPermission()
        val permanentlyDenied = PermissionHelper.hasRequestedAudio(this) &&
            !shouldShowRequestPermissionRationale(permission)
        if (permanentlyDenied) {
            pendingRescanAfterPermission = true
            PermissionHelper.openAppSettings(this)
        } else {
            PermissionHelper.requestAudioPermission(this)
        }
    }

    private fun startRescan() {
        if (rescanning || !PermissionHelper.hasAudioPermission(this)) return
        rescanning = true
        rescanRow.rowSummary.setText(R.string.settings_rescan_started)
        Toast.makeText(this, R.string.settings_rescan_started, Toast.LENGTH_SHORT).show()
        scanExecutor.execute {
            val result = runCatching { MediaRepository.scan(applicationContext) }
            mainHandler.post {
                if (destroyed || isFinishing) return@post
                rescanning = false
                result.onSuccess { tracks ->
                    rescanRow.rowSummary.text = getString(R.string.settings_rescan_summary, tracks.size)
                    rescanRow.root.contentDescription =
                        getString(R.string.settings_rescan) + "，" + rescanRow.rowSummary.text
                    Toast.makeText(
                        this,
                        getString(R.string.settings_rescan_done, tracks.size),
                        Toast.LENGTH_SHORT,
                    ).show()
                }.onFailure {
                    refreshSummaries()
                    Toast.makeText(this, R.string.settings_rescan_failed, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun exitHome() {
        if (HomeRole.isDefaultHome(this)) {
            // 应用不能也不应自行撤销默认桌面；引导用户到系统界面确认。
            Toast.makeText(this, R.string.exit_home_instructions, Toast.LENGTH_LONG).show()
            if (!HomeRole.openHomeSettings(this)) {
                Toast.makeText(this, R.string.home_settings_unavailable, Toast.LENGTH_LONG).show()
            }
        } else if (!HomeRole.openSystemHome(this)) {
            if (!HomeRole.openHomeSettings(this)) {
                Toast.makeText(this, R.string.home_settings_unavailable, Toast.LENGTH_LONG).show()
            }
        }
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
            pendingRescanAfterPermission = false
            startRescan()
        }
    }
}
