package com.emrobinso.lazycaptions

import com.emrobinso.lazycaptions.core.*
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class VideoLogicTest {
    @Test fun draftNameUsesLocalDate() {
        val zone = ZoneId.of("Asia/Jakarta")
        val millis = ZonedDateTime.of(2027, 1, 3, 0, 30, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals("draft_03012027", draftName(millis, zone))
    }

    @Test fun folderLabelsAreReadable() {
        assertEquals("Internal/Movies/x", folderLabel("primary:Movies/x"))
        assertEquals("1A2B-3C4D", folderLabel("1A2B-3C4D:"))
    }

    @Test fun duplicateNamesGetSuffix() {
        assertEquals("a.mp4", uniqueName("a.mp4", emptyList()))
        assertEquals("a (3).mp4", uniqueName("a.mp4", listOf("A.mp4", "a (2).mp4")))
        assertEquals("video (2)", uniqueName("video", listOf("video")))
    }

    @Test fun marksTogglePruneAndPersist() {
        val a = Mark("p", "f", "u1", "a.mp4")
        val b = Mark("q", "g", "u2", "b.mp4")
        val db = initialDb().toggleMark(a).toggleMark(b)
        assertEquals(listOf(b), db.toggleMark(a).marks)
        assertEquals(listOf(b), db.pruneMarks("f", emptySet()).marks)
        assertEquals(listOf(a, b), Codec.decode(Codec.encode(db)).marks)
    }
}
