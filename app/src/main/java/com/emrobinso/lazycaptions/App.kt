package com.emrobinso.lazycaptions

import android.app.Application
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
