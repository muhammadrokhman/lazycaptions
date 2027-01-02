package com.emrobinso.lazycaptions.core

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Video yang ditandai. folder = tree URI asal, uri = document URI video. */
data class Mark(val pid: String, val folder: String, val uri: String, val name: String)

private val DRAFT_DATE = DateTimeFormatter.ofPattern("ddMMyyyy")

fun draftName(millis: Long, zone: ZoneId): String = "draft_" + Instant.ofEpochMilli(millis).atZone(zone).format(DRAFT_DATE)

/** "primary:Movies/x" menjadi "Internal/Movies/x". */
fun folderLabel(treeId: String): String {
    val volume = treeId.substringBefore(':')
    val path = treeId.substringAfter(':', "")
    val root = if (volume == "primary") "Internal" else volume
    return if (path.isEmpty()) root else "$root/$path"
}

/** Nama yang belum dipakai: "a.mp4", lalu "a (2).mp4", dan seterusnya. Huruf besar/kecil dianggap sama. */
fun uniqueName(name: String, existing: Collection<String>): String {
    val used = existing.mapTo(HashSet()) { it.lowercase() }
    if (name.lowercase() !in used) return name
    val dot = name.lastIndexOf('.').takeIf { it > 0 } ?: name.length
    var n = 2
    while (true) {
        val next = "${name.substring(0, dot)} ($n)${name.substring(dot)}"
        if (next.lowercase() !in used) return next
        n++
    }
}

fun Db.toggleMark(mark: Mark): Db =
    if (marks.any { it.uri == mark.uri }) copy(marks = marks.filterNot { it.uri == mark.uri }) else copy(marks = marks + mark)

/** Buang tanda pada video yang sudah tidak ada di folder yang baru dipindai. */
fun Db.pruneMarks(folder: String, existing: Set<String>): Db =
    copy(marks = marks.filterNot { it.folder == folder && it.uri !in existing })
