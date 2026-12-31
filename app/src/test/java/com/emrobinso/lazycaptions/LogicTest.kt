package com.emrobinso.lazycaptions

import com.emrobinso.lazycaptions.core.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LogicTest {
    @Test fun parsesCaptionJson() {
        val r = parseJsonCaptions("Ini.\n```json\n{\"captions\":[{\"teks\":\"Halo\",\"tag_event\":\"#A\",\"tag_produk\":[\"#b\",\"#c\"]}]}\n```")!!
        assertEquals("Ini.", r.rest)
        assertEquals("Halo #A #b #c", r.captions.single().text)
        assertNull(parseJsonCaptions("tanpa json"))
    }

    @Test fun parsesLinks() {
        val r = parseLinks("s.shopee.co.id/abc\ns.shopee.co.id/abc\nbukan link\n", emptySet())
        assertEquals(listOf("s.shopee.co.id/abc"), r.urls)
        assertEquals(1, r.duplicates)
        assertEquals(1, r.invalid)
    }

    @Test fun backupRoundTripOmitsApiKey() {
        val db = initialDb().addProduct("Botol").copy(cfgs = mapOf("or" to Config("u", "m", "rahasia")))
        val text = Codec.backup(db)
        assertEquals(false, "rahasia" in text)
        assertEquals("Botol", Codec.restore(initialDb(), text).products.single().name)
        assertEquals("rahasia", Codec.decode(Codec.encode(db)).cfgs.getValue("or").key)
    }

    @Test fun restoresOldHtmlBackup() {
        val db = Codec.restore(initialDb(), """[{"id":"1","name":"X","files":{"produk.md":""},"chat":[{"role":"user","text":"hai"}]}]""")
        assertEquals("hai", db.products.single().session.chat.single().text)
    }

    @Test fun favoriteLimitIsPerProduct() {
        val fav = (1..4).map { Prompt("$it", "p$it", global = true, fav = true) }
        assertEquals(false, initialDb().addProduct("A").copy(prompts = fav).favoritesFit())
    }
}
