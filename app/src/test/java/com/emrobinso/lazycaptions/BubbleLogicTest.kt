package com.emrobinso.lazycaptions

import com.emrobinso.lazycaptions.core.*
import org.junit.Assert.assertEquals
import org.junit.Test

class BubbleLogicTest {
    @Test fun holdStages() {
        assertEquals(Hold.TAP, holdStage(399))
        assertEquals(Hold.PICK, holdStage(400))
        assertEquals(Hold.AREA, holdStage(1200))
    }

    @Test fun mergeSkipsBlankAndDuplicate() {
        assertEquals(listOf("a", "b"), mergeTexts(listOf("a"), listOf(" a ", "", "b")))
    }

    @Test fun masksOnlySecretLines() {
        assertEquals("Kode OTP ••••••", maskSecrets("Kode OTP 482913"))
        assertEquals("Stok 482913", maskSecrets("Stok 482913"))
    }

    @Test fun appendKeepsOldContent() {
        assertEquals("baru", appendText("", "baru\n"))
        assertEquals("lama\n\nbaru", appendText("lama\n", "baru"))
        assertEquals("lama", appendText("lama", "  "))
    }

    @Test fun themeChoiceOverridesSystem() {
        assertEquals(true, isDark(ThemeMode.SYSTEM, true))
        assertEquals(false, isDark(ThemeMode.LIGHT, true))
        assertEquals(true, isDark(ThemeMode.DARK, false))
    }

    @Test fun panelStaysOnScreen() {
        assertEquals(Box4(0, 0, 300, 400), clampBox(Box4(-50, -9, 100, 100), 1000, 2000, 300, 400))
        assertEquals(Box4(0, 1000, 1000, 1000), clampBox(Box4(900, 1900, 5000, 1000), 1000, 2000, 300, 400))
    }

    @Test fun blankKeepsDraft() {
        assertEquals("lama", nextDraft("lama", "  "))
        assertEquals("baru", nextDraft("lama", "baru"))
    }

    @Test fun undoOnlyWhenUnchanged() {
        assertEquals("a", undoValue("a\n\nb", "a", "a\n\nb"))
        assertEquals(null, undoValue("diubah", "a", "a\n\nb"))
    }

    @Test
    fun transparansiPanelDibatasi() {
        assertEquals(1f, panelAlpha(0), 0.001f)
        assertEquals(0.5f, panelAlpha(50), 0.001f)
        assertEquals(0.3f, panelAlpha(100), 0.001f)
    }
}
