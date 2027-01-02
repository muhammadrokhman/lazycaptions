package com.emrobinso.lazycaptions.feature.bubble

import android.annotation.SuppressLint
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import com.emrobinso.lazycaptions.App
import com.emrobinso.lazycaptions.R
import com.emrobinso.lazycaptions.core.Box4
import com.emrobinso.lazycaptions.core.clampBox
import com.emrobinso.lazycaptions.core.panelAlpha

/** Jendela melayang: digeser dari judul, diubah ukuran dari sudut, bisa dikecilkan. */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
class FloatingPanel(
    private val app: App,
    private val wm: WindowManager,
    kit: BubbleKit,
    title: String,
    body: View,
    onMinimize: () -> Unit,
    private val onClose: () -> Unit,
) {
    private val screen = app.resources.displayMetrics
    private val minW = kit.px(240)
    private val minH = kit.px(260)
    private var box = clampBox(
        app.panelBox ?: Box4(kit.px(12), kit.px(72), screen.widthPixels - kit.px(24), (screen.heightPixels * 0.55f).toInt()),
        screen.widthPixels, screen.heightPixels, minW, minH,
    )
    private var shown = false

    private val params = WindowManager.LayoutParams(
        box.w, box.h,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = box.x
        y = box.y
        alpha = panelAlpha(app.panelTransparency)
    }

    private val root = object : LinearLayout(kit.ui) {
        override fun dispatchKeyEvent(event: KeyEvent): Boolean {
            if (event.keyCode != KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(event)
            if (event.action == KeyEvent.ACTION_UP) onClose()
            return true
        }
    }

    init {
        root.orientation = LinearLayout.VERTICAL
        root.background = kit.shape(kit.pal.bg, 16, kit.pal.outline)
        root.setPadding(kit.px(8), kit.px(4), kit.px(8), kit.px(4))
        val header = LinearLayout(kit.ui)
        header.gravity = Gravity.CENTER_VERTICAL
        val name = kit.text(title, 16f).apply {
            setPadding(kit.px(6), kit.px(10), kit.px(6), kit.px(10))
            maxLines = 1
        }
        header.addView(name, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(kit.iconButton(R.drawable.ic_minimize, "Kecilkan", onMinimize), kit.px(44), kit.px(44))
        header.addView(kit.iconButton(R.drawable.ic_close, "Tutup", onClose), kit.px(44), kit.px(44))
        root.addView(header)
        root.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
        val handle = kit.image(R.drawable.ic_resize, kit.pal.muted).apply {
            contentDescription = "Ubah ukuran"
            setPadding(kit.px(6), kit.px(6), kit.px(2), kit.px(2))
        }
        root.addView(handle, LinearLayout.LayoutParams(kit.px(36), kit.px(32)).apply { gravity = Gravity.END })
        name.setOnTouchListener(drag { start, dx, dy -> start.copy(x = start.x + dx, y = start.y + dy) })
        handle.setOnTouchListener(drag { start, dx, dy -> start.copy(w = start.w + dx, h = start.h + dy) })
    }

    private fun drag(change: (Box4, Int, Int) -> Box4): View.OnTouchListener {
        var downX = 0f
        var downY = 0f
        var start = box
        return View.OnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX
                    downY = e.rawY
                    start = box
                }
                MotionEvent.ACTION_MOVE -> {
                    val next = change(start, (e.rawX - downX).toInt(), (e.rawY - downY).toInt())
                    box = clampBox(next, screen.widthPixels, screen.heightPixels, minW, minH)
                    params.x = box.x
                    params.y = box.y
                    params.width = box.w
                    params.height = box.h
                    if (shown) wm.updateViewLayout(root, params)
                }
                MotionEvent.ACTION_UP -> app.panelBox = box
            }
            true
        }
    }

    /** Terapkan setelan transparansi terbaru. */
    fun applyAlpha() {
        params.alpha = panelAlpha(app.panelTransparency)
        if (shown) wm.updateViewLayout(root, params)
    }

    fun show() {
        if (shown) return
        wm.addView(root, params)
        shown = true
    }

    fun hide() {
        if (!shown) return
        wm.removeView(root)
        shown = false
    }
}
