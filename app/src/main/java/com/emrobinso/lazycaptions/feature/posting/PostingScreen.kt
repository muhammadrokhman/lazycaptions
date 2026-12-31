package com.emrobinso.lazycaptions.feature.posting

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.emrobinso.lazycaptions.MainViewModel
import com.emrobinso.lazycaptions.core.*

@Composable
private fun ProductPicker(options: Map<String, String>, selected: String, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) { Text((options[selected] ?: "Semua produk") + " ▾") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            (mapOf("" to "Semua produk") + options).forEach { (id, n) ->
                DropdownMenuItem(text = { Text(n) }, onClick = { open = false; onSelect(id) })
            }
        }
    }
}

@Composable
fun PostingScreen(vm: MainViewModel, db: Db) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Segmented(listOf("📝 Caption", "🔗 Link"), vm.postView) { vm.postView = it }
        if (vm.postView == 0) CaptionList(vm, db) else MixList(vm, db)
    }
}

@Composable
private fun CaptionList(vm: MainViewModel, db: Db) {
    val names = db.captions.associate { c -> c.pid to (db.products.firstOrNull { it.id == c.pid }?.name ?: c.pname) }
    val prod = vm.capProd.takeIf { it in names }.orEmpty()
    var status by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var viewing by remember { mutableStateOf<Caption?>(null) }
    val list = db.captions.filter {
        (prod.isEmpty() || it.pid == prod) && (status.isEmpty() || it.status == status) && it.text.contains(query, ignoreCase = true)
    }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ProductPicker(names, prod) { vm.capProd = it }
                Field(query, "🔍 Cari caption", { query = it })
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (mapOf("" to "Semua") + STATUS).forEach { (k, v) -> Chip(v, status == k) { status = k } }
                }
                CheckRow("Simpan otomatis dari chat", db.auto) { on -> vm.update { it.copy(auto = on) } }
                if (list.isEmpty()) Text("Belum ada caption di sini.")
            }
        }
        items(list, key = { it.id }) { c ->
            Card {
                Column(Modifier.fillMaxWidth().padding(10.dp)) {
                    Text(
                        listOf(STATUS[c.status].orEmpty(), names[c.pid].orEmpty(), c.sudut).filter { it.isNotEmpty() }.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Counter(c.text)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CopyButton { c.text }
                        OutlinedButton(onClick = { viewing = c }) { Text("Lihat / status") }
                    }
                }
            }
        }
    }
    viewing?.let { c -> CaptionDialog(vm, c) { viewing = null } }
}

@Composable
private fun MixList(vm: MainViewModel, db: Db) {
    val prod = vm.capProd.takeIf { id -> db.products.any { it.id == id } }.orEmpty()
    val target = db.products.firstOrNull { it.id == prod.ifEmpty { db.active.orEmpty() } }
    var editing by remember { mutableStateOf<Pair<String, Mix?>?>(null) }
    val confirm = remember { mutableStateOf<Confirm?>(null) }
    val list = db.mixes.filter { prod.isEmpty() || it.pid == prod }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Column {
                ProductPicker(db.products.associate { it.id to it.name }, prod) { vm.capProd = it }
                if (target != null) Button(onClick = {
                    if (db.links.none { it.pid == target.id }) {
                        confirm.value = Confirm("Belum ada link. Tempel dulu di Data → Link.") {}
                    } else {
                        editing = target.id to null
                    }
                }) { Text("🧪 Racik baru · ${target.name}") }
                if (list.isEmpty()) Text("Belum ada racikan link.")
            }
        }
        items(list, key = { it.id }) { m ->
            Card {
                Column(Modifier.fillMaxWidth().padding(10.dp)) {
                    val shops = m.ids.mapNotNull { id -> db.links.firstOrNull { it.id == id }?.shop }.distinct()
                    Text(m.name, style = MaterialTheme.typography.titleSmall)
                    Text(
                        "${m.ids.size} link · ${shops.joinToString()} · ${db.products.firstOrNull { it.id == m.pid }?.name.orEmpty()}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CopyButton("Salin link") { db.mixText(m) }
                        OutlinedButton(onClick = { editing = m.pid to m }) { Text("Ubah") }
                        OutlinedButton(onClick = {
                            confirm.value = Confirm("Hapus racikan \"${m.name}\"? Link di bank link tetap ada.") {
                                vm.update { d -> d.copy(mixes = d.mixes.filterNot { it.id == m.id }) }
                            }
                        }) { Text("Hapus") }
                    }
                }
            }
        }
    }
    editing?.let { (pid, m) -> MixDialog(vm, db, pid, m, "", { editing = null }) { editing = null } }
    ConfirmHost(confirm)
}
