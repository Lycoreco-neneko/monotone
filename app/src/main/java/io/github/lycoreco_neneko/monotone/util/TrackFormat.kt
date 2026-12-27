package io.github.lycoreco_neneko.monotone.util

import java.util.Locale

/**
 * 与 Android 框架无关的音频文本与路径规则，方便在 JVM 单元测试中直接验证。
 */
object TrackFormat {
    private val supportedExtensions = setOf("mp3", "flac")
    private val supportedMimeTypes = setOf("audio/mpeg", "audio/mp3", "audio/flac", "audio/x-flac")

    /**
     * 只接受 MP3 和 FLAC。文件名带扩展名时以扩展名为准，避免被系统误判的 MIME 类型带入其他格式。
     */
    fun isSupportedAudio(displayName: String?, mimeType: String?): Boolean {
        val name = displayName?.trim().orEmpty()
        val extension = if ('.' in name) {
            name.substringAfterLast('.').lowercase(Locale.ROOT)
        } else {
            ""
        }
        if (extension.isNotEmpty()) {
            return extension in supportedExtensions
        }
        val normalizedMime = mimeType?.lowercase(Locale.ROOT)?.substringBefore(';')?.trim()
        return normalizedMime in supportedMimeTypes
    }

    /**
     * 将毫秒格式化为紧凑的时长。未知或非正时长显示为 --:--。
     */
    fun formatDuration(durationMs: Long): String {
        if (durationMs <= 0L) return "--:--"
        val totalSeconds = durationMs / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.ROOT, "%02d:%02d", minutes, seconds)
        }
    }

    fun parentPath(path: String): String {
        val normalized = path.replace('\\', '/')
        val slash = normalized.lastIndexOf('/')
        return when {
            slash > 0 -> normalized.substring(0, slash)
            slash == 0 -> "/"
            else -> ""
        }
    }

    fun folderDisplayName(path: String): String {
        val normalized = path.replace('\\', '/')
        if (normalized.isEmpty()) return ""
        if (normalized.all { it == '/' }) return "/"
        val trimmed = normalized.trimEnd('/')
        return trimmed.substringAfterLast('/').ifEmpty { "/" }
    }

    fun titleWithoutExtension(displayName: String): String {
        val trimmed = displayName.trim()
        val dot = trimmed.lastIndexOf('.')
        return if (dot > 0) trimmed.substring(0, dot) else trimmed
    }
}
