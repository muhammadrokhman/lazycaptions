package com.emrobinso.lazycaptions.feature.bubble

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.Intent
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.FrameLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.emrobinso.lazycaptions.App
import com.emrobinso.lazycaptions.R
import com.emrobinso.lazycaptions.core.*
import kotlin.math.hypot

class BubbleService : AccessibilityService() {
    companion object {
        var instance by mutableStateOf<BubbleService?>(null)
            private set
        /** Naik saat bubble dinyalakan/dimatikan dari luar layar Setelan. */
        var changes by mutableStateOf(0)
            private set
    }

    internal val app get() = application as App
    private val wm get() = getSystemService(WindowManager::class.java)

    /** Dibuat ulang tiap dipakai agar mengikuti pilihan tema terbaru. */
    internal fun kit(): BubbleKit {
        val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return BubbleKit(this, isDark(app.theme, night == Configuration.UI_MODE_NIGHT_YES))
    }
    private val handler = Handler(Looper.getMainLooper())
    private val dp get() = resources.displayMetrics.density
    private fun px(v: Int) = (v * dp).toInt()

    private var bubble: BubbleView? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var trash: View? = null
    private var tip: View? = null
    private val layers = mutableListOf<View>() // menu dan lapisan pilih
    private var panel: FloatingPanel? = null
    private var minimized = false
    private var banner: View? = null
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
        hideBanner()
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
        if (layers.isNotEmpty() || panel != null) return
        removeBubble()
        refresh()
    }

    /** Samakan tampilan bubble dengan setelan. */
    fun refresh() {
        if (app.bubbleOn && layers.isEmpty() && (panel == null || minimized)) {
            addBubble()
        } else if (!app.bubbleOn) {
            closeLayers()
            removeBubble()
        }
    }

    /** Dipanggil tombol Quick Settings. */
    fun externalToggle() {
        changes++
        refresh()
    }

    fun applyPanelAlpha() {
        panel?.applyAlpha()
    }

    /** Terapkan ukuran baru. */
    fun rebuildBubble() {
        removeBubble()
        if (!app.bubbleOn) return
        addBubble()
        // Panel yang sedang tampil menyembunyikan bubble.
        if (layers.isNotEmpty() || (panel != null && !minimized)) bubble?.visibility = View.GONE
    }

    internal fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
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
        val diameter = listOf(44, 56, 68)[app.bubbleSize.coerceIn(0, 2)]
        val view = BubbleView(this, diameter)
        val size = px(diameter + 20)
        val metrics = resources.displayMetrics
        val p = params(size, size).apply {
            gravity = Gravity.TOP or Gravity.START
            x = if (app.bubbleRight) metrics.widthPixels - size else 0
            y = (metrics.heightPixels * app.bubbleY).toInt().coerceIn(0, metrics.heightPixels - size)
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
                    wake(view)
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
                    fadeLater(view)
                    when {
                        dropped -> {
                            app.bubbleOn = false
                            changes++
                            closeLayers()
                            removeBubble()
                            toast("Bubble dimatikan")
                        }
                        moved -> {
                            p.x = if (p.x + size / 2 < metrics.widthPixels / 2) 0 else metrics.widthPixels - size
                            wm.updateViewLayout(view, p)
                            app.bubbleRight = p.x > 0
                            app.bubbleY = p.y.toFloat() / metrics.heightPixels
                        }
                        !cancelled && minimized -> restorePanel()
                        !cancelled -> when (stage) {
                            Hold.TAP -> openMenu()
                            Hold.PICK -> startPick()
                            Hold.AREA -> startArea()
                        }
                    }
                }
                MotionEvent.ACTION_CANCEL -> {
                    fadeLater(view)
                    stopHold()
                    hideTrash()
                }
            }
            true
        }
        wm.addView(view, p)
        bubble = view
        bubbleParams = p
        fadeLater(view)
    }

    private val fade = Runnable { bubble?.animate()?.alpha(0.4f)?.setDuration(300)?.start() }

    private fun wake(view: View) {
        handler.removeCallbacks(fade)
        view.animate().cancel()
        view.alpha = 1f
    }

    /** Memudar setelah 3 detik diam. */
    private fun fadeLater(view: View) {
        wake(view)
        handler.postDelayed(fade, 3000)
    }

    private fun removeBubble() {
        handler.removeCallbacks(fade)
        hideTrash()
        hideTip()
        bubble?.let { wm.removeView(it) }
        bubble = null
        bubbleParams = null
    }

    private fun showTip(text: String, bubbleY: Int) {
        hideTip()
        val kit = kit()
        val view = kit.text(text).apply {
            background = kit.shape(kit.pal.cardHigh, 10, kit.pal.outline)
            setPadding(px(16), px(10), px(16), px(10))
        }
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
        val kit = kit()
        val view = kit.column(8).apply {
            gravity = Gravity.CENTER
            background = kit.shape(kit.pal.error, 36)
            addView(kit.image(R.drawable.ic_close, kit.pal.onError), px(28), px(28))
            addView(kit.text("Matikan", 11f, kit.pal.onError))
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

    // ---- lapisan dan panel ----

    private fun addLayer(view: View, p: WindowManager.LayoutParams) {
        wm.addView(view, p)
        layers += view
        bubble?.visibility = View.GONE
    }

    private fun removeLayers() {
        layers.forEach { wm.removeView(it) }
        layers.clear()
        scrolling = false
        collectPending = false
        handler.removeCallbacks(collect)
        status = null
    }

    /** Tutup menu, lapisan pilih, dan panel. */
    internal fun closeLayers() {
        removeLayers()
        panel?.hide()
        panel = null
        minimized = false
        found = emptyList()
        bubble?.visibility = View.VISIBLE
        bubble?.let { fadeLater(it) }
    }

    internal fun showPanel(kit: BubbleKit, title: String, body: View, onClose: () -> Unit) {
        panel?.hide()
        minimized = false
        panel = FloatingPanel(app, wm, kit, title, body, onMinimize = { minimizePanel() }, onClose = onClose).also { it.show() }
        bubble?.visibility = View.GONE
    }

    private fun minimizePanel() {
        // Tunda agar jendela tidak dilepas di tengah event sentuhnya sendiri.
        handler.post {
            panel?.hide()
            minimized = true
            bubble?.visibility = View.VISIBLE
            bubble?.let { fadeLater(it) }
        }
    }

    private fun restorePanel() {
        minimized = false
        panel?.show()
        bubble?.visibility = View.GONE
    }

    internal fun showBanner(view: View) {
        wm.addView(
            view,
            params(resources.displayMetrics.widthPixels - px(24), -2).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                y = px(72)
            },
        )
        banner = view
        handler.postDelayed(dropBanner, 6000)
    }

    private val dropBanner = Runnable { hideBanner() }

    internal fun hideBanner() {
        handler.removeCallbacks(dropBanner)
        banner?.let { wm.removeView(it) }
        banner = null
    }

    private fun openMenu() {
        closeLayers()
        val kit = kit()
        val menu = kit.column(16)
        menu.background = kit.shape(kit.pal.bg, 20, kit.pal.outlineSoft)
        fun item(icon: Int, title: String, note: String, action: () -> Unit) {
            menu.addView(kit.menuItem(icon, title, note) { handler.post(action) })
        }
        item(R.drawable.ic_text, "Semua di layar", "Ambil semua teks yang terlihat") {
            val items = clean(readScreen())
            closeLayers()
            openResult(mergeTexts(emptyList(), items).joinToString("\n"))
        }
        item(R.drawable.ic_pick, "Ketuk pilih", "Pilih teks satu per satu") { closeLayers(); startPick() }
        item(R.drawable.ic_area, "Kotak area", "Seret kotak di sekitar teks") { closeLayers(); startArea() }
        item(R.drawable.ic_scroll, "Sambil gulir", "Kumpulkan teks selagi menggulir") { closeLayers(); startScroll() }
        item(R.drawable.ic_copy, "Salin caption dan link", "Dari caption dan racikan tersimpan") { openCopyPanel() }
        if (app.draft.isNotBlank()) {
            item(R.drawable.ic_history, "Draf terakhir", app.draft.lineSequence().first().take(40)) { openResult(app.draft) }
        }
        item(R.drawable.ic_close, "Tutup", "Kembali ke layar") { closeLayers() }
        val shade = FrameLayout(kit.ui).apply {
            setBackgroundColor(0x73000000)
            setOnClickListener { handler.post { closeLayers() } }
            menu.isClickable = true
            val scroll = ScrollView(kit.ui).apply { addView(menu) }
            addView(scroll, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
        }
        addLayer(shade, params(-1, -1))
    }

    /** Panel kecil di bawah layar untuk mode pilih dan gulir. */
    private fun bar(kit: BubbleKit, text: String, vararg extra: View) {
        val box = kit.column(12)
        box.background = kit.shape(kit.pal.bg, 16, kit.pal.outline)
        val info = kit.text(text)
        status = info
        box.addView(info)
        var armed = false
        val cancel = kit.button("Batal", R.drawable.ic_close) {
            // Teks yang sudah terkumpul disimpan sebagai draf dan minta ketuk sekali lagi.
            if (found.isNotEmpty() && !armed) {
                armed = true
                app.draft = found.joinToString("\n")
                status?.text = "${found.size} teks disimpan sebagai draf. Ketuk Batal lagi untuk keluar."
            } else {
                handler.post { closeLayers() }
            }
        }
        val next = kit.button("Lanjut", R.drawable.ic_check, filled = true) {
            if (found.isEmpty()) toast("Belum ada teks") else handler.post { openResult(found.joinToString("\n")) }
        }
        box.addView(kit.row(cancel, *extra, next))
        addLayer(box, params(-1, -2).apply { gravity = Gravity.BOTTOM })
    }

    private fun startPick() {
        val items = readScreen()
        if (items.isEmpty()) return toast("Tidak ada teks di layar")
        found = emptyList()
        val kit = kit()
        val select = SelectView(kit.ui, items, onPick = {
            found = mergeTexts(emptyList(), clean(it))
            status?.text = "Ketuk teks yang mau diambil. Terpilih ${found.size}."
        })
        addLayer(select, params(-1, -1))
        bar(
            kit, "Ketuk teks yang mau diambil. Terpilih 0.",
            kit.button("Pilih semua", R.drawable.ic_select_all) { select.selectAll() },
            kit.button("Reset", R.drawable.ic_reset) { select.reset() },
        )
    }

    private fun startArea() {
        val items = readScreen()
        found = emptyList()
        val kit = kit()
        val select = SelectView(kit.ui, items, onArea = { box ->
            found = mergeTexts(emptyList(), clean(items.filter { Rect.intersects(it.bounds, box) }))
            status?.text = "${found.size} teks di dalam kotak."
        })
        addLayer(select, params(-1, -1))
        bar(
            kit, "Seret untuk membuat kotak.",
            kit.button("Ulangi kotak", R.drawable.ic_reset) {
                select.reset()
                found = emptyList()
                status?.text = "Seret untuk membuat kotak."
            },
        )
    }

    private fun startScroll() {
        found = mergeTexts(emptyList(), clean(readScreen()))
        scrolling = true
        bar(kit(), "Gulir layar. Terkumpul ${found.size} teks.")
    }
}
