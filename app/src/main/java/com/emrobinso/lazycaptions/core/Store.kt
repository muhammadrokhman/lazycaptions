package com.emrobinso.lazycaptions.core

import android.util.AtomicFile
import android.util.Log
import java.io.File
import java.io.IOException
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference

/** Satu berkas JSON; ditulis di satu thread, hanya keadaan terbaru yang disimpan. */
class Store(dir: File) {
    private val raw = File(dir, "db.json")
    private val file = AtomicFile(raw)
    private val io = Executors.newSingleThreadExecutor()
    private val pending = AtomicReference<Db?>(null)

    fun load(): Db = try {
        Codec.decode(file.readFully().decodeToString())
    } catch (e: java.io.FileNotFoundException) {
        initialDb()
    } catch (e: Exception) {
        // Simpan berkas rusak agar tidak tertimpa data kosong.
        Log.e("Store", "Data tidak terbaca", e)
        raw.copyTo(File(raw.path + ".rusak-" + System.currentTimeMillis()), overwrite = true)
        initialDb()
    }

    fun save(db: Db, onError: () -> Unit) {
        if (pending.getAndSet(db) != null) return
        io.execute {
            val next = pending.getAndSet(null) ?: return@execute
            try {
                val out = file.startWrite()
                try {
                    out.write(Codec.encode(next).toByteArray())
                    file.finishWrite(out)
                } catch (e: IOException) {
                    file.failWrite(out)
                    throw e
                }
            } catch (e: IOException) {
                Log.e("Store", "Gagal menyimpan", e)
                onError()
            }
        }
    }
}
