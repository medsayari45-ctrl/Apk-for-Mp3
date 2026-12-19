package com.sayari.mohamed.musicplayer

import com.sayari.mohamed.musicplayer.data.model.DurationClass
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DurationClassTest {
    @Test fun `short range`() {
        assertTrue(DurationClass.SHORT.contains(0L))
        assertFalse(DurationClass.SHORT.contains(180_000L))
    }
    @Test fun `medium range`() {
        assertTrue(DurationClass.MEDIUM.contains(180_000L))
        assertFalse(DurationClass.MEDIUM.contains(300_000L))
    }
    @Test fun `long range`() {
        assertTrue(DurationClass.LONG.contains(300_000L))
        assertFalse(DurationClass.LONG.contains(600_000L))
    }
    @Test fun `epic range`() {
        assertTrue(DurationClass.EPIC.contains(600_000L))
    }
}
