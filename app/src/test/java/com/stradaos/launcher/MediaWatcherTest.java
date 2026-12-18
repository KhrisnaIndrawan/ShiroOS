package com.stradaos.launcher;

import org.junit.Test;

import static org.junit.Assert.*;

public class MediaWatcherTest {
    @Test public void emptySessionAfterDisconnectClearsSongAndCover() {
        NowPlaying.Track empty = MediaWatcher.sessionTrack(null, null, null, null);
        assertEquals("ms", empty.origin);
        assertTrue(empty.clear);
        assertTrue(empty.artSet);
        assertNull(empty.art);
        assertTrue(MediaWatcher.sessionTrack("  ", "", "\t", " ").clear);
    }

    @Test public void validDisplayMetadataSurvivesBlankPrimaryFields() {
        NowPlaying.Track track = MediaWatcher.sessionTrack(" ", "Biru Malam", null, "Bulan");
        assertFalse(track.clear);
        assertEquals("Biru Malam", track.title);
        assertEquals("Bulan", track.artist);
    }

    @Test public void aSingleFieldStillIdentifiesTheNewSong() {
        NowPlaying.Track title = MediaWatcher.sessionTrack("Satu", "fallback", null, "");
        assertFalse(title.clear);
        assertEquals("Satu", title.title);
        assertNull(title.artist);
        NowPlaying.Track artist = MediaWatcher.sessionTrack(null, null, "Awan", "fallback");
        assertFalse(artist.clear);
        assertNull(artist.title);
        assertEquals("Awan", artist.artist);
    }
}
