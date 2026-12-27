package io.github.lycoreco_neneko.monotone.playback

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaController
import io.github.lycoreco_neneko.monotone.data.Track
import io.github.lycoreco_neneko.monotone.util.QueueOrder

/**
 * 把本地音轨转换为 Media3 媒体项，并把整份列表交给播放器作为播放队列。
 */
object PlaybackItems {
    fun fromTracks(tracks: List<Track>): List<MediaItem> = tracks.map { track ->
        MediaItem.Builder()
            .setUri(track.uri)
            .setMediaId(track.id.toString())
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(track.title)
                    .setArtist(track.artist)
                    .setAlbumTitle(track.album)
                    .build(),
            )
            .build()
    }

    fun play(context: Context, controller: MediaController, tracks: List<Track>, startIndex: Int) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        val original = fromTracks(tracks)
        val shuffleEnabled = PlaybackPreferences.isShuffleEnabled(context)
        val ordered = if (shuffleEnabled) {
            QueueOrder.withCurrentFirst(original, safeIndex)
        } else {
            original
        }
        val actualStart = if (shuffleEnabled) 0 else safeIndex

        PlaybackQueueState.originalItems = original
        // 随机顺序由上面的列表重排决定，Media3 只负责按给定顺序播放与循环。
        controller.shuffleModeEnabled = false
        controller.setMediaItems(ordered, actualStart, 0L)
        controller.prepare()
        controller.play()
    }
}
