package com.sayari.mohamed.musicplayer

import com.sayari.mohamed.musicplayer.data.model.Fx
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FxTest {
    @Test fun `presets not empty`() {
        assertTrue(Fx.presets.isNotEmpty())
    }
    @Test fun `each has 5 bands`() {
        Fx.presets.forEach { (name, curve) ->
            assertEquals("Preset $name", 5, curve.size)
        }
    }
    @Test fun `flat is zeros`() {
        val flat = Fx.presets.firstOrNull { it.first == "عادي" }
        assertTrue(flat!!.second.all { it == 0 })
    }
}
