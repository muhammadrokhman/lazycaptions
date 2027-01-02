package com.emrobinso.lazycaptions.feature.galeri

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.emrobinso.lazycaptions.MainViewModel
import com.emrobinso.lazycaptions.R
import com.emrobinso.lazycaptions.core.*
import java.time.ZoneId
import kotlinx.coroutines.CancellationException

private const val RW = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
private const val DRAFT_ROOT_ID = "primary:shopeevideo"

private fun Context.keep(uri: Uri) = contentResolver.takePersistableUriPermission(uri, RW)

private fun Context.canWrite(uri: String) =
    contentResolver.persistedUriPermissions.any { it.uri.toString() == uri && it.isWritePermission }

@Composable
fun GaleriScreen(vm: MainViewModel, db: Db) {
    var playing by remember { mutableStateOf<Pair<String, String>?>(null) } // uri ke nama
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Segmented(listOf("Galeri", "Plan (${db.marks.size})"), vm.galleryView) { vm.galleryView = it }
        val onPlay = { uri: String, name: String -> playing = uri to name }
        if (vm.galleryView == 0) {
            val p = db.current
            if (p == null) Message("Pilih produk di tab Produk untuk membuka galerinya.")
            else key(p.id) { Gallery(vm, db, p, onPlay) }
        } else {
            Plan(vm, db, onPlay)
        }
    }
    playing?.let { (uri, name) -> VideoPlayer(Uri.parse(uri), name) { playing = null } }
}

@Composable
private fun Message(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(text) }
}

@Composable
private fun Gallery(vm: MainViewModel, db: Db, p: Product, onPlay: (String, String) -> Unit) {
    val context = LocalContext.current
    val folder = db.folders[p.id]
    var round by remember { mutableStateOf(0) }
    var videos by remember { mutableStateOf<List<Video>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try {
                context.keep(uri)
                videos = null
                vm.update { it.copy(folders = it.folders + (p.id to uri.toString())) }
                round++
            } catch (e: SecurityException) {
                error = "Akses folder ditolak."
            }
        }
    }
    LaunchedEffect(folder, round) {
        if (folder == null) return@LaunchedEffect
        videos = null
        error = null
        try {
            val found = context.listVideos(Uri.parse(folder))
            // Jangan pangkas tanda selagi pemindahan berjalan.
            if (vm.moving == null) vm.update { d -> d.pruneMarks(folder, found.mapTo(HashSet()) { it.uri.toString() }) }
            videos = found
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = "Folder tidak bisa dibaca. Pilih ulang foldernya."
        }
    }

    if (folder == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            OutlinedButton(onClick = { picker.launch(null) }) { IconLabel(R.drawable.ic_add, "Tambah folder") }
        }
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(onClick = { round++ }) { IconLabel(R.drawable.ic_refresh, "Refresh") }
        OutlinedButton(onClick = { picker.launch(null) }) { Text("Ganti folder") }
    }
    val list = videos
    val message = error
    when {
        message != null -> Message(message)
        list == null -> Message("Memuat...")
        list.isEmpty() -> Message("Tidak ada video di folder ini.")
        else -> {
            val marked = db.marks.mapTo(HashSet()) { it.uri }
            LazyVerticalGrid(
                GridCells.Fixed(3), Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(list, key = { it.uri.toString() }) { v ->
                    val uri = v.uri.toString()
                    Column {
                        CoverImage(v.uri, Modifier.fillMaxWidth().clickable { onPlay(uri, v.name) })
                        Text(v.name, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        FilterChip(
                            selected = uri in marked,
                            enabled = vm.moving == null,
                            onClick = { vm.update { it.toggleMark(Mark(p.id, folder, uri, v.name)) } },
                            label = { Text(if (uri in marked) "Ditandai" else "Tandai", maxLines = 1) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

/** Cover potret 9:16, dipotong di tengah. */
@Composable
private fun CoverImage(uri: Uri, modifier: Modifier) {
    val context = LocalContext.current
    val cover by produceState<Cover?>(null, uri) { value = context.cover(uri) }
    Box(modifier.aspectRatio(9f / 16f).background(MaterialTheme.colorScheme.surfaceVariant)) {
        cover?.image?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        cover?.millis?.takeIf { it > 0 }?.let {
            Text(
                clock(it), color = Color.White, style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp)
                    .background(Color.Black.copy(alpha = 0.6f)).padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun ColumnScope.Plan(vm: MainViewModel, db: Db, onPlay: (String, String) -> Unit) {
    val context = LocalContext.current
    val confirm = remember { mutableStateOf<Confirm?>(null) }
    fun notify(t: String) { confirm.value = Confirm(t) {} }

    fun ask(root: String) {
        val target = draftName(System.currentTimeMillis(), ZoneId.systemDefault())
        confirm.value = Confirm("Pindahkan ${db.marks.size} video ke shopeevideo/$target?") { vm.move(root, target) }
    }
    val rootPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            if (!DocumentsContract.getTreeDocumentId(uri).equals(DRAFT_ROOT_ID, true)) {
                notify("Pilih folder shopeevideo di penyimpanan internal (buat bila belum ada).")
            } else {
                try {
                    context.keep(uri)
                    vm.update { it.copy(draftRoot = uri.toString()) }
                    ask(uri.toString())
                } catch (e: SecurityException) {
                    notify("Akses folder ditolak.")
                }
            }
        }
    }

    val progress = vm.moving
    Button(
        enabled = db.marks.isNotEmpty() && progress == null,
        onClick = {
            val root = db.draftRoot
            if (root != null && context.canWrite(root)) {
                ask(root)
            } else {
                rootPicker.launch(DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", DRAFT_ROOT_ID))
            }
        },
        modifier = Modifier.fillMaxWidth(),
    ) { Text(progress ?: "Pindahkan (${db.marks.size})") }
    vm.moveResult?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    if (db.marks.isEmpty()) {
        Message("Belum ada video yang ditandai.")
    } else {
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(db.marks, key = { it.uri }) { m ->
                Row(
                    Modifier.fillMaxWidth().clickable { onPlay(m.uri, m.name) },
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    CoverImage(Uri.parse(m.uri), Modifier.width(54.dp))
                    Column(Modifier.weight(1f)) {
                        Text(m.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(
                            db.products.firstOrNull { it.id == m.pid }?.name ?: "(produk dihapus)",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    IconButton(enabled = progress == null, onClick = { vm.update { it.toggleMark(m) } }) {
                        Icon(painterResource(R.drawable.ic_close), "Keluarkan dari Plan")
                    }
                }
            }
        }
    }
    ConfirmHost(confirm)
}
