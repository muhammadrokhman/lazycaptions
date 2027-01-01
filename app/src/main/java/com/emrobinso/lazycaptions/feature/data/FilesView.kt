package com.emrobinso.lazycaptions.feature.data

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.emrobinso.lazycaptions.MainViewModel
import com.emrobinso.lazycaptions.R
import com.emrobinso.lazycaptions.core.*

private val BAD_CHARS = Regex("[^\\p{L}\\p{N} _.-]")

@Composable
fun FilesView(vm: MainViewModel, db: Db, p: Product) {
    val context = LocalContext.current
    val files = db.filesOf(p)
    val file = if (vm.file in files) vm.file else "produk.md"
    val content = files[file].orEmpty()
    var text by remember(p.id, file, vm.revision) { mutableStateOf(content) }
    val confirm = remember { mutableStateOf<Confirm?>(null) }
    var newDialog by remember { mutableStateOf(false) }
    var iconDialog by remember { mutableStateOf(false) }
    var fullEditor by remember { mutableStateOf(false) }
    fun notify(t: String) { confirm.value = Confirm(t) {} }

    /** Konfirmasi bila isi produk lain akan tertimpa versi global. */
    fun makeGlobal(name: String, value: String, done: () -> Unit) {
        val apply: () -> Unit = { vm.update { it.makeGlobal(name, value) }; vm.revision++; done() }
        val lost = vm.db.value.products.any { x -> x.files[name]?.let { it.isNotBlank() && it != value } == true }
        if (lost) confirm.value = Confirm("Isi $name di produk lain berbeda dan akan diganti versi global. Lanjut?", apply) else apply()
    }

    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching { context.readText(uri) }.onFailure { notify("File tidak bisa dibaca.") }.onSuccess { s ->
            val apply: () -> Unit = { vm.update { it.setFile(p.id, file, s) }; vm.revision++ }
            if (content.isNotBlank()) confirm.value = Confirm("Ganti isi $file dengan file ini?", apply) else apply()
        }
    }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { uri ->
        if (uri != null) runCatching { context.writeText(uri, content) }.onFailure { notify("File gagal ditulis.") }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            files.keys.forEach { f ->
                Chip(db.iconOf(f) + " " + f + (if (db.isGlobal(f)) " · Global" else ""), f == file) { vm.file = f }
            }
            AssistChip(onClick = { newDialog = true }, label = { IconLabel(R.drawable.ic_add, "File") })
        }
        OutlinedTextField(
            value = text,
            onValueChange = { v -> text = v; vm.update { it.setFile(p.id, file, v) } },
            placeholder = { Text("Isi $file") },
            minLines = 12,
            modifier = Modifier.fillMaxWidth(),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = { fullEditor = true }) { IconLabel(R.drawable.ic_edit, "Layar penuh") }
            OutlinedButton(onClick = { importer.launch(arrayOf("text/*", "application/octet-stream")) }) { IconLabel(R.drawable.ic_upload, "Impor .md") }
            OutlinedButton(onClick = { exporter.launch(file) }) { IconLabel(R.drawable.ic_download, "Unduh") }
            OutlinedButton(onClick = { iconDialog = true }) { IconLabel(R.drawable.ic_image, "Ikon") }
            if (file != "produk.md") {
                OutlinedButton(onClick = {
                    confirm.value = Confirm("Hapus $file" + if (db.isGlobal(file)) " dari SEMUA produk?" else "?") {
                        vm.update { d ->
                            if (d.isGlobal(file)) d.copy(global = d.global - file) else d.edit(p.id) { it.copy(files = it.files - file) }
                        }
                        vm.attached -= file
                        vm.file = "produk.md"
                    }
                }) { IconLabel(R.drawable.ic_delete, "Hapus file") }
                CheckRow("Global", db.isGlobal(file)) { on ->
                    if (on) {
                        makeGlobal(file, content) {}
                    } else {
                        confirm.value = Confirm("Jadikan lokal? Setiap produk mendapat salinannya sendiri.") {
                            vm.update { it.makeLocal(file) }
                        }
                    }
                }
            }
        }
    }

    if (fullEditor) {
        // Perubahan langsung tersimpan, sama seperti kolom di layar Data.
        FullForm(file, { fullEditor = false }, { fullEditor = false }, confirm = "Selesai") {
            OutlinedTextField(
                value = text,
                onValueChange = { v -> text = v; vm.update { it.setFile(p.id, file, v) } },
                placeholder = { Text("Isi $file") },
                minLines = 20,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    if (newDialog) {
        var name by remember { mutableStateOf("") }
        var icon by remember { mutableStateOf("📄") }
        var global by remember { mutableStateOf(false) }
        FormDialog("File md baru", { newDialog = false }, {
            val base = name.replace(BAD_CHARS, "").trim().let { if (it.endsWith(".md", true)) it.dropLast(3) else it }.trim()
            if (base.isNotEmpty()) {
                newDialog = false
                val n = "$base.md"
                val same = files.keys.firstOrNull { it.equals(n, true) }
                val done = { vm.update { it.copy(icons = it.icons + (n to icon)) }; vm.file = n }
                when {
                    same != null -> { vm.file = same; notify("$same sudah ada.") }
                    global -> makeGlobal(n, db.products.mapNotNull { it.files[n] }.firstOrNull { it.isNotBlank() }.orEmpty(), done)
                    else -> {
                        vm.update { d -> d.edit(p.id) { it.copy(files = it.files + (n to "")) } }
                        done()
                    }
                }
            }
        }) {
            Field(name, "Nama file, mis. promo", { name = it })
            IconRow(icon) { icon = it }
            CheckRow("Global (dipakai semua produk)", global) { global = it }
        }
    }
    if (iconDialog) {
        var icon by remember { mutableStateOf(db.iconOf(file)) }
        FormDialog("Ikon $file", { iconDialog = false }, {
            vm.update { it.copy(icons = it.icons + (file to icon)) }
            iconDialog = false
        }) { IconRow(icon) { icon = it } }
    }
    ConfirmHost(confirm)
}
