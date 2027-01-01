package com.emrobinso.lazycaptions.feature.data

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.emrobinso.lazycaptions.MainViewModel
import com.emrobinso.lazycaptions.R
import com.emrobinso.lazycaptions.Tab
import com.emrobinso.lazycaptions.core.*
import com.emrobinso.lazycaptions.feature.posting.MixDialog

@Composable
fun LinksView(vm: MainViewModel, db: Db, p: Product) {
    val list = db.links.filter { it.pid == p.id }
    val confirm = remember { mutableStateOf<Confirm?>(null) }
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Link?>(null) }
    var mixShop by remember { mutableStateOf<String?>(null) } // "" = semua toko

    fun startMix(shop: String) {
        if (list.isEmpty()) confirm.value = Confirm("Belum ada link. Tempel dulu di Data → Link.") {} else mixShop = shop
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { adding = true }) { IconLabel(R.drawable.ic_add, "Tempel link") }
            OutlinedButton(onClick = { startMix("") }) { IconLabel(R.drawable.ic_mix, "Racik link") }
        }
        Text("${list.size} link tersimpan. Link tidak dikirim ke AI.", style = MaterialTheme.typography.bodySmall)
        list.groupBy { it.shop }.forEach { (shop, group) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("$shop · ${group.size} link", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                TextButton(onClick = { startMix(shop) }) { Text("Racik toko ini") }
            }
            group.forEach { l ->
                Card {
                    Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(l.varian.ifEmpty { "Tanpa label" })
                            Text(l.url, style = MaterialTheme.typography.bodySmall)
                        }
                        OverflowMenu(listOf(
                            MenuAction(R.drawable.ic_edit, "Ubah") { editing = l },
                            MenuAction(R.drawable.ic_delete, "Hapus") {
                                confirm.value = Confirm("Hapus link ini? Link juga dikeluarkan dari racikan.") { vm.update { it.deleteLink(l.id) } }
                            },
                        ))
                    }
                }
            }
        }
    }

    if (adding) {
        val shops = list.map { it.shop }.distinct()
        var text by remember { mutableStateOf("") }
        var shop by remember { mutableStateOf(db.lastShop.ifEmpty { shops.firstOrNull().orEmpty() }) }
        var varian by remember { mutableStateOf("") }
        val parsed = parseLinks(text, list.map { it.url }.toSet())
        FullForm("Tempel link", { adding = false }, {
            if (parsed.urls.isNotEmpty()) {
                val s = shop.trim().ifEmpty { "Tanpa toko" }
                vm.update { d -> d.copy(links = d.links + parsed.urls.map { Link(uid(), p.id, it, s, varian.trim()) }, lastShop = s) }
                adding = false
            }
        }) {
            Field(text, "Satu link per baris", { text = it }, lines = 5)
            Text(
                "${parsed.urls.size} link baru" +
                    (if (parsed.duplicates > 0) " · ${parsed.duplicates} duplikat dilewati" else "") +
                    (if (parsed.invalid > 0) " · ${parsed.invalid} baris bukan link" else ""),
                style = MaterialTheme.typography.bodySmall,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { shops.forEach { n -> Chip(n, n == shop) { shop = n } } }
            Field(shop, "Nama toko", { shop = it })
            Field(varian, "Label / varian (opsional)", { varian = it })
        }
    }
    editing?.let { l ->
        var url by remember(l.id) { mutableStateOf(l.url) }
        var shop by remember(l.id) { mutableStateOf(l.shop) }
        var varian by remember(l.id) { mutableStateOf(l.varian) }
        var error by remember(l.id) { mutableStateOf("") }
        FormDialog("Ubah link", { editing = null }, {
            val u = url.trim()
            when {
                u.isEmpty() -> Unit
                list.any { it.id != l.id && it.url == u } -> error = "Link ini sudah ada."
                else -> {
                    val n = l.copy(url = u, shop = shop.trim().ifEmpty { "Tanpa toko" }, varian = varian.trim())
                    vm.update { d -> d.copy(links = d.links.map { if (it.id == l.id) n else it }) }
                    editing = null
                }
            }
        }) {
            Field(url, "Link", { url = it })
            Field(shop, "Toko", { shop = it })
            Field(varian, "Label / varian", { varian = it })
            if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
        }
    }
    mixShop?.let { shop ->
        MixDialog(vm, db, p.id, null, shop, onDismiss = { mixShop = null }) {
            mixShop = null
            vm.postView = 1
            vm.capProd = p.id
            vm.go(Tab.POSTING)
        }
    }
    ConfirmHost(confirm)
}
