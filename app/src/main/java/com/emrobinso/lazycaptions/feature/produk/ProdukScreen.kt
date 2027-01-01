package com.emrobinso.lazycaptions.feature.produk

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.emrobinso.lazycaptions.R
import com.emrobinso.lazycaptions.MainViewModel
import com.emrobinso.lazycaptions.core.*
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Potong persegi, maks 400 px, JPEG 75, sebagai data URL (sama dengan versi HTML). */
private fun squareDataUrl(context: Context, uri: Uri): String {
    val src: Bitmap = if (Build.VERSION.SDK_INT >= 28) {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { d, info, _ ->
            d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val min = minOf(info.size.width, info.size.height)
            if (min > 800) d.setTargetSampleSize(min / 400)
        }
    } else {
        context.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it)!! }
    }
    val s = minOf(src.width, src.height)
    val size = minOf(400, s)
    val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    canvas.drawColor(android.graphics.Color.WHITE)
    val x = (src.width - s) / 2
    val y = (src.height - s) / 2
    canvas.drawBitmap(src, Rect(x, y, x + s, y + s), Rect(0, 0, size, size), null)
    val bytes = ByteArrayOutputStream().also { out.compress(Bitmap.CompressFormat.JPEG, 75, it) }.toByteArray()
    return "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
}

@Composable
private fun DataUrlImage(url: String, name: String, modifier: Modifier) {
    val bitmap = remember(url) {
        try {
            val b = Base64.decode(url.substringAfter(','), Base64.DEFAULT)
            BitmapFactory.decodeByteArray(b, 0, b.size)?.asImageBitmap()
        } catch (e: IllegalArgumentException) {
            null
        }
    }
    if (bitmap != null) Image(bitmap, name, modifier) else Text(name, modifier)
}

@Composable
fun ProdukScreen(vm: MainViewModel, db: Db) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val confirm = remember { mutableStateOf<Confirm?>(null) }
    var nameFor by remember { mutableStateOf<String?>(null) } // "" = produk baru
    var name by remember { mutableStateOf("") }
    var imgFor by remember { mutableStateOf<String?>(null) }
    fun notify(t: String) { confirm.value = Confirm(t) {} }

    fun io(failure: String, block: suspend () -> Unit) {
        scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify(failure)
            }
        }
    }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val pid = imgFor
        if (uri != null && pid != null) io("Gambar tidak bisa dibaca.") {
            val data = withContext(Dispatchers.IO) { squareDataUrl(context, uri) }
            vm.update { d -> d.edit(pid) { it.copy(img = data) } }
        }
    }
    val backup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) io("Cadangan gagal ditulis.") {
            val text = Codec.backup(vm.db.value)
            withContext(Dispatchers.IO) { context.writeText(uri, text) }
        }
    }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) io("File cadangan tidak valid.") {
            val text = withContext(Dispatchers.IO) { context.readText(uri) }
            val next = Codec.restore(vm.db.value, text)
            confirm.value = Confirm("Ganti semua produk dan prompt dengan isi cadangan?") {
                vm.update { next }
                vm.capProd = ""
                vm.revision++
            }
        }
    }

    fun actions(p: Product) = listOfNotNull(
        MenuAction(R.drawable.ic_image, if (p.img == null) "Tambah gambar" else "Ganti gambar") {
            imgFor = p.id
            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        p.img?.let {
            MenuAction(R.drawable.ic_block, "Hapus gambar") {
                confirm.value = Confirm("Hapus gambar \"${p.name}\"?") { vm.update { d -> d.edit(p.id) { it.copy(img = null) } } }
            }
        },
        MenuAction(R.drawable.ic_edit, "Ubah nama") { nameFor = p.id; name = p.name },
        MenuAction(R.drawable.ic_delete, "Hapus produk") {
            confirm.value = Confirm("Hapus \"${p.name}\" beserta data, chat, prompt lokal, caption, dan linknya?") {
                vm.update { it.deleteProduct(p.id) }
            }
        },
    )

    LazyVerticalGrid(
        columns = GridCells.Fixed(if (db.grid) 2 else 1),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Segmented(listOf("List", "Grid"), if (db.grid) 1 else 0, listOf(R.drawable.ic_list, R.drawable.ic_grid)) { i ->
                    vm.update { it.copy(grid = i == 1) }
                }
                Button(onClick = { nameFor = ""; name = "" }) { IconLabel(R.drawable.ic_add, "Tambah produk") }
                if (db.products.isEmpty()) Text("Belum ada produk. Tambah dulu untuk membuka Data dan Chat.")
            }
        }
        items(db.products, key = { it.id }) { p ->
            val img = p.img
            val title = (if (p.id == db.active) "● " else "") + p.name
            Card(onClick = { vm.openProduct(p.id) }) {
                if (db.grid) {
                    if (img != null) DataUrlImage(img, p.name, Modifier.fillMaxWidth().aspectRatio(1f))
                    Row(Modifier.fillMaxWidth().padding(start = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(title, Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        OverflowMenu(actions(p))
                    }
                } else {
                    Row(Modifier.fillMaxWidth().padding(start = 10.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (img != null) DataUrlImage(img, p.name, Modifier.padding(end = 8.dp).size(44.dp))
                        Text(title, Modifier.weight(1f))
                        OverflowMenu(actions(p))
                    }
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { backup.launch("cadangan-caption.json") }) { IconLabel(R.drawable.ic_download, "Cadangkan") }
                OutlinedButton(onClick = { restore.launch(arrayOf("*/*")) }) { IconLabel(R.drawable.ic_upload, "Pulihkan") }
            }
        }
    }

    nameFor?.let { id ->
        FormDialog(if (id.isEmpty()) "Nama produk baru" else "Ubah nama produk", { nameFor = null }, {
            val n = name.trim()
            if (n.isNotEmpty()) {
                nameFor = null
                if (id.isEmpty()) {
                    vm.update { it.addProduct(n) }
                    vm.db.value.active?.let(vm::openProduct)
                } else {
                    vm.update { d -> d.edit(id) { it.copy(name = n) } }
                }
            }
        }) { Field(name, "Nama", { name = it }) }
    }
    ConfirmHost(confirm)
}
