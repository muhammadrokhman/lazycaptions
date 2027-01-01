package com.emrobinso.lazycaptions.core

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.emrobinso.lazycaptions.R
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

fun Context.writeText(uri: Uri, text: String) {
    contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray()) } ?: error("Berkas tidak bisa ditulis")
}

fun Context.readText(uri: Uri): String =
    contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() } ?: error("Berkas tidak bisa dibaca")

@Composable
fun CopyButton(label: String = "Salin", text: () -> String) {
    val context = LocalContext.current
    var done by remember { mutableStateOf(false) }
    OutlinedButton(onClick = {
        val clip = context.getSystemService(ClipboardManager::class.java)
        clip.setPrimaryClip(ClipData.newPlainText("caption", text()))
        done = true
    }) { IconLabel(if (done) R.drawable.ic_check else R.drawable.ic_copy, if (done) "Tersalin" else label) }
}

/** Isi tombol: ikon Material diikuti label. */
@Composable
fun IconLabel(icon: Int, label: String) {
    Icon(painterResource(icon), null, Modifier.size(18.dp))
    Spacer(Modifier.width(6.dp))
    Text(label)
}

class MenuAction(val icon: Int, val label: String, val action: () -> Unit)

@Composable
fun OverflowMenu(actions: List<MenuAction>) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(painterResource(R.drawable.ic_more), "Menu") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            actions.forEach { a ->
                DropdownMenuItem(
                    text = { Text(a.label) },
                    leadingIcon = { Icon(painterResource(a.icon), null) },
                    onClick = { open = false; a.action() },
                )
            }
        }
    }
}

/** Form panjang selayar penuh: tutup di kiri, simpan di kanan. */
@Composable
fun FullForm(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    confirm: String = "Simpan",
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) { Icon(painterResource(R.drawable.ic_close), "Batal") }
                    Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    Button(onClick = onConfirm, modifier = Modifier.padding(end = 8.dp)) { Text(confirm) }
                }
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    content = content,
                )
            }
        }
    }
}

@Composable
fun Counter(text: String) {
    Text(
        "${text.length}/150",
        style = MaterialTheme.typography.bodySmall,
        color = if (text.length > 150) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
fun Segmented(labels: List<String>, selected: Int, icons: List<Int> = emptyList(), onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        labels.forEachIndexed { i, l ->
            FilterChip(
                selected = i == selected, onClick = { onSelect(i) }, label = { Text(l, maxLines = 1) }, modifier = Modifier.weight(1f),
                leadingIcon = icons.getOrNull(i)?.let { res -> { Icon(painterResource(res), null, Modifier.size(18.dp)) } },
            )
        }
    }
}

@Composable
fun Chip(label: String, selected: Boolean = false, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label, maxLines = 1) })
}

@Composable
fun IconRow(selected: String, onSelect: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        ICONS.forEach { i -> Chip(i, i == selected) { onSelect(i) } }
    }
}

@Composable
fun CheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label)
    }
}

@Composable
fun Field(value: String, label: String, onChange: (String) -> Unit, lines: Int = 1, secret: Boolean = false) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = lines == 1,
        minLines = lines,
        maxLines = if (lines == 1) 1 else lines + 4,
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = if (secret) KeyboardOptions(keyboardType = KeyboardType.Password) else KeyboardOptions.Default,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
fun FormDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    confirm: String = "Simpan",
    content: @Composable ColumnScope.() -> Unit = {},
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
        },
        confirmButton = { Button(onClick = onConfirm) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}

class Confirm(val text: String, val action: () -> Unit)

/** Tempat satu dialog konfirmasi/pemberitahuan per layar. */
@Composable
fun ConfirmHost(state: MutableState<Confirm?>) {
    val c = state.value ?: return
    AlertDialog(
        onDismissRequest = { state.value = null },
        text = { Text(c.text) },
        confirmButton = { Button(onClick = { state.value = null; c.action() }) { Text("OK") } },
        dismissButton = { TextButton(onClick = { state.value = null }) { Text("Batal") } },
    )
}
