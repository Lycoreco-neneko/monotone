package io.github.lycoreco_neneko.monotone.data

import android.net.Uri
import io.github.lycoreco_neneko.monotone.util.TrackFormat

data class Track(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val uri: Uri,
    val dataPath: String,
    val displayName: String,
    val mimeType: String?,
    val trackNumber: Int,
) {
    val folderPath: String
        get() = TrackFormat.parentPath(dataPath)
}

data class FolderGroup(
    val path: String,
    val name: String,
    val tracks: List<Track>,
)
