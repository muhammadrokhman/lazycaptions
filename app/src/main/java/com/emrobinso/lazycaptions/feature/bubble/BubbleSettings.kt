package com.emrobinso.lazycaptions.feature.bubble

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.emrobinso.lazycaptions.App
import com.emrobinso.lazycaptions.R
import com.emrobinso.lazycaptions.core.Segmented
import com.emrobinso.lazycaptions.core.Confirm
import com.emrobinso.lazycaptions.core.ConfirmHost
import com.emrobinso.lazycaptions.core.MAX_TRANSPARENCY
import kotlin.math.roundToInt

@Composable
fun BubbleSettings() {
    val context = LocalContext.current
    val app = context.applicationContext as App
    val service = BubbleService.instance
    var on by remember(service) { mutableStateOf(app.bubbleOn) }
    var mask by remember { mutableStateOf(app.maskOtp) }
    // Bubble bisa diubah dari luar layar ini (diseret ke tempat buang atau tombol Quick Settings).
    LaunchedEffect(BubbleService.changes) { on = app.bubbleOn }
    var size by remember { mutableStateOf(app.bubbleSize) }
    var transparency by remember { mutableStateOf(app.panelTransparency) }
    val confirm = remember { mutableStateOf<Confirm?>(null) }
    val openAccessibility = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }

    Card {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Ambil Teks", style = MaterialTheme.typography.titleSmall)
            SwitchRow("Izin aksesibilitas", if (service != null) "Aktif" else "Belum aktif", service != null, true) {
                if (service != null) {
                    openAccessibility()
                } else {
                    confirm.value = Confirm(
                        "Layanan \"${context.getString(R.string.app_name)}\" dapat melihat isi layar, termasuk pesan dan data pribadi. " +
                            "Di layar berikutnya, pilih ${context.getString(R.string.app_name)} lalu aktifkan.",
                        openAccessibility,
                    )
                }
            }
            if (service == null) {
                Text(
                    "Tombol izin abu-abu (Android 13+)? Buka Info aplikasi, menu ⋮, lalu Izinkan setelan terbatas.",
                    style = MaterialTheme.typography.bodySmall,
                )
                TextButton(onClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName)),
                    )
                }) { Text("Info aplikasi") }
            }
            SwitchRow("Bubble", "Ketuk: menu. Tahan: pilih atau kotak area.", on && service != null, service != null) {
                on = it
                app.bubbleOn = it
                service?.refresh()
            }
            Text("Ukuran bubble")
            Segmented(listOf("Kecil", "Sedang", "Besar"), size) {
                size = it
                app.bubbleSize = it
                service?.rebuildBubble()
            }
            Text("Transparansi panel melayang: $transparency%")
            Slider(
                value = transparency.toFloat(),
                onValueChange = {
                    transparency = it.roundToInt()
                    app.panelTransparency = transparency
                    service?.applyPanelAlpha()
                },
                valueRange = 0f..MAX_TRANSPARENCY.toFloat(),
            )
            SwitchRow("Samarkan kode OTP/PIN", "Kolom password selalu dilewati.", mask, true) {
                mask = it
                app.maskOtp = it
            }
        }
    }
    ConfirmHost(confirm)
}

@Composable
private fun SwitchRow(title: String, note: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title)
            Text(note, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}
