package com.sayari.mohamed.musicplayer

import com.sayari.mohamed.musicplayer.util.Result
import com.sayari.mohamed.musicplayer.util.runCatchingResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ResultTest {
    @Test fun `success wraps`() {
        val r = Result.Success(42)
        assertTrue(r is Result.Success)
        assertEquals(42, (r as Result.Success).data)
    }
    @Test fun `error captures`() {
        val r = Result.Error("boom")
        assertEquals("boom", r.message)
    }
    @Test fun `runCatchingResult success`() {
        val r = runCatchingResult { 1 + 1 }
        assertTrue(r is Result.Success)
    }
    @Test fun `runCatchingResult error`() {
        val r = runCatchingResult { throw IllegalStateException("fail") }
        assertTrue(r is Result.Error)
        assertEquals("fail", (r as Result.Error).message)
    }
}
