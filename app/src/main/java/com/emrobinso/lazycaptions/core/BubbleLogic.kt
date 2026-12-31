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

fun appendText(old: String, add: String) = when {
    add.isBlank() -> old
    old.isBlank() -> add.trim()
    else -> old.trimEnd() + "\n\n" + add.trim()
}
