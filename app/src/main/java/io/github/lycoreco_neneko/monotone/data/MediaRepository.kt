package io.github.lycoreco_neneko.monotone.data

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import io.github.lycoreco_neneko.monotone.R
import io.github.lycoreco_neneko.monotone.util.TrackFormat
import java.text.Collator
import java.util.Locale

/**
 * 使用系统 MediaStore 读取本机音频，不自行维护文件数据库。
 * 只在调用线程执行查询；界面层应放到后台线程。
 */
object MediaRepository {
    private const val PREFS_NAME = "monotone_local"
    private const val KEY_LAST_COUNT = "last_scan_count"

    fun lastScanCount(context: Context): Int =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_LAST_COUNT, -1)

    fun scan(context: Context): List<Track> {
        val appContext = context.applicationContext
        val unknownTitle = appContext.getString(R.string.unknown_title)
        val unknownArtist = appContext.getString(R.string.unknown_artist)
        val unknownAlbum = appContext.getString(R.string.unknown_album)
        val tracks = ArrayList<Track>()

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.TRACK,
        )

        appContext.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            null,
        )?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dataIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            val displayNameIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val mimeIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val trackIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idIndex)
                val dataPath = cursor.getString(dataIndex)?.trim().orEmpty()
                val displayName = cursor.getString(displayNameIndex)?.trim().orEmpty()
                    .ifEmpty { dataPath.substringAfterLast('/') }
                val mimeType = cursor.getString(mimeIndex)?.trim()
                if (!TrackFormat.isSupportedAudio(displayName, mimeType)) continue

                val title = cleanMetadata(cursor.getString(titleIndex))
                    ?: TrackFormat.titleWithoutExtension(displayName).ifEmpty { unknownTitle }
                val artist = cleanMetadata(cursor.getString(artistIndex)) ?: unknownArtist
                val album = cleanMetadata(cursor.getString(albumIndex)) ?: unknownAlbum
                val duration = if (cursor.isNull(durationIndex)) 0L else cursor.getLong(durationIndex)
                val trackNumber = if (cursor.isNull(trackIndex)) 0 else cursor.getInt(trackIndex)

                tracks += Track(
                    id = id,
                    title = title,
                    artist = artist,
                    album = album,
                    durationMs = duration.coerceAtLeast(0L),
                    uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id),
                    dataPath = dataPath,
                    displayName = displayName.ifEmpty { unknownTitle },
                    mimeType = mimeType,
                    trackNumber = trackNumber.coerceAtLeast(0),
                )
            }
        }

        val collator = Collator.getInstance(Locale.CHINA).apply { strength = Collator.PRIMARY }
        val sorted = tracks.sortedWith { left, right ->
            val byTitle = collator.compare(left.title, right.title)
            if (byTitle != 0) byTitle else left.id.compareTo(right.id)
        }
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_LAST_COUNT, sorted.size)
            .apply()
        return sorted
    }

    fun folders(tracks: List<Track>, unknownFolderName: String): List<FolderGroup> {
        val collator = Collator.getInstance(Locale.CHINA).apply { strength = Collator.PRIMARY }
        return tracks
            .groupBy { it.folderPath }
            .map { (path, folderTracks) ->
                FolderGroup(
                    path = path,
                    name = TrackFormat.folderDisplayName(path).ifEmpty { unknownFolderName },
                    tracks = folderTracks.sortedWith { left, right ->
                        val byName = collator.compare(left.displayName, right.displayName)
                        if (byName != 0) byName else left.id.compareTo(right.id)
                    },
                )
            }
            .sortedWith { left, right ->
                val byName = collator.compare(left.name, right.name)
                if (byName != 0) byName else left.path.compareTo(right.path)
            }
    }

    private fun cleanMetadata(value: String?): String? {
        val trimmed = value?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.equals("<unknown>", ignoreCase = true)) return null
        return trimmed
    }
}
