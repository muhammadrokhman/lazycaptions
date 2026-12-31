package com.emrobinso.lazycaptions.feature.chat

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.emrobinso.lazycaptions.MainViewModel
import com.emrobinso.lazycaptions.core.*
import com.emrobinso.lazycaptions.feature.posting.CaptionDialog

@Composable
fun ChatScreen(vm: MainViewModel, db: Db) {
    val p = db.current ?: return
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Segmented(listOf("💬 Chat", "🗂️ Sesi"), vm.chatView) { vm.chatView = it }
        if (vm.chatView == 0) Talk(vm, db, p) else Sessions(vm, p)
    }
}

@Composable
private fun ColumnScope.Talk(vm: MainViewModel, db: Db, p: Product) {
    val s = p.session
    val waiting = vm.busy == (p.id to s.id)
    val state = rememberLazyListState()
    var viewing by remember { mutableStateOf<Caption?>(null) }
    LaunchedEffect(s.id, s.chat.size) { if (s.chat.isNotEmpty()) state.scrollToItem(s.chat.lastIndex, Int.MAX_VALUE / 2) }

    LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = state, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (s.chat.isEmpty()) item { Text("Pilih lampiran, lalu tulis permintaan. Prompt favorit muncul sebagai tombol.") }
        items(s.chat) { m -> Bubble(vm, db, p, m) { viewing = it } }
        if (waiting) item { Text("Mengetik...") }
        vm.chatError?.takeIf { it.first == s.id }?.let { e ->
            item { Text("Gagal: ${e.second}", color = MaterialTheme.colorScheme.error) }
        }
    }
    val favs = db.visiblePrompts(p.id).filter { it.fav }
        .ifEmpty { listOf(Prompt("default", "Buatkan 3 caption dengan sudut berbeda.", icon = "⚡")) }
    ChipStrip { favs.forEach { x -> Chip(x.icon + " " + promptName(x)) { vm.input = x.text } } }
    val files = db.filesOf(p)
    val names = files.keys.filter { it != "format.md" }
    val every = names.all { it in vm.attached }
    ChipStrip {
        Chip("📎 Semua", every) { vm.attached = if (every) emptySet() else names.toSet() }
        names.forEach { f ->
            Chip(db.iconOf(f) + " " + f, f in vm.attached) { vm.attached = if (f in vm.attached) vm.attached - f else vm.attached + f }
        }
    }
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = vm.input, onValueChange = { vm.input = it },
            placeholder = { Text("Tulis pesan...") }, maxLines = 4, modifier = Modifier.weight(1f),
        )
        Button(onClick = { vm.launchSend() }, enabled = vm.busy == null) { Text("Kirim") }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = vm::newSession) { Text("＋ Sesi baru") }
        // taksiran kasar: 4 karakter = 1 token
        val tokens = s.chat.takeLast(9).sumOf { apiContent(it).length } / 4
        Text("${s.name} · riwayat ±$tokens token", style = MaterialTheme.typography.bodySmall, maxLines = 1)
    }
    viewing?.let { c -> CaptionDialog(vm, c) { viewing = null } }
}

@Composable
private fun ChipStrip(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), content = content)
}

@Composable
private fun Bubble(vm: MainViewModel, db: Db, p: Product, m: Message, onView: (Caption) -> Unit) {
    val user = m.role == "user"
    val parsed = remember(m.text) { if (user) null else parseJsonCaptions(m.text) }
    val captions = remember(m.text) { if (user) emptyList() else parsed?.captions ?: captionLines(m.text) }
    Card(
        Modifier.fillMaxWidth().padding(start = if (user) 40.dp else 0.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (user) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SelectionContainer { Text(parsed?.rest ?: m.text) }
            if (m.files.isNotEmpty()) Text("📎 " + m.files.joinToString { it.name }, style = MaterialTheme.typography.bodySmall)
            captions.forEach { c ->
                val saved = db.findCaption(p.id, c.text)
                HorizontalDivider()
                Text(c.text)
                Counter(c.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CopyButton { c.text }
                    Button(onClick = { vm.update { it.addCaption(p, c, m.model) } }, enabled = saved == null) {
                        Text(if (saved != null) "✓ Tersimpan" else "＋ Tambahkan ke Caption")
                    }
                    if (saved != null) TextButton(onClick = { onView(saved) }) { Text("Lihat") }
                }
            }
        }
    }
}

@Composable
private fun Sessions(vm: MainViewModel, p: Product) {
    val confirm = remember { mutableStateOf<Confirm?>(null) }
    Button(onClick = vm::newSession) { Text("＋ Sesi baru") }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(p.sessions, key = { it.id }) { s ->
            Card(onClick = {
                vm.update { d -> d.edit(p.id) { it.copy(sid = s.id) } }
                vm.chatView = 0
            }) {
                Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text((if (s.id == p.session.id) "● " else "") + "${s.name} (${s.chat.size} pesan)", Modifier.weight(1f))
                    TextButton(enabled = vm.busy == null, onClick = {
                        confirm.value = Confirm("Hapus sesi \"${s.name}\"?") {
                            vm.update { d ->
                                d.edit(p.id) { x ->
                                    val left = x.sessions.filterNot { it.id == s.id }.ifEmpty { listOf(Session(uid(), "Sesi 1")) }
                                    x.copy(sessions = left, sid = if (left.any { it.id == x.sid }) x.sid else left.first().id)
                                }
                            }
                        }
                    }) { Text("🗑️") }
                }
            }
        }
    }
    ConfirmHost(confirm)
}
