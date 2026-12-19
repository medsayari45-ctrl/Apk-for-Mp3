package com.sayari.mohamed.musicplayer

import com.sayari.mohamed.musicplayer.util.YtParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class YtParserTest {
    @Test fun `watch url`() {
        assertEquals(false to "dQw4w9WgXcQ",
            YtParser.parse("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
    }
    @Test fun `short url`() {
        assertEquals(false to "dQw4w9WgXcQ",
            YtParser.parse("https://youtu.be/dQw4w9WgXcQ"))
    }
    @Test fun `shorts url`() {
        assertEquals(false to "dQw4w9WgXcQ",
            YtParser.parse("https://www.youtube.com/shorts/dQw4w9WgXcQ"))
    }
    @Test fun `music youtube`() {
        assertEquals(false to "dQw4w9WgXcQ",
            YtParser.parse("https://music.youtube.com/watch?v=dQw4w9WgXcQ"))
    }
    @Test fun `playlist`() {
        assertEquals(true to "PLrAXtmErZgOeiKm4sgNOknGvNjby9efdf",
            YtParser.parse("https://www.youtube.com/playlist?list=PLrAXtmErZgOeiKm4sgNOknGvNjby9efdf"))
    }
    @Test fun `invalid returns null`() {
        assertNull(YtParser.parse("not a url"))
        assertNull(YtParser.parse("https://example.com/watch?v=dQw4w9WgXcQ"))
        assertNull(YtParser.parse(""))
    }
}
