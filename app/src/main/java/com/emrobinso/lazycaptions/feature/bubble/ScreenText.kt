package com.emrobinso.lazycaptions.feature.bubble

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo

class ScreenText(val text: String, val bounds: Rect)

/** Teks yang terlihat di jendela aplikasi teratas; overlay bubble tidak ikut terbaca. */
fun AccessibilityService.readScreen(): List<ScreenText> {
    val apps = windows.filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
    val window = apps.firstOrNull { it.isFocused } ?: apps.maxByOrNull { it.layer }
    val root = window?.root ?: rootInActiveWindow ?: return emptyList()
    val out = mutableListOf<ScreenText>()
    fun walk(node: AccessibilityNodeInfo, depth: Int) {
        if (depth > 60 || node.isPassword) return
        if (node.isVisibleToUser && !node.isShowingHintText) {
            val text = node.text?.takeIf { it.isNotBlank() }
                ?: node.contentDescription?.takeIf { node.childCount == 0 && it.isNotBlank() }
            if (text != null) out += ScreenText(text.toString(), Rect().also { node.getBoundsInScreen(it) })
        }
        for (i in 0 until node.childCount) node.getChild(i)?.let { walk(it, depth + 1) }
    }
    walk(root, 0)
    return out
}
