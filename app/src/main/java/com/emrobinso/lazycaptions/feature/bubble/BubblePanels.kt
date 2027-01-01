package com.emrobinso.lazycaptions.feature.bubble

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import com.emrobinso.lazycaptions.MainActivity
import com.emrobinso.lazycaptions.R
import com.emrobinso.lazycaptions.core.*

private fun BubbleService.copy(text: String) {
    getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("teks", text))
    toast("Disalin")
}

/** Panel salin caption dan racikan link. */
fun BubbleService.openCopyPanel() {
    closeLayers()
    val db = app.db.value
    val products = db.products
    if (products.isEmpty()) return toast("Belum ada produk")
    val kit = kit()
    val list = kit.column(0)
    var product = products.indexOfFirst { it.id == db.active }.coerceAtLeast(0)
    var kind = 0

    fun render() {
        list.removeAllViews()
        val now = app.db.value
        val pid = products[product].id
        val rows = if (kind == 0) {
            now.captions.filter { it.pid == pid && it.status != "arsip" }
                .map { (STATUS[it.status].orEmpty() + if (it.sudut.isEmpty()) "" else " · ${it.sudut}") to it.text }
        } else {
            now.mixes.filter { it.pid == pid }.map { it.name to now.mixText(it) }
        }
        if (rows.isEmpty()) list.addView(kit.text(if (kind == 0) "Belum ada caption." else "Belum ada racikan link.", 14f, kit.pal.muted))
        rows.forEach { (head, value) ->
            val card = kit.column(10)
            card.background = kit.shape(kit.pal.card)
            card.addView(kit.text(head, 12f, kit.pal.muted))
            card.addView(kit.text(value).apply { maxLines = 4 })
            card.addView(kit.button("Salin", R.drawable.ic_copy) { copy(value) }.apply { background = kit.shape(kit.pal.cardHigh) })
            list.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = kit.px(8) })
        }
    }

    val body = kit.column(0)
    body.addView(kit.chips(products.map { it.name }, product) { product = it; render() })
    body.addView(kit.chips(listOf("Caption", "Racikan link"), kind) { kind = it; render() })
    body.addView(ScrollView(kit.ui).apply { addView(list) }, LinearLayout.LayoutParams(-1, 0, 1f))
    render()
    showPanel(kit, "Salin", body) { closeLayers() }
}

/** Edit hasil, pilih produk dan file, lalu simpan, salin, atau kirim ke Chat. */
fun BubbleService.openResult(initial: String) {
    closeLayers()
    if (initial.isBlank()) return toast("Tidak ada teks")
    app.draft = nextDraft(app.draft, initial)
    val kit = kit()
    val db = app.db.value
    val products = db.products
    var product = products.indexOfFirst { it.id == db.active }.coerceAtLeast(0)
    var target = app.file

    val edit = kit.edit(initial)
    edit.addTextChangedListener(object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
        override fun afterTextChanged(s: Editable?) {
            app.draft = nextDraft(app.draft, s?.toString().orEmpty())
        }
    })

    val fileRow = FrameLayout(kit.ui)
    fun renderFiles() {
        fileRow.removeAllViews()
        val p = products.getOrNull(product) ?: return
        val files = app.db.value.filesOf(p).keys.toList()
        if (target !in files) target = "produk.md"
        fileRow.addView(kit.chips(files, files.indexOf(target)) { target = files[it] })
    }

    val actions = FrameLayout(kit.ui)
    fun showActions() {
        actions.removeAllViews()
        val save = kit.button("Simpan", R.drawable.ic_check, filled = true) {
            save(products.getOrNull(product)?.id, target, edit.text.toString())
        }
        if (products.isEmpty()) {
            save.isEnabled = false
            save.alpha = 0.4f
        }
        val chat = kit.button("Ke Chat", R.drawable.ic_send) {
            sendToChat(products.getOrNull(product)?.id, edit.text.toString())
        }
        actions.addView(kit.row(kit.button("Salin", R.drawable.ic_copy) { copy(edit.text.toString()) }, chat, save))
    }

    /** Tutup/kembali: minta konfirmasi dulu; draf tetap disimpan. */
    fun askClose() {
        actions.removeAllViews()
        val ask = kit.column(0)
        ask.addView(kit.text("Tutup hasil ini? Draf terakhir bisa dibuka lagi dari menu bubble."))
        ask.addView(
            kit.row(
                kit.button("Lanjut edit", R.drawable.ic_edit) { showActions() },
                kit.button("Tutup", R.drawable.ic_close, filled = true) { closeLayers() },
            ),
        )
        actions.addView(ask)
    }

    val body = kit.column(0)
    if (products.isEmpty()) {
        body.addView(kit.text("Belum ada produk. Buat produk di aplikasi untuk menyimpan.", 13f, kit.pal.muted))
    } else {
        body.addView(kit.chips(products.map { it.name }, product) { product = it; renderFiles() })
        renderFiles()
        body.addView(fileRow)
    }
    body.addView(edit, LinearLayout.LayoutParams(-1, 0, 1f))
    body.addView(actions)
    showActions()
    showPanel(kit, "Hasil teks", body) { askClose() }
}

private fun BubbleService.sendToChat(pid: String?, text: String) {
    if (text.isBlank()) return toast("Belum ada teks")
    if (pid == null || app.db.value.products.none { it.id == pid }) return toast("Pilih produk dulu")
    app.update { it.copy(active = pid) }
    app.chatRequest = text.trim()
    closeLayers()
    startActivity(
        Intent(this, MainActivity::class.java).addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
        ),
    )
}

private fun BubbleService.save(pid: String?, name: String, text: String) {
    if (text.isBlank()) return toast("Belum ada teks")
    val product = app.db.value.products.firstOrNull { it.id == pid } ?: return toast("Produk sudah dihapus")
    val before = app.db.value.filesOf(product)[name].orEmpty()
    val after = appendText(before, text)
    app.update { it.setFile(product.id, name, after) }
    app.revision++
    app.draft = ""
    closeLayers()
    showUndo("Ditambahkan ke $name") {
        val now = app.db.value.products.firstOrNull { it.id == product.id }
        val old = undoValue(now?.let { app.db.value.filesOf(it)[name] }, before, after)
        if (old == null) {
            toast("File sudah berubah, tidak diurungkan")
        } else {
            app.update { it.setFile(product.id, name, old) }
            app.revision++
            app.draft = text
            toast("Diurungkan. Teks ada di draf terakhir.")
        }
    }
}

/** Pita di bawah layar dengan tombol Urungkan, hilang sendiri. */
private fun BubbleService.showUndo(message: String, undo: () -> Unit) {
    hideBanner()
    val kit = kit()
    val bar = LinearLayout(kit.ui)
    bar.background = kit.shape(kit.pal.cardHigh, 14, kit.pal.outline)
    bar.gravity = Gravity.CENTER_VERTICAL
    bar.setPadding(kit.px(14), kit.px(6), kit.px(6), kit.px(6))
    bar.addView(kit.text(message), LinearLayout.LayoutParams(0, -2, 1f))
    val button: View = kit.button("Urungkan", R.drawable.ic_undo) {
        hideBanner()
        undo()
    }
    bar.addView(button)
    showBanner(bar)
}
