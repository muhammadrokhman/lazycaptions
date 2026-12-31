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
}
