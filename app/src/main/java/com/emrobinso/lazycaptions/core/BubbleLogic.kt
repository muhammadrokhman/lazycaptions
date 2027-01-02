package com.emrobinso.lazycaptions.core

const val HOLD_PICK_MS = 400L
const val HOLD_AREA_MS = 1200L

enum class Hold { TAP, PICK, AREA }

fun holdStage(ms: Long) = when {
    ms < HOLD_PICK_MS -> Hold.TAP
    ms < HOLD_AREA_MS -> Hold.PICK
    else -> Hold.AREA
}

fun mergeTexts(list: List<String>, add: List<String>): List<String> =
    (list + add.map { it.trim() }.filter { it.isNotEmpty() }).distinct()

private val SECRET_WORD = Regex("\\b(otp|kode|pin)\\b", RegexOption.IGNORE_CASE)
private val SECRET_DIGITS = Regex("\\b\\d{4,8}\\b")

fun maskSecrets(text: String) = if (SECRET_WORD.containsMatchIn(text)) SECRET_DIGITS.replace(text, "••••••") else text

/** Posisi dan ukuran panel melayang, dalam piksel. */
data class Box4(val x: Int, val y: Int, val w: Int, val h: Int)

/** Jaga panel tetap di dalam layar dan tidak lebih kecil dari batas. */
fun clampBox(b: Box4, screenW: Int, screenH: Int, minW: Int, minH: Int): Box4 {
    val w = b.w.coerceIn(minOf(minW, screenW), screenW)
    val h = b.h.coerceIn(minOf(minH, screenH), screenH)
    return Box4(b.x.coerceIn(0, screenW - w), b.y.coerceIn(0, screenH - h), w, h)
}

/** Teks kosong tidak menghapus draf terakhir. */
fun nextDraft(old: String, text: String) = text.ifBlank { old }

/** Urungkan hanya bila isi file belum diubah lagi sejak disimpan; null = tidak aman. */
fun undoValue(current: String?, before: String, after: String) = if (current == after) before else null

fun appendText(old: String, add: String) = when {
    add.isBlank() -> old
    old.isBlank() -> add.trim()
    else -> old.trimEnd() + "\n\n" + add.trim()
}

/** Dibatasi agar panel tetap terlihat. */
const val MAX_TRANSPARENCY = 70

fun panelAlpha(transparency: Int) = 1f - transparency.coerceIn(0, MAX_TRANSPARENCY) / 100f
