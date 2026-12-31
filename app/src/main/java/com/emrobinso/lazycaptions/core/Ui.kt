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
    }) { Text(if (done) "Tersalin" else label) }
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
fun Segmented(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        labels.forEachIndexed { i, l ->
            FilterChip(selected = i == selected, onClick = { onSelect(i) }, label = { Text(l, maxLines = 1) }, modifier = Modifier.weight(1f))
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
