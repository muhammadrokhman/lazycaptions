package com.emrobinso.lazycaptions

import android.app.Application
import com.emrobinso.lazycaptions.core.Store

class App : Application() {
    val store by lazy { Store(filesDir) }
}
