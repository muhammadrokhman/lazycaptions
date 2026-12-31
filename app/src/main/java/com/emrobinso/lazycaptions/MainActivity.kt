package com.emrobinso.lazycaptions

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.emrobinso.lazycaptions.feature.chat.ChatScreen
import com.emrobinso.lazycaptions.feature.data.DataScreen
import com.emrobinso.lazycaptions.feature.posting.PostingScreen
import com.emrobinso.lazycaptions.feature.produk.ProdukScreen
import com.emrobinso.lazycaptions.feature.setelan.SetelanScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AppTheme { AppRoot() } }
    }
}

@Composable
private fun AppTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) {
        darkColorScheme(
            primary = Color(0xFFEE4D2D), onPrimary = Color.White,
            secondaryContainer = Color(0xFF5A2A22), background = Color(0xFF15121C), surface = Color(0xFF15121C),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFFD93D1F), onPrimary = Color.White,
            secondaryContainer = Color(0xFFFFDAD2), background = Color(0xFFF3EEF5), surface = Color(0xFFF3EEF5),
        )
    }
    MaterialTheme(colorScheme = colors, content = content)
}

@Composable
private fun AppRoot(vm: MainViewModel = viewModel()) {
    val db by vm.db.collectAsState()
    BackHandler(enabled = vm.tab != Tab.PRODUK) { vm.go(Tab.PRODUK) }
    Scaffold(
        topBar = {
            val suffix = db.current?.takeIf { vm.tab == Tab.DATA || vm.tab == Tab.CHAT }?.let { " · ${it.name}" }.orEmpty()
            TopAppBar(title = {
                Text(if (vm.saveFailed) "⚠️ Penyimpanan gagal, cadangkan data" else vm.tab.title + suffix, maxLines = 1)
            })
        },
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { t ->
                    NavigationBarItem(selected = vm.tab == t, onClick = { vm.go(t) }, icon = { Text(t.icon) }, label = { Text(t.label) })
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).consumeWindowInsets(padding).imePadding().padding(horizontal = 12.dp).fillMaxSize()) {
            when (vm.tab) {
                Tab.PRODUK -> ProdukScreen(vm, db)
                Tab.DATA -> DataScreen(vm, db)
                Tab.CHAT -> ChatScreen(vm, db)
                Tab.POSTING -> PostingScreen(vm, db)
                Tab.SETELAN -> SetelanScreen(vm, db)
            }
        }
    }
}
