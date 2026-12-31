package com.emrobinso.lazycaptions.feature.posting

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.emrobinso.lazycaptions.MainViewModel
import com.emrobinso.lazycaptions.core.*

@Composable
fun MixDialog(vm: MainViewModel, db: Db, pid: String, mix: Mix?, shop: String, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val all = db.links.filter { it.pid == pid }
    var picked by remember { mutableStateOf(mix?.ids.orEmpty().filter { id -> all.any { it.id == id } }) }
    var shops by remember { mutableStateOf(if (shop.isEmpty()) emptySet() else setOf(shop)) }
    var variants by remember { mutableStateOf(emptySet<String>()) }
    var name by remember { mutableStateOf(mix?.name.orEmpty()) }
    var message by remember { mutableStateOf("") }
    val shown = all.filter { (shops.isEmpty() || it.shop in shops) && (variants.isEmpty() || it.varian in variants) }

    FormDialog("Racik link · ${picked.size}/6", onDismiss, {
        if (picked.isEmpty()) {
            message = "Pilih minimal 1 link."
        } else {
            val auto = picked.mapNotNull { id -> all.firstOrNull { it.id == id }?.shop }.distinct().joinToString(" + ") + " - ${picked.size} link"
            val n = Mix(mix?.id ?: uid(), pid, name.trim().ifEmpty { auto }, picked)
            vm.update { d -> d.copy(mixes = if (mix == null) listOf(n) + d.mixes else d.mixes.map { if (it.id == n.id) n else it }) }
            onSaved()
        }
    }, confirm = "Simpan racikan") {
        Field(name, "Nama racikan (otomatis bila kosong)", { name = it })
        Text("Toko")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            all.map { it.shop }.distinct().forEach { s -> Chip(s, s in shops) { shops = if (s in shops) shops - s else shops + s } }
        }
        Text("Varian")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            all.map { it.varian }.filter { it.isNotEmpty() }.distinct().forEach { v ->
                Chip(v, v in variants) { variants = if (v in variants) variants - v else variants + v }
            }
        }
        Row {
            TextButton(onClick = { picked = (picked + shown.map { it.id }).distinct().take(6) }) { Text("Isi otomatis") }
            TextButton(onClick = { picked = emptyList() }) { Text("Kosongkan") }
        }
        if (message.isNotEmpty()) Text(message, color = MaterialTheme.colorScheme.error)
        shown.forEach { l ->
            val k = picked.indexOf(l.id)
            OutlinedButton(onClick = {
                message = ""
                when {
                    k >= 0 -> picked = picked - l.id
                    picked.size < 6 -> picked = picked + l.id
                    else -> message = "Sudah 6 link. Lepas satu dulu."
                }
            }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth()) {
                    Text((if (k < 0) "＋ " else "${k + 1}. ") + l.shop + if (l.varian.isEmpty()) "" else " · ${l.varian}")
                    Text(l.url, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
