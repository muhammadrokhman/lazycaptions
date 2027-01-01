package com.emrobinso.lazycaptions.feature.posting

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import com.emrobinso.lazycaptions.MainViewModel
import com.emrobinso.lazycaptions.core.*
import java.text.DateFormat
import java.util.Date
import java.util.Locale

private fun date(ms: Long) = DateFormat.getDateInstance(DateFormat.SHORT, Locale("id", "ID")).format(Date(ms))

@Composable
fun CaptionDialog(vm: MainViewModel, c: Caption, onClose: () -> Unit) {
    var text by remember(c.id) { mutableStateOf(c.text) }
    var status by remember(c.id) { mutableStateOf(c.status) }
    var deleting by remember(c.id) { mutableStateOf(false) }

    if (deleting) {
        FormDialog("Hapus caption ini?", onClose, {
            vm.update { d -> d.copy(captions = d.captions.filterNot { it.id == c.id }) }
            onClose()
        }, confirm = "Hapus")
        return
    }
    FullForm(c.pname, onClose, {
        val posted = when {
            status != "posting" -> null
            c.status != "posting" -> System.currentTimeMillis()
            else -> c.posted
        }
        val n = c.copy(text = text.trim().ifEmpty { c.text }, status = status, posted = posted)
        vm.update { d -> d.copy(captions = d.captions.map { if (it.id == c.id) n else it }) }
        onClose()
    }) {
        Field(text, "Caption", { text = it }, lines = 5)
        Counter(text)
        Text(
            listOfNotNull(date(c.created), c.model, c.posted?.let { "diposting " + date(it) }).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            STATUS.forEach { (k, v) -> Chip(v, status == k) { status = k } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CopyButton { text }
            TextButton(onClick = { deleting = true }) { IconLabel(com.emrobinso.lazycaptions.R.drawable.ic_delete, "Hapus") }
        }
    }
}
