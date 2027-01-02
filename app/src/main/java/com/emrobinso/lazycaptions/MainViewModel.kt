package com.emrobinso.lazycaptions

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.emrobinso.lazycaptions.core.*
import com.emrobinso.lazycaptions.feature.galeri.draftDir
import com.emrobinso.lazycaptions.feature.galeri.moveVideo
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

enum class Tab(val icon: Int, val label: String) {
    PRODUK(R.drawable.ic_produk, "Produk"), DATA(R.drawable.ic_data, "Data"), CHAT(R.drawable.ic_chat, "Chat"),
    POSTING(R.drawable.ic_posting, "Posting"), GALERI(R.drawable.ic_gallery, "Galeri"), SETELAN(R.drawable.ic_setelan, "Setelan"),
}

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val data = app as App
    val db = data.db

    var tab by mutableStateOf(Tab.PRODUK)
        private set
    var dataView by mutableStateOf(0)
    var chatView by mutableStateOf(0)
    var postView by mutableStateOf(0)
    var galleryView by mutableStateOf(0)
    var moving by mutableStateOf<String?>(null) // teks kemajuan selagi memindahkan
        private set
    var moveResult by mutableStateOf<String?>(null)
        private set
    var file: String
        get() = data.file
        set(v) { data.file = v }
    var attached by mutableStateOf(emptySet<String>())
    var input by mutableStateOf("")
    var capProd by mutableStateOf("")
    var busy by mutableStateOf<Pair<String, String>?>(null) // pid ke sid yang sedang menunggu
        private set
    var chatError by mutableStateOf<Pair<String, String>?>(null) // sid ke pesan
        private set
    val saveFailed get() = data.saveFailed
    var testResult by mutableStateOf("")
    var testing by mutableStateOf(false)
        private set

    /** Naik saat isi berubah dari luar kolom teks (impor, pulihkan, bubble). */
    var revision: Int
        get() = data.revision
        set(v) { data.revision = v }

    fun update(f: (Db) -> Db) = data.update(f)

    fun go(t: Tab) {
        tab = if ((t == Tab.DATA || t == Tab.CHAT) && db.value.current == null) Tab.PRODUK else t
    }

    fun openProduct(pid: String) {
        update { it.copy(active = pid) }
        file = "produk.md"
        attached = emptySet()
        input = ""
        go(Tab.DATA)
    }

    /** Teks dari bubble mengisi kolom pesan; tidak langsung dikirim. */
    fun receive(text: String) {
        input = if (input.isBlank()) text else input.trimEnd() + "\n" + text
        chatView = 0
        go(Tab.CHAT)
    }

    fun newSession() {
        val p = db.value.current ?: return
        val empty = p.sessions.firstOrNull { it.chat.isEmpty() }
        val s = empty ?: Session(uid(), "Sesi ${p.sessions.size + 1}")
        update { d -> d.edit(p.id) { it.copy(sid = s.id, sessions = if (empty == null) listOf(s) + it.sessions else it.sessions) } }
        attached = emptySet()
        chatView = 0
    }

    /** Pindahkan semua video di Plan. Yang gagal tetap di Plan. */
    fun move(root: String, folder: String) {
        if (moving != null) return
        val marks = db.value.marks
        moving = "Memindahkan..."
        moveResult = null
        viewModelScope.launch {
            val context = getApplication<Application>()
            val failed = mutableListOf<String>()
            try {
                val tree = Uri.parse(root)
                val target = withContext(Dispatchers.IO) { context.draftDir(tree, folder) }
                marks.forEachIndexed { i, m ->
                    moving = "Memindahkan ${i + 1}/${marks.size}..."
                    try {
                        withContext(Dispatchers.IO) { context.moveVideo(m, tree, target) }
                        update { d -> d.copy(marks = d.marks.filterNot { it.uri == m.uri }) }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w("Galeri", "Gagal memindahkan", e)
                        failed += "${m.name}: ${e.message}"
                    }
                }
                moveResult = "${marks.size - failed.size} video dipindahkan ke $folder." +
                    if (failed.isEmpty()) "" else "\nGagal:\n" + failed.joinToString("\n")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("Galeri", "Folder draft gagal", e)
                moveResult = "Gagal menyiapkan folder draft: ${e.message}"
            } finally {
                moving = null
            }
        }
    }

    private fun config() = db.value.let { it.cfgs[it.prov] ?: Config(PRESETS[it.prov]?.second.orEmpty()) }

    suspend fun send() {
        if (busy != null) return
        val d = db.value
        val p = d.current ?: return
        val s = p.session
        val text = input.trim()
        val all = d.filesOf(p)
        val files = all.keys.filter { it in attached && all.getValue(it).isNotBlank() }.map { Attachment(it, all.getValue(it)) }
        if (text.isEmpty() && files.isEmpty()) return
        val user = Message("user", text.ifEmpty { "Buatkan caption dari lampiran ini." }, files)
        val cfg = config()
        busy = p.id to s.id
        chatError = null
        update { db -> db.editSession(p.id, s.id) { it.copy(chat = it.chat + user) } }
        try {
            val format = d.global["format.md"]?.let { "\n\n$it" }.orEmpty()
            val messages = listOf("system" to SYSTEM_PROMPT + format) + history(s.chat + user).map { it.role to apiContent(it) }
            val out = Api.content(Api.chat(cfg, messages)).ifEmpty { error("Jawaban model kosong.") }
            update { db ->
                // Produk atau sesi bisa sudah dihapus saat menunggu.
                if (db.products.none { x -> x.id == p.id && x.sessions.any { it.id == s.id } }) return@update db
                var next = db.editSession(p.id, s.id) {
                    val name = if (text.isNotEmpty() && it.name.matches(Regex("Sesi \\d+"))) text.take(30) else it.name
                    it.copy(name = name, chat = (it.chat + Message("assistant", out, model = cfg.model)).takeLast(40))
                }
                if (next.auto) parseJsonCaptions(out)?.captions?.forEach { next = next.addCaption(p, it, cfg.model) }
                next.remember(text, p.id)
            }
            if (input.trim() == text) input = ""
            attached = emptySet()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            update { db -> db.editSession(p.id, s.id) { it.copy(chat = it.chat.dropLast(1)) } }
            chatError = s.id to (e.message ?: "Tidak diketahui")
        } finally {
            busy = null
        }
    }

    suspend fun testConnection() {
        val id = db.value.prov
        val c = config()
        val start = System.currentTimeMillis()
        val ping = listOf("user" to "ping")
        testing = true
        testResult = "Mengetes..."
        try {
            try {
                Api.chat(c, ping, mapOf("max_tokens" to 5))
            } catch (e: java.io.IOException) {
                val m = e.message.orEmpty()
                if ("max_tokens" !in m && "API 400" !in m) throw e
                Api.chat(c, ping, mapOf("max_completion_tokens" to 50))
            }
            var msg = "Terhubung (${System.currentTimeMillis() - start} ms)"
            if (id == "new") {
                val old = db.value.custom.firstOrNull { x -> db.value.cfgs[x.id]?.let { it.base == c.base && it.model == c.model } == true }
                val x = old ?: CustomProvider(uid(), c.model)
                update {
                    it.copy(
                        custom = if (old == null) it.custom + x else it.custom,
                        cfgs = it.cfgs - "new" + (x.id to c),
                        prov = if (it.prov == "new") x.id else it.prov,
                    )
                }
                msg += ". Disimpan sebagai penyedia \"${x.name}\"."
            }
            testResult = msg
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            testResult = "Gagal: ${e.message}"
        } finally {
            testing = false
        }
    }

    fun launchSend() = viewModelScope.launchUnit { send() }
    fun launchTest() = viewModelScope.launchUnit { testConnection() }
}

private fun CoroutineScope.launchUnit(block: suspend () -> Unit) {
    launch { block() }
}
