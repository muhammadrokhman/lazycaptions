package com.emrobinso.lazycaptions.feature.setelan

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.emrobinso.lazycaptions.App
import com.emrobinso.lazycaptions.BuildConfig
import com.emrobinso.lazycaptions.R
import com.emrobinso.lazycaptions.MainViewModel
import com.emrobinso.lazycaptions.core.*
import com.emrobinso.lazycaptions.feature.bubble.BubbleSettings
import com.emrobinso.lazycaptions.feature.galeri.canWrite
import com.emrobinso.lazycaptions.feature.galeri.keep
import com.emrobinso.lazycaptions.feature.galeri.treeId

private const val LATEST_APK_URL =
    "https://github.com/muhammadrokhman/lazycaptions/releases/latest/download/lazycaptions.apk"

@Composable
fun SetelanScreen(vm: MainViewModel, db: Db) {
    val confirm = remember { mutableStateOf<Confirm?>(null) }
    val cfg = db.cfgs[db.prov] ?: Config(PRESETS[db.prov]?.second.orEmpty())
    var base by remember(db.prov) { mutableStateOf(cfg.base) }
    var model by remember(db.prov) { mutableStateOf(cfg.model) }
    var key by remember(db.prov) { mutableStateOf(cfg.key) }

    fun pick(id: String) {
        vm.update { it.copy(prov = id) }
        vm.testResult = ""
    }
    fun store() {
        vm.update { it.copy(cfgs = it.cfgs + (it.prov to Config(base.trim(), model.trim(), key.trim()))) }
        vm.testResult = ""
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium)
            val uri = LocalUriHandler.current
            Text(
                "Versi ${BuildConfig.VERSION_NAME}",
                Modifier.clickable(onClickLabel = "Unduh APK rilis terbaru") { uri.openUri(LATEST_APK_URL) }.padding(8.dp),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodySmall,
                textDecoration = TextDecoration.Underline,
            )
        }
        val app = LocalContext.current.applicationContext as App
        Text("Tema")
        Segmented(ThemeMode.entries.map { it.label }, app.theme.ordinal) { app.theme = ThemeMode.entries[it] }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Simpan otomatis dari chat", Modifier.weight(1f))
            Switch(checked = db.auto, onCheckedChange = { on -> vm.update { it.copy(auto = on) } })
        }
        BubbleSettings()
        OutputFolder(vm, db)
        Text("Penyedia model")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PRESETS.forEach { (id, v) -> Chip(v.first, db.prov == id) { pick(id) } }
            db.custom.forEach { c ->
                Chip(c.name, db.prov == c.id) { pick(c.id) }
                AssistChip(label = { IconLabel(R.drawable.ic_close, c.name) }, onClick = {
                    confirm.value = Confirm("Hapus penyedia \"${c.name}\"?") {
                        vm.update {
                            it.copy(
                                custom = it.custom - c, cfgs = it.cfgs - c.id,
                                prov = if (it.prov == c.id) "or" else it.prov,
                            )
                        }
                    }
                })
            }
            Chip("+ Custom", db.prov == "new") { pick("new") }
        }
        Field(base, "Base URL (https://.../v1)", { base = it; store() })
        Field(model, "Nama model", { model = it; store() })
        Field(key, "API key", { key = it; store() }, secret = true)
        Text("API key disimpan di perangkat ini. Jangan dipakai di HP orang lain.", style = MaterialTheme.typography.bodySmall)
        Button(onClick = { vm.launchTest() }, enabled = !vm.testing) { Text("Tes koneksi") }
        Text(vm.testResult)
    }
    ConfirmHost(confirm)
}

/** Folder induk tujuan Plan; draft_{ddmmyyyy} dibuat di dalamnya. */
@Composable
private fun OutputFolder(vm: MainViewModel, db: Db) {
    val context = LocalContext.current
    var error by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try {
                context.keep(uri)
                vm.update { it.copy(draftRoot = uri.toString()) }
                error = ""
            } catch (e: SecurityException) {
                error = "Akses folder ditolak: ${e.message}"
            }
        }
    }
    val root = db.draftRoot
    Text("Folder output Plan")
    Text(
        when {
            root == null -> "Belum diatur."
            context.canWrite(root) -> "${folderLabel(treeId(root))} (izin tulis aktif)"
            else -> "${folderLabel(treeId(root))} (izin hilang, pilih ulang)"
        },
        style = MaterialTheme.typography.bodySmall,
    )
    OutlinedButton(enabled = vm.moving == null, onClick = { picker.launch(null) }) { Text("Pilih folder") }
    if (error.isNotEmpty()) Text(error, style = MaterialTheme.typography.bodySmall)
}
