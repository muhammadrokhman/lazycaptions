package com.emrobinso.lazycaptions

import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.emrobinso.lazycaptions.core.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.emrobinso.lazycaptions.feature.chat.ChatScreen
import com.emrobinso.lazycaptions.feature.data.DataScreen
import com.emrobinso.lazycaptions.feature.galeri.GaleriScreen
import com.emrobinso.lazycaptions.feature.posting.PostingScreen
import com.emrobinso.lazycaptions.feature.produk.ProdukScreen
import com.emrobinso.lazycaptions.feature.setelan.SetelanScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as App
        val systemDark = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        window.setBackgroundDrawable(ColorDrawable(palette(isDark(app.theme, systemDark)).bg))
        setContent {
            val dark = isDark(app.theme, isSystemInDarkTheme())
            DisposableEffect(dark) {
                val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(bars, bars)
                onDispose {}
            }
            MaterialTheme(colorScheme = colorScheme(dark)) { AppRoot(app) }
        }
    }
}

@Composable
private fun AppRoot(app: App, vm: MainViewModel = viewModel()) {
    val db by vm.db.collectAsState()
    LaunchedEffect(app.chatRequest) {
        app.chatRequest?.let {
            vm.receive(it)
            app.chatRequest = null
        }
    }
    BackHandler(enabled = vm.tab != Tab.PRODUK) { vm.go(Tab.PRODUK) }
    Scaffold(
        topBar = {
            val suffix = db.current?.takeIf { vm.tab == Tab.DATA || vm.tab == Tab.CHAT || (vm.tab == Tab.GALERI && vm.galleryView == 0) }?.let { " · ${it.name}" }.orEmpty()
            TopAppBar(title = {
                Text(if (vm.saveFailed) "Penyimpanan gagal, cadangkan data" else vm.tab.label + suffix, maxLines = 1)
            })
        },
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = vm.tab == t, onClick = { vm.go(t) },
                        icon = { Icon(painterResource(t.icon), null) }, label = { Text(t.label) },
                    )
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
                Tab.GALERI -> GaleriScreen(vm, db)
                Tab.SETELAN -> SetelanScreen(vm, db)
            }
        }
    }
}
