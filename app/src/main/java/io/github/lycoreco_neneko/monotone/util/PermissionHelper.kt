package io.github.lycoreco_neneko.monotone.util

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat

object PermissionHelper {
    const val REQUEST_AUDIO = 1001
    const val REQUEST_NOTIFICATIONS = 1002

    fun audioPermission(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    fun hasAudioPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, audioPermission()) == PackageManager.PERMISSION_GRANTED

    fun hasRequestedAudio(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences("monotone_permissions", Context.MODE_PRIVATE)
            .getBoolean("audio_requested", false)

    fun requestAudioPermission(activity: Activity) {
        activity.applicationContext
            .getSharedPreferences("monotone_permissions", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("audio_requested", true)
            .apply()
        activity.requestPermissions(arrayOf(audioPermission()), REQUEST_AUDIO)
    }

    fun hasNotificationPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Android 13 起通知需要运行时权限。只在进入播放页时请求；即使用户拒绝，
     * 前台播放服务仍然可以工作，只是系统可能不在通知栏展示媒体控件。
     */
    fun requestNotificationIfNeeded(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission(activity)) {
            activity.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_NOTIFICATIONS)
        }
    }

    fun openAppSettings(activity: Activity) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", activity.packageName, null),
        )
        activity.startActivity(intent)
    }
}
