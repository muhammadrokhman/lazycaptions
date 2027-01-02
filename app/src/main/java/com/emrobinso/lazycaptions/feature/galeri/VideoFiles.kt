package com.emrobinso.lazycaptions.feature.galeri

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.util.Log
import android.util.LruCache
import com.emrobinso.lazycaptions.core.Mark
import com.emrobinso.lazycaptions.core.uniqueName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class Video(val uri: Uri, val name: String)

private data class Entry(val id: String, val name: String, val mime: String, val size: Long)

/** Melempar exception bila folder tidak bisa dibaca, agar tidak dikira kosong. */
private fun Context.children(tree: Uri, parentId: String): List<Entry> {
    val uri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentId)
    val columns = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE, Document.COLUMN_SIZE)
    val cursor = contentResolver.query(uri, columns, null, null, null) ?: error("Folder tidak bisa dibaca")
    return cursor.use { c ->
        buildList {
            while (c.moveToNext()) add(Entry(c.getString(0), c.getString(1).orEmpty(), c.getString(2).orEmpty(), c.getLong(3)))
        }
    }
}

suspend fun Context.listVideos(tree: Uri): List<Video> = withContext(Dispatchers.IO) {
    children(tree, DocumentsContract.getTreeDocumentId(tree))
        .filter { it.mime.startsWith("video/") }
        .sortedBy { it.name.lowercase() }
        .map { Video(DocumentsContract.buildDocumentUriUsingTree(tree, it.id), it.name) }
}

class Cover(val image: Bitmap?, val millis: Long)

private val covers = object : LruCache<String, Cover>(24 * 1024) {
    override fun sizeOf(key: String, value: Cover) = (value.image?.byteCount ?: 0) / 1024 + 1
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
private val decoder = Dispatchers.IO.limitedParallelism(3)

suspend fun Context.cover(uri: Uri): Cover = covers.get(uri.toString()) ?: withContext(decoder) {
    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(this@cover, uri)
        val millis = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        val frame = retriever.getFrameAtTime(0)?.let {
            val scale = 360f / maxOf(it.width, 1)
            if (scale < 1f) Bitmap.createScaledBitmap(it, 360, maxOf((it.height * scale).toInt(), 1), true) else it
        }
        Cover(frame, millis).also { covers.put(uri.toString(), it) }
    } catch (e: RuntimeException) {
        Log.w("Galeri", "Cover tidak terbaca", e)
        Cover(null, 0L)
    } finally {
        retriever.release()
    }
}

/** Folder draft di dalam shopeevideo; dibuat bila belum ada. */
fun Context.draftDir(root: Uri, name: String): Uri {
    val rootId = DocumentsContract.getTreeDocumentId(root)
    val found = children(root, rootId).firstOrNull { it.name.equals(name, true) }
    if (found != null) {
        require(found.mime == Document.MIME_TYPE_DIR) { "$name sudah ada tetapi bukan folder" }
        return DocumentsContract.buildDocumentUriUsingTree(root, found.id)
    }
    val parent = DocumentsContract.buildDocumentUriUsingTree(root, rootId)
    return DocumentsContract.createDocument(contentResolver, parent, Document.MIME_TYPE_DIR, name)
        ?: error("Folder $name tidak bisa dibuat")
}

private fun Context.sizeOf(uri: Uri): Long =
    contentResolver.query(uri, arrayOf(Document.COLUMN_SIZE), null, null, null)?.use {
        if (it.moveToFirst()) it.getLong(0) else null
    } ?: error("Video asal tidak ditemukan")

/** Beri tahu di langkah mana gagalnya, beserta jenis exception. */
private inline fun <T> step(name: String, block: () -> T): T = try {
    block()
} catch (e: Exception) {
    throw java.io.IOException("gagal $name (${e.javaClass.simpleName}: ${e.message})", e)
}

/** Pindahkan satu video. File asal hanya hilang bila salinan di tujuan sudah utuh. */
fun Context.moveVideo(mark: Mark, root: Uri, target: Uri) {
    val source = Uri.parse(mark.uri)
    val tree = Uri.parse(mark.folder)
    val targetId = DocumentsContract.getDocumentId(target)
    require(DocumentsContract.getTreeDocumentId(tree) != targetId) { "Video sudah ada di folder draft" }
    require(canWrite(mark.folder)) { "Tidak ada izin tulis di folder sumber; pilih ulang lewat Ganti folder" }
    val size = step("membaca video asal") { sizeOf(source) }
    val names = step("membaca folder draft") { children(root, targetId).map { it.name } }
    val name = uniqueName(mark.name, names)

    // Pindah langsung (tanpa menyalin) bila nama tidak bentrok dan penyedia mendukung.
    if (name == mark.name) {
        val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        try {
            if (DocumentsContract.moveDocument(contentResolver, source, parent, target) != null) return
        } catch (e: Exception) {
            Log.w("Galeri", "Pindah langsung gagal, menyalin", e)
        }
    }

    val mime = contentResolver.getType(source) ?: "video/mp4"
    val copy = step("membuat file tujuan") {
        DocumentsContract.createDocument(contentResolver, target, mime, name) ?: error("ditolak")
    }
    var done = false
    try {
        val copied = step("menyalin") {
            val input = contentResolver.openInputStream(source) ?: error("video asal tidak bisa dibuka")
            input.use { i -> (contentResolver.openOutputStream(copy) ?: error("tujuan tidak bisa ditulis")).use { o -> i.copyTo(o) } }
        }
        check(size <= 0 || copied == size) { "Salinan tidak utuh" }
        step("menghapus file asal") { check(DocumentsContract.deleteDocument(contentResolver, source)) { "ditolak" } }
        done = true
    } finally {
        if (!done) {
            try {
                // Salinan dibuang hanya bila file asal masih ada.
                sizeOf(source)
                DocumentsContract.deleteDocument(contentResolver, copy)
            } catch (e: Exception) {
                Log.w("Galeri", "Salinan dibiarkan", e)
            }
        }
    }
}
