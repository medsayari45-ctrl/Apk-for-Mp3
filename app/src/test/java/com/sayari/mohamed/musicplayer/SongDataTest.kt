package com.sayari.mohamed.musicplayer

import com.sayari.mohamed.musicplayer.data.model.Song
import com.sayari.mohamed.musicplayer.data.model.YtLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SongDataTest {
    @Test fun `song equals`() {
        val s1 = Song(1, "A", "B", "Pop", "uri", 1000L, "Album", 500L)
        val s2 = Song(1, "A", "B", "Pop", "uri", 1000L, "Album", 500L)
        assertEquals(s1, s2)
    }
    @Test fun `song copy`() {
        val s = Song(1, "A", "B", "Pop", "uri", 1000L, "Album", 500L)
        val s2 = s.copy(title = "New")
        assertEquals("New", s2.title)
        assertNotEquals(s, s2)
    }
    @Test fun `ytlink equals`() {
        val l1 = YtLink(false, "abc12345678", "Title")
        val l2 = YtLink(false, "abc12345678", "Title")
        assertEquals(l1, l2)
    }
}
