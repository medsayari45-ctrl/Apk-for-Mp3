package com.sayari.mohamed.musicplayer

import com.sayari.mohamed.musicplayer.util.Lyrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsTest {
    @Test fun `parse basic timestamps`() {
        val l = Lyrics.parse("[00:12]Hello\n[00:15]World")
        assertEquals(2, l.size)
        assertEquals(12_000L, l[0].t)
        assertEquals("Hello", l[0].text)
    }
    @Test fun `parse milliseconds`() {
        val l = Lyrics.parse("[01:23.45]Test")
        assertEquals(83_450L, l[0].t)
    }
    @Test fun `parse multiple stamps`() {
        val l = Lyrics.parse("[00:10][00:20]Chorus")
        assertEquals(2, l.size)
    }
    @Test fun `parse plain text`() {
        val l = Lyrics.parse("Plain\nText")
        assertEquals(2, l.size)
        assertEquals(-1L, l[0].t)
    }
    @Test fun `parse empty`() {
        assertTrue(Lyrics.parse("").isEmpty())
    }
    @Test fun `parse sorted`() {
        val l = Lyrics.parse("[00:20]B\n[00:10]A")
        assertEquals("A", l[0].text)
    }
    @Test fun `parse ignores metadata`() {
        val l = Lyrics.parse("[ar:Artist]\n[00:10]Hello")
        assertEquals(1, l.size)
    }
}
