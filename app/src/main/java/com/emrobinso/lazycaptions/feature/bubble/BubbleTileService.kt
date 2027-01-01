package com.emrobinso.lazycaptions.feature.bubble

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.emrobinso.lazycaptions.App

/** Tombol Quick Settings untuk menyalakan/mematikan bubble. */
class BubbleTileService : TileService() {
    private val app get() = application as App

    /** Layanan bisa sudah diizinkan tetapi belum tersambung saat proses baru hidup. */
    private fun allowed(): Boolean {
        if (BubbleService.instance != null) return true
        val me = ComponentName(this, BubbleService::class.java)
        return Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            .orEmpty().split(':').any { ComponentName.unflattenFromString(it) == me }
    }

    override fun onStartListening() = render()

    override fun onClick() {
        if (!allowed()) {
            openSettings()
            return
        }
        app.bubbleOn = !app.bubbleOn
        BubbleService.instance?.externalToggle()
        render()
    }

    private fun render() {
        val tile = qsTile ?: return
        tile.state = if (app.bubbleOn && allowed()) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun openSettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE))
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
