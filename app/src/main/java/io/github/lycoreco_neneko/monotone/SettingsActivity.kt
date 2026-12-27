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
import io.github.lycoreco_neneko.monotone.system.SystemUiGuard
import io.github.lycoreco_neneko.monotone.ui.AppearancePreferences
import io.github.lycoreco_neneko.monotone.ui.BaseActivity
import io.github.lycoreco_neneko.monotone.ui.configure
import io.github.lycoreco_neneko.monotone.util.HomeRole
import io.github.lycoreco_neneko.monotone.util.PermissionHelper
import java.util.concurrent.Executors

class SettingsActivity : BaseActivity() {
    private lateinit var binding: ActivitySettingsBinding
    private lateinit var rescanRow: ViewSettingRowBinding
    private lateinit var statusBarRow: ViewSettingToggleRowBinding
    private lateinit var navigationBlockRow: ViewSettingToggleRowBinding
    private lateinit var animationRow: ViewSettingToggleRowBinding
    private lateinit var accessibilityServiceRow: ViewSettingRowBinding
    private lateinit var aboutRow: ViewSettingRowBinding
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scanExecutor = Executors.newSingleThreadExecutor()
    private var rescanning = false
    private var pendingRescanAfterPermission = false
    private var destroyed = false
    private val statusBarSwitchListener =
        CompoundButton.OnCheckedChangeListener { _, isChecked -> onStatusBarBlockToggled(isChecked) }
    private val navigationSwitchListener =
        CompoundButton.OnCheckedChangeListener { _, isChecked -> onNavigationBlockToggled(isChecked) }
    private val animationSwitchListener =
        CompoundButton.OnCheckedChangeListener { _, isChecked -> onInAppAnimationsToggled(isChecked) }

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

        statusBarRow = addToggleRow(
            container = binding.statusBarContainer,
            titleRes = R.string.settings_block_status_bar,
            checked = SystemUiGuard.isStatusBarBlockEnabled(this),
            listener = statusBarSwitchListener,
        )

        navigationBlockRow = addToggleRow(
            container = binding.navigationBlockContainer,
            titleRes = R.string.settings_block_navigation,
            checked = SystemUiGuard.isNavigationBlockEnabled(this),
            listener = navigationSwitchListener,
        )

        accessibilityServiceRow = addRow(
            container = binding.accessibilityServiceContainer,
            titleRes = R.string.settings_accessibility_service,
            summary = getString(R.string.settings_accessibility_summary),
        ) { openAccessibilitySettings() }

        animationRow = addToggleRow(
            container = binding.animationContainer,
            titleRes = R.string.settings_in_app_animations,
            checked = AppearancePreferences.areInAppAnimationsEnabled(this),
            listener = animationSwitchListener,
        )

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

    private fun addToggleRow(
        container: LinearLayout,
        @StringRes titleRes: Int,
        checked: Boolean,
        listener: CompoundButton.OnCheckedChangeListener,
    ): ViewSettingToggleRowBinding {
        val row = ViewSettingToggleRowBinding.inflate(layoutInflater, container, false)
        row.rowTitle.setText(titleRes)
        row.rowSwitch.isChecked = checked
        row.rowSwitch.setOnCheckedChangeListener(listener)
        row.root.setOnClickListener { row.rowSwitch.toggle() }
        container.addView(row.root)
        return row
    }

    override fun onResume() {
        super.onResume()
        refreshSummaries()
        refreshInterfaceSettings()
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

    private fun refreshInterfaceSettings() {
        val statusBarEnabled = SystemUiGuard.isStatusBarBlockEnabled(this)
        val navigationEnabled = SystemUiGuard.isNavigationBlockEnabled(this)
        val fullScreenGestureMode = SystemUiGuard.isFullScreenGestureMode(this)
        val animationsEnabled = AppearancePreferences.areInAppAnimationsEnabled(this)
        syncSwitch(statusBarRow, statusBarEnabled, statusBarSwitchListener)
        syncSwitch(navigationBlockRow, navigationEnabled, navigationSwitchListener)
        syncSwitch(animationRow, animationsEnabled, animationSwitchListener)

        val serviceEnabled = SystemUiGuard.isAccessibilityServiceEnabled(this)
        val statusBarSummary = when {
            !statusBarEnabled -> R.string.settings_block_status_bar_off
            serviceEnabled -> R.string.settings_block_status_bar_on
            else -> R.string.settings_block_status_bar_need_service
        }
        val navigationSummary = when {
            !navigationEnabled -> R.string.settings_block_navigation_off
            fullScreenGestureMode -> R.string.settings_block_navigation_gesture_mode
            serviceEnabled -> R.string.settings_block_navigation_on
            else -> R.string.settings_block_navigation_need_service
        }
        val animationSummary = if (animationsEnabled) {
            R.string.settings_in_app_animations_on
        } else {
            R.string.settings_in_app_animations_off
        }
        updateToggleRow(statusBarRow, R.string.settings_block_status_bar, statusBarSummary)
        updateToggleRow(navigationBlockRow, R.string.settings_block_navigation, navigationSummary)
        updateToggleRow(animationRow, R.string.settings_in_app_animations, animationSummary)

        binding.accessibilityServiceContainer.visibility =
            if ((statusBarEnabled || navigationEnabled) && !serviceEnabled) View.VISIBLE else View.GONE
        accessibilityServiceRow.root.contentDescription =
            getString(R.string.settings_accessibility_service) + "，" +
                getString(R.string.settings_accessibility_summary)
        SystemUiGuard.sync(this)
    }

    private fun syncSwitch(
        row: ViewSettingToggleRowBinding,
        checked: Boolean,
        listener: CompoundButton.OnCheckedChangeListener,
    ) {
        if (row.rowSwitch.isChecked == checked) return
        row.rowSwitch.setOnCheckedChangeListener(null)
        row.rowSwitch.isChecked = checked
        row.rowSwitch.setOnCheckedChangeListener(listener)
    }

    private fun updateToggleRow(
        row: ViewSettingToggleRowBinding,
        @StringRes titleRes: Int,
        @StringRes summaryRes: Int,
    ) {
        row.rowSummary.setText(summaryRes)
        row.root.contentDescription =
            getString(titleRes) + "，" + getString(summaryRes)
    }

    private fun onStatusBarBlockToggled(enabled: Boolean) {
        SystemUiGuard.setStatusBarBlockEnabled(this, enabled)
        refreshInterfaceSettings()
        handleGuardToggleResult(
            enabled = enabled,
            enabledToast = R.string.status_bar_guard_enabled_toast,
            disabledToast = R.string.status_bar_guard_disabled_toast,
        )
    }

    private fun onNavigationBlockToggled(enabled: Boolean) {
        SystemUiGuard.setNavigationBlockEnabled(this, enabled)
        refreshInterfaceSettings()
        if (enabled && SystemUiGuard.isFullScreenGestureMode(this)) {
            Toast.makeText(this, R.string.settings_block_navigation_gesture_mode, Toast.LENGTH_LONG).show()
        } else {
            handleGuardToggleResult(
                enabled = enabled,
                enabledToast = R.string.navigation_guard_enabled_toast,
                disabledToast = R.string.navigation_guard_disabled_toast,
            )
        }
    }

    private fun handleGuardToggleResult(
        enabled: Boolean,
        @StringRes enabledToast: Int,
        @StringRes disabledToast: Int,
    ) {
        if (enabled && !SystemUiGuard.isAccessibilityServiceEnabled(this)) {
            Toast.makeText(this, R.string.status_bar_guard_service_needed_toast, Toast.LENGTH_LONG).show()
            openAccessibilitySettings()
        } else {
            Toast.makeText(
                this,
                if (enabled) enabledToast else disabledToast,
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    private fun onInAppAnimationsToggled(enabled: Boolean) {
        AppearancePreferences.setInAppAnimationsEnabled(this, enabled)
        refreshInterfaceSettings()
    }

    private fun openAccessibilitySettings() {
        try {
            startActivity(SystemUiGuard.accessibilitySettingsIntent())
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
