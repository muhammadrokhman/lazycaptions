package com.emrobinso.lazycaptions.feature.data

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.emrobinso.lazycaptions.MainViewModel
import com.emrobinso.lazycaptions.core.*

@Composable
fun DataScreen(vm: MainViewModel, db: Db) {
    val p = db.current ?: return
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Segmented(listOf("📦 Sub produk", "⭐ Prompt", "🔗 Link"), vm.dataView) { vm.dataView = it }
        when (vm.dataView) {
            0 -> FilesView(vm, db, p)
            1 -> PromptsView(vm, db, p)
            else -> LinksView(vm, db, p)
        }
    }
}
