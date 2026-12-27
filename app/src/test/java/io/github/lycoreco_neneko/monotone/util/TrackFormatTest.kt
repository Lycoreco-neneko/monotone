package io.github.lycoreco_neneko.monotone.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackFormatTest {
    @Test
    fun acceptsOnlyMp3AndFlac() {
        assertTrue(TrackFormat.isSupportedAudio("song.mp3", "audio/mpeg"))
        assertTrue(TrackFormat.isSupportedAudio("TRACK.FLAC", "audio/flac"))
        assertTrue(TrackFormat.isSupportedAudio("no-extension", "audio/mpeg"))
        assertTrue(TrackFormat.isSupportedAudio("no-extension", "audio/x-flac"))
        assertFalse(TrackFormat.isSupportedAudio("song.ogg", "audio/ogg"))
        assertFalse(TrackFormat.isSupportedAudio("song.m4a", "audio/mp4"))
        assertFalse(TrackFormat.isSupportedAudio("song.wav", "audio/mpeg"))
        assertFalse(TrackFormat.isSupportedAudio("song.mp3.bak", "audio/mpeg"))
        assertFalse(TrackFormat.isSupportedAudio("", "audio/ogg"))
    }

    @Test
    fun formatsDurationsCompactly() {
        assertEquals("--:--", TrackFormat.formatDuration(0L))
        assertEquals("--:--", TrackFormat.formatDuration(-100L))
        assertEquals("00:00", TrackFormat.formatDuration(1L))
        assertEquals("00:59", TrackFormat.formatDuration(59_999L))
        assertEquals("01:00", TrackFormat.formatDuration(60_000L))
        assertEquals("59:59", TrackFormat.formatDuration(3_599_000L))
        assertEquals("1:00:00", TrackFormat.formatDuration(3_600_000L))
        assertEquals("1:01:01", TrackFormat.formatDuration(3_661_000L))
    }

    @Test
    fun extractsFolderPathsAndNames() {
        assertEquals("/storage/emulated/0/Music", TrackFormat.parentPath("/storage/emulated/0/Music/song.mp3"))
        assertEquals("/", TrackFormat.parentPath("/song.mp3"))
        assertEquals("", TrackFormat.parentPath("song.mp3"))
        assertEquals("Music", TrackFormat.folderDisplayName("/storage/emulated/0/Music/"))
        assertEquals("/", TrackFormat.folderDisplayName("/"))
        assertEquals("", TrackFormat.folderDisplayName(""))
    }

    @Test
    fun fallsBackToFilenameWithoutExtension() {
        assertEquals("hello.world", TrackFormat.titleWithoutExtension("hello.world.mp3"))
        assertEquals("song", TrackFormat.titleWithoutExtension("song"))
        assertEquals(".hidden", TrackFormat.titleWithoutExtension(".hidden"))
        assertEquals("", TrackFormat.titleWithoutExtension(""))
    }
}
