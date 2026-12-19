package com.sayari.mohamed.musicplayer

import com.sayari.mohamed.musicplayer.util.Tr
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class TrTest {
    @Before fun setup() { Tr.lang = "ar" }
    @After fun cleanup() { Tr.lang = "ar" }

    @Test fun `arabic returns same`() {
        assertEquals("تشغيل", Tr.t("تشغيل"))
    }
    @Test fun `french translates`() {
        Tr.lang = "fr"
        assertEquals("Lire", Tr.t("تشغيل"))
    }
    @Test fun `english translates`() {
        Tr.lang = "en"
        assertEquals("Play", Tr.t("تشغيل"))
    }
    @Test fun `non-arabic unchanged`() {
        Tr.lang = "fr"
        assertEquals("Hello", Tr.t("Hello"))
    }
    @Test fun `empty unchanged`() {
        Tr.lang = "fr"
        assertEquals("", Tr.t(""))
    }
}
