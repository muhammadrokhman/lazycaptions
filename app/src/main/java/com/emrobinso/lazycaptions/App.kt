package com.emrobinso.lazycaptions

import android.app.Application
import android.app.UiModeManager
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.emrobinso.lazycaptions.core.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Data dipegang di sini karena diubah oleh layar aplikasi dan oleh layanan bubble. Ubah hanya dari thread utama. */
class App : Application() {
    private val store by lazy { Store(filesDir) }
    private val _db by lazy { MutableStateFlow(store.load()) }
    val db by lazy { _db.asStateFlow() }

    var saveFailed by mutableStateOf(false)
        private set
    var file by mutableStateOf("produk.md")

    /** Naik saat isi berubah dari luar kolom teks. */
    var revision by mutableStateOf(0)

    private val prefs by lazy { getSharedPreferences("bubble", MODE_PRIVATE) }

    private val themeState by lazy {
        mutableStateOf(ThemeMode.entries.getOrElse(prefs.getInt("theme", 0)) { ThemeMode.SYSTEM })
    }
    var theme: ThemeMode
        get() = themeState.value
        set(v) {
            themeState.value = v
            prefs.edit().putInt("theme", v.ordinal).apply()
            applyNightMode()
        }

    /** Android 12+: jendela pembuka ikut pilihan tema, jadi tidak berkedip putih. */
    private fun applyNightMode() {
        if (Build.VERSION.SDK_INT < 31) return
        getSystemService(UiModeManager::class.java).setApplicationNightMode(
            when (theme) {
                ThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
                ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
                ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
            },
        )
    }

    /** Teks dari bubble yang menunggu dimasukkan ke kolom Chat. */
    var chatRequest by mutableStateOf<String?>(null)

    var draft: String
        get() = prefs.getString("draft", "").orEmpty()
        set(v) = prefs.edit().putString("draft", v).apply()
    var bubbleSize: Int
        get() = prefs.getInt("size", 1)
        set(v) = prefs.edit().putInt("size", v).apply()
    var bubbleRight: Boolean
        get() = prefs.getBoolean("right", true)
        set(v) = prefs.edit().putBoolean("right", v).apply()
    var bubbleY: Float
        get() = prefs.getFloat("y", 0.55f)
        set(v) = prefs.edit().putFloat("y", v).apply()
    /** Transparansi panel melayang dalam persen; 0 = pekat. */
    var panelTransparency: Int
        get() = prefs.getInt("transparency", 0).coerceIn(0, MAX_TRANSPARENCY)
        set(v) = prefs.edit().putInt("transparency", v.coerceIn(0, MAX_TRANSPARENCY)).apply()
    var panelBox: Box4?
        get() = prefs.getString("panel", null)?.split(",")?.mapNotNull { it.toIntOrNull() }
            ?.takeIf { it.size == 4 }?.let { Box4(it[0], it[1], it[2], it[3]) }
        set(v) = prefs.edit().putString("panel", v?.let { "${it.x},${it.y},${it.w},${it.h}" }).apply()
    var bubbleOn: Boolean
        get() = prefs.getBoolean("on", false)
        set(v) = prefs.edit().putBoolean("on", v).apply()
    var maskOtp: Boolean
        get() = prefs.getBoolean("mask", true)
        set(v) = prefs.edit().putBoolean("mask", v).apply()

    fun update(f: (Db) -> Db) {
        val next = f(_db.value)
        _db.value = next
        store.save(next) { saveFailed = true }
    }
}
