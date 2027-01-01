package com.emrobinso.lazycaptions.feature.data

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.emrobinso.lazycaptions.MainViewModel
import com.emrobinso.lazycaptions.R
import com.emrobinso.lazycaptions.core.*

@Composable
fun PromptsView(vm: MainViewModel, db: Db, p: Product) {
    val list = db.visiblePrompts(p.id)
    val confirm = remember { mutableStateOf<Confirm?>(null) }
    var editing by remember { mutableStateOf<Prompt?>(null) } // id kosong = baru
    fun notify(t: String) { confirm.value = Confirm(t) {} }
    fun replace(d: Db, x: Prompt) = d.copy(prompts = d.prompts.map { if (it.id == x.id) x else it })

    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Column {
                Button(onClick = { editing = Prompt("", "") }) { IconLabel(R.drawable.ic_add, "Tambah prompt") }
                Text("Favorit ${list.count { it.fav }}/3. Prompt terkirim otomatis masuk ke sini.")
            }
        }
        items(list.sortedByDescending { it.fav }, key = { it.id }) { x ->
            Card {
                Column(Modifier.fillMaxWidth().padding(10.dp)) {
                    Text(x.icon + " " + promptName(x) + if (x.global) " · Global" else "", style = MaterialTheme.typography.titleSmall)
                    Text(x.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    FlowRow {
                        TextButton(onClick = {
                            val next = replace(vm.db.value, x.copy(fav = !x.fav))
                            if (!x.fav && !next.favoritesFit()) notify("Favorit maksimal 3. Lepas satu dulu.") else vm.update { next }
                        }) { IconLabel(if (x.fav) R.drawable.ic_star else R.drawable.ic_star_off, "Favorit") }
                        TextButton(onClick = { editing = x }) { IconLabel(R.drawable.ic_edit, "Ubah") }
                        TextButton(onClick = {
                            confirm.value = Confirm("Hapus prompt ini" + if (x.global) " dari SEMUA produk?" else "?") {
                                vm.update { d -> d.copy(prompts = d.prompts.filterNot { it.id == x.id }) }
                            }
                        }) { IconLabel(R.drawable.ic_delete, "Hapus") }
                    }
                }
            }
        }
    }

    editing?.let { x ->
        var name by remember(x.id) { mutableStateOf(x.name) }
        var text by remember(x.id) { mutableStateOf(x.text) }
        var icon by remember(x.id) { mutableStateOf(x.icon) }
        var global by remember(x.id) { mutableStateOf(x.global) }
        FullForm(if (x.id.isEmpty()) "Prompt baru" else "Ubah prompt", { editing = null }, {
            val t = text.trim()
            if (t.isNotEmpty()) {
                editing = null
                val d = vm.db.value
                val duplicate = d.prompts.any { it.id != x.id && norm(it.text) == norm(t) && (global || it.global || it.pid == p.id) }
                if (duplicate) {
                    notify("Prompt yang sama sudah ada.")
                } else {
                    val n = Prompt(
                        x.id.ifEmpty { uid() }, t, name.filterNot { it.isWhitespace() }, icon,
                        global, x.fav, if (global) null else p.id,
                    )
                    var next = if (x.id.isEmpty()) d.copy(prompts = listOf(n) + d.prompts) else replace(d, n)
                    if (!next.favoritesFit()) {
                        next = replace(next, n.copy(fav = false))
                        notify("Favorit dilepas karena sudah ada 3.")
                    }
                    vm.update { next }
                }
            }
        }) {
            Field(name, "Identitas (${camel(text).ifEmpty { "otomatis dari 4 kata pertama" }})", { name = it })
            Field(text, "Isi prompt", { text = it }, lines = 4)
            IconRow(icon) { icon = it }
            CheckRow("Global (dipakai semua produk)", global) { global = it }
        }
    }
    ConfirmHost(confirm)
}
