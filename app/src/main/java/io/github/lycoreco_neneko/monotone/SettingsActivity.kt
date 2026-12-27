package io.github.lycoreco_neneko.monotone

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.CompoundButton
import android.widget.LinearLayout
import android.widget.Toast
import androidx.annotation.StringRes
import io.github.lycoreco_neneko.monotone.data.MediaRepository
import io.github.lycoreco_neneko.monotone.databinding.ActivitySettingsBinding
import io.github.lycoreco_neneko.monotone.databinding.ViewSettingRowBinding
import io.github.lycoreco_neneko.monotone.databinding.ViewSettingToggleRowBinding
import io.github.lycoreco_neneko.monotone.system.StatusBarGuard
import io.github.lycoreco_neneko.monotone.ui.BaseActivity
import io.github.lycoreco_neneko.monotone.ui.configure
import io.github.lycoreco_neneko.monotone.util.HomeRole
import io.github.lycoreco_neneko.monotone.util.PermissionHelper
import java.util.concurrent.Executors

class SettingsActivity : BaseActivity() {
    private lateinit var binding: ActivitySettingsBinding
    private lateinit var rescanRow: ViewSettingRowBinding
    private lateinit var statusBarRow: ViewSettingToggleRowBinding
    private lateinit var accessibilityServiceRow: ViewSettingRowBinding
    private lateinit var aboutRow: ViewSettingRowBinding
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scanExecutor = Executors.newSingleThreadExecutor()
    private var rescanning = false
    private var pendingRescanAfterPermission = false
    private var destroyed = false
    private val statusBarSwitchListener =
        CompoundButton.OnCheckedChangeListener { _, isChecked -> onStatusBarBlockToggled(isChecked) }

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

        statusBarRow = ViewSettingToggleRowBinding.inflate(
            layoutInflater,
            binding.statusBarContainer,
            false,
        )
        statusBarRow.rowTitle.setText(R.string.settings_block_status_bar)
        statusBarRow.rowSwitch.isChecked = StatusBarGuard.isBlockEnabled(this)
        statusBarRow.rowSwitch.setOnCheckedChangeListener(statusBarSwitchListener)
        statusBarRow.root.setOnClickListener { statusBarRow.rowSwitch.toggle() }
        binding.statusBarContainer.addView(statusBarRow.root)

        accessibilityServiceRow = addRow(
            container = binding.accessibilityServiceContainer,
            titleRes = R.string.settings_accessibility_service,
            summary = getString(R.string.settings_accessibility_summary),
        ) { openAccessibilitySettings() }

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
        refreshStatusBarGuardUi()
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

    private fun refreshStatusBarGuardUi() {
        val enabled = StatusBarGuard.isBlockEnabled(this)
        val serviceEnabled = StatusBarGuard.isAccessibilityServiceEnabled(this)
        if (statusBarRow.rowSwitch.isChecked != enabled) {
            statusBarRow.rowSwitch.setOnCheckedChangeListener(null)
            statusBarRow.rowSwitch.isChecked = enabled
            statusBarRow.rowSwitch.setOnCheckedChangeListener(statusBarSwitchListener)
        }
        val summaryRes = when {
            !enabled -> R.string.settings_block_status_bar_off
            serviceEnabled -> R.string.settings_block_status_bar_on
            else -> R.string.settings_block_status_bar_need_service
        }
        statusBarRow.rowSummary.setText(summaryRes)
        statusBarRow.root.contentDescription =
            getString(R.string.settings_block_status_bar) + "，" + getString(summaryRes)
        binding.accessibilityServiceContainer.visibility =
            if (enabled && !serviceEnabled) View.VISIBLE else View.GONE
        accessibilityServiceRow.root.contentDescription =
            getString(R.string.settings_accessibility_service) + "，" +
                getString(R.string.settings_accessibility_summary)
        StatusBarGuard.sync(this)
    }

    private fun onStatusBarBlockToggled(enabled: Boolean) {
        StatusBarGuard.setBlockEnabled(this, enabled)
        refreshStatusBarGuardUi()
        if (enabled && !StatusBarGuard.isAccessibilityServiceEnabled(this)) {
            Toast.makeText(this, R.string.status_bar_guard_service_needed_toast, Toast.LENGTH_LONG).show()
            openAccessibilitySettings()
        } else {
            Toast.makeText(
                this,
                if (enabled) R.string.status_bar_guard_enabled_toast else R.string.status_bar_guard_disabled_toast,
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    private fun openAccessibilitySettings() {
        try {
            startActivity(StatusBarGuard.accessibilitySettingsIntent())
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.settings_accessibility_unavailable, Toast.LENGTH_LONG).show()
        } catch (_: SecurityException) {
            Toast.makeText(this, R.string.settings_accessibility_unavailable, Toast.LENGTH_LONG).show()
        }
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
