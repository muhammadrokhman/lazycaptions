package com.emrobinso.lazycaptions.feature.bubble

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.emrobinso.lazycaptions.App
import com.emrobinso.lazycaptions.core.*
import kotlin.math.hypot

class BubbleService : AccessibilityService() {
    companion object {
        var instance by mutableStateOf<BubbleService?>(null)
            private set
        var offCount by mutableStateOf(0)
            private set
    }

    private val app get() = application as App
    private val wm get() = getSystemService(WindowManager::class.java)
    private val ui by lazy { ContextThemeWrapper(this, android.R.style.Theme_DeviceDefault_Light) }
    private val handler = Handler(Looper.getMainLooper())
    private val dp get() = resources.displayMetrics.density
    private fun px(v: Int) = (v * dp).toInt()

    private var bubble: BubbleView? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var trash: View? = null
    private var tip: View? = null
    private val layers = mutableListOf<View>() // menu, lapisan pilih, panel
    private var scrolling = false
    private var collectPending = false
    private var found = emptyList<String>()
    private var status: TextView? = null

    override fun onServiceConnected() {
        instance = this
        refresh()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        shutdown()
        return false
    }

    override fun onDestroy() {
        shutdown()
        super.onDestroy()
    }

    private fun shutdown() {
        handler.removeCallbacksAndMessages(null)
        closeLayers()
        removeBubble()
        if (instance === this) instance = null
    }

    override fun onInterrupt() = Unit

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (!scrolling || collectPending) return
        collectPending = true
        handler.postDelayed(collect, 250)
    }

    private val collect = Runnable {
        collectPending = false
        if (scrolling) {
            found = mergeTexts(found, clean(readScreen()))
            status?.text = "Gulir layar. Terkumpul ${found.size} teks."
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Panel yang sedang terbuka dibiarkan agar editan tidak hilang.
        if (layers.isNotEmpty()) return
        removeBubble()
        refresh()
    }

    /** Samakan tampilan bubble dengan setelan. */
    fun refresh() {
        if (app.bubbleOn && layers.isEmpty()) {
            addBubble()
        } else if (!app.bubbleOn) {
            closeLayers()
            removeBubble()
        }
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
    private fun clean(items: List<ScreenText>) = items.map { if (app.maskOtp) maskSecrets(it.text) else it.text }

    private fun params(w: Int, h: Int, focusable: Boolean = false) = WindowManager.LayoutParams(
        w, h,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            (if (focusable) 0 else WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE),
        PixelFormat.TRANSLUCENT,
    )

    // ---- bubble ----

    @SuppressLint("ClickableViewAccessibility")
    private fun addBubble() {
        if (bubble != null) return
        val view = BubbleView(ui)
        val size = px(76)
        val metrics = resources.displayMetrics
        val p = params(size, size).apply {
            gravity = Gravity.TOP or Gravity.START
            x = metrics.widthPixels - size
            y = (metrics.heightPixels * 0.55f).toInt()
        }
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var t0 = 0L
        var moved = false
        var cancelled = false
        val tick = object : Runnable {
            override fun run() {
                view.heldMs = SystemClock.uptimeMillis() - t0
                val st = holdStage(view.heldMs)
                if (st != view.stage) {
                    view.stage = st
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    showTip(if (st == Hold.PICK) "Lepas: Ketuk pilih" else "Lepas: Kotak area", p.y)
                }
                view.invalidate()
                handler.postDelayed(this, 16)
            }
        }
        fun stopHold() {
            handler.removeCallbacks(tick)
            view.stage = Hold.TAP
            view.heldMs = 0
            view.invalidate()
            hideTip()
        }
        view.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX
                    downY = e.rawY
                    startX = p.x
                    startY = p.y
                    moved = false
                    cancelled = false
                    t0 = SystemClock.uptimeMillis()
                    handler.post(tick)
                }
                MotionEvent.ACTION_MOVE -> if (!cancelled) {
                    val dx = e.rawX - downX
                    val dy = e.rawY - downY
                    val distance = hypot(dx, dy)
                    if (!moved && holdStage(SystemClock.uptimeMillis() - t0) != Hold.TAP) {
                        if (distance > px(48)) {
                            cancelled = true
                            stopHold()
                            toast("Dibatalkan")
                        }
                    } else {
                        if (!moved && distance > px(8)) {
                            moved = true
                            stopHold()
                            showTrash()
                        }
                        if (moved) {
                            p.x = (startX + dx.toInt()).coerceIn(0, metrics.widthPixels - size)
                            p.y = (startY + dy.toInt()).coerceIn(0, metrics.heightPixels - size)
                            wm.updateViewLayout(view, p)
                        }
                    }
                }
                MotionEvent.ACTION_UP -> {
                    val stage = holdStage(SystemClock.uptimeMillis() - t0)
                    stopHold()
                    val dropped = moved && overTrash(view)
                    hideTrash()
                    when {
                        dropped -> {
                            app.bubbleOn = false
                            offCount++
                            removeBubble()
                            toast("Bubble dimatikan")
                        }
                        moved -> {
                            p.x = if (p.x + size / 2 < metrics.widthPixels / 2) 0 else metrics.widthPixels - size
                            wm.updateViewLayout(view, p)
                        }
                        !cancelled -> when (stage) {
                            Hold.TAP -> openMenu()
                            Hold.PICK -> startPick()
                            Hold.AREA -> startArea()
                        }
                    }
                }
                MotionEvent.ACTION_CANCEL -> {
                    stopHold()
                    hideTrash()
                }
            }
            true
        }
        wm.addView(view, p)
        bubble = view
        bubbleParams = p
    }

    private fun removeBubble() {
        hideTrash()
        hideTip()
        bubble?.let { wm.removeView(it) }
        bubble = null
        bubbleParams = null
    }

    private fun label(text: String, color: Int) = TextView(ui).apply {
        this.text = text
        textSize = 14f
        setTextColor(-1)
        setBackgroundColor(color)
        setPadding(px(16), px(10), px(16), px(10))
    }

    private fun showTip(text: String, bubbleY: Int) {
        hideTip()
        val view = label(text, 0xFF263238.toInt())
        wm.addView(
            view,
            params(-2, -2).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = (bubbleY - px(48)).coerceAtLeast(0)
            },
        )
        tip = view
    }

    private fun hideTip() {
        tip?.let { wm.removeView(it) }
        tip = null
    }

    private fun showTrash() {
        val view = label("✕", 0xFFB3261E.toInt()).apply {
            textSize = 24f
            gravity = Gravity.CENTER
        }
        wm.addView(
            view,
            params(px(72), px(72)).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                y = px(72)
            },
        )
        trash = view
    }

    private fun hideTrash() {
        trash?.let { wm.removeView(it) }
        trash = null
    }

    private fun overTrash(view: View): Boolean {
        val target = trash ?: return false
        fun rect(v: View): Rect {
            val at = IntArray(2)
            v.getLocationOnScreen(at)
            return Rect(at[0], at[1], at[0] + v.width, at[1] + v.height)
        }
        return Rect.intersects(rect(view), rect(target))
    }

    // ---- lapisan ----

    private fun addLayer(view: View, p: WindowManager.LayoutParams) {
        wm.addView(view, p)
        layers += view
        bubble?.visibility = View.GONE
    }

    private fun closeLayers() {
        layers.forEach { wm.removeView(it) }
        layers.clear()
        scrolling = false
        collectPending = false
        handler.removeCallbacks(collect)
        status = null
        bubble?.visibility = View.VISIBLE
    }

    private fun finish() {
        closeLayers()
        found = emptyList()
    }

    private fun column() = LinearLayout(ui).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(-1)
        setPadding(px(16), px(12), px(16), px(16))
    }

    private fun button(text: String, action: () -> Unit) = Button(ui).apply {
        this.text = text
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun buttonRow(vararg buttons: Button) = LinearLayout(ui).apply {
        buttons.forEach { addView(it, LinearLayout.LayoutParams(0, -2, 1f)) }
    }

    private fun openMenu() {
        val menu = column()
        menu.addView(TextView(ui).apply { text = "Ambil teks"; textSize = 18f })
        menu.addView(button("Semua di layar") { closeLayers(); preview(mergeTexts(emptyList(), clean(readScreen()))) })
        menu.addView(button("Ketuk pilih") { closeLayers(); startPick() })
        menu.addView(button("Kotak area") { closeLayers(); startArea() })
        menu.addView(button("Sambil gulir") { closeLayers(); startScroll() })
        menu.addView(button("Tutup") { finish() })
        val shade = FrameLayout(ui).apply {
            setBackgroundColor(0x73000000)
            setOnClickListener { finish() }
            menu.isClickable = true
            addView(menu, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
        }
        addLayer(shade, params(-1, -1))
    }

    /** Panel kecil di bawah layar untuk mode pilih dan gulir. */
    private fun bar(text: String, withNext: Boolean) {
        val panel = column()
        val info = TextView(ui).apply { this.text = text }
        status = info
        panel.addView(info)
        val cancel = button("Batal") { finish() }
        panel.addView(
            if (withNext) buttonRow(cancel, button("Lanjut") { if (found.isEmpty()) toast("Belum ada teks") else preview(found) })
            else buttonRow(cancel),
        )
        addLayer(panel, params(-1, -2).apply { gravity = Gravity.BOTTOM })
    }

    private fun startPick() {
        val items = readScreen()
        if (items.isEmpty()) return toast("Tidak ada teks di layar")
        found = emptyList()
        val select = SelectView(ui, items, onPick = {
            found = mergeTexts(emptyList(), clean(it))
            status?.text = "Ketuk teks yang mau diambil. Terpilih ${found.size}."
        })
        addLayer(select, params(-1, -1))
        bar("Ketuk teks yang mau diambil. Terpilih 0.", true)
    }

    private fun startArea() {
        val items = readScreen()
        val select = SelectView(ui, items, onArea = { box ->
            val inside = items.filter { Rect.intersects(it.bounds, box) }
            // Tunda agar lapisan tidak dilepas di tengah event sentuhnya sendiri.
            handler.post { preview(mergeTexts(emptyList(), clean(inside))) }
        })
        addLayer(select, params(-1, -1))
        bar("Seret untuk membuat kotak.", false)
    }

    private fun startScroll() {
        found = mergeTexts(emptyList(), clean(readScreen()))
        scrolling = true
        bar("Gulir layar. Terkumpul ${found.size} teks.", true)
    }

    /** Edit hasil, pilih file tujuan, lalu simpan. */
    private fun preview(items: List<String>) {
        closeLayers()
        if (items.isEmpty()) return toast("Tidak ada teks")
        val product = app.db.value.current
        val files = product?.let { app.db.value.filesOf(it).keys.toList() }.orEmpty()
        var target = if (app.file in files) app.file else "produk.md"

        val panel = object : LinearLayout(ui) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode != KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(event)
                if (event.action == KeyEvent.ACTION_UP) finish()
                return true
            }
        }.apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(-1)
            setPadding(px(16), px(40), px(16), px(12))
        }
        panel.addView(TextView(ui).apply {
            text = if (product == null) "Belum ada produk aktif. Pilih produk di aplikasi untuk menyimpan."
            else "${items.size} teks · simpan ke ${product.name}"
        })
        val group = RadioGroup(ui).apply { orientation = RadioGroup.HORIZONTAL }
        files.forEach { name ->
            val radio = RadioButton(ui).apply {
                id = View.generateViewId()
                text = name
                setOnClickListener { target = name }
            }
            group.addView(radio)
            if (name == target) group.check(radio.id)
        }
        panel.addView(HorizontalScrollView(ui).apply { addView(group) })
        val edit = EditText(ui).apply {
            setText(items.joinToString("\n"))
            gravity = Gravity.TOP
        }
        panel.addView(edit, LinearLayout.LayoutParams(-1, (resources.displayMetrics.heightPixels * 0.28f).toInt()))
        val copy = button("Salin") {
            getSystemService(ClipboardManager::class.java)
                .setPrimaryClip(ClipData.newPlainText("teks", edit.text.toString()))
            toast("Teks disalin")
        }
        val save = button("Simpan") { save(product?.id, target, edit.text.toString()) }
        save.isEnabled = product != null
        panel.addView(buttonRow(button("Batal") { finish() }, copy, save))
        addLayer(panel, params(-1, -2, focusable = true).apply { gravity = Gravity.TOP })
    }

    private fun save(pid: String?, name: String, text: String) {
        if (text.isBlank()) return toast("Belum ada teks")
        val product = app.db.value.products.firstOrNull { it.id == pid } ?: return toast("Produk sudah dihapus")
        app.update { db -> db.setFile(product.id, name, appendText(db.filesOf(product)[name].orEmpty(), text)) }
        app.revision++
        finish()
        toast("Ditambahkan ke $name")
    }
}
