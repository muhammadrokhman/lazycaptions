package com.emrobinso.lazycaptions.feature.galeri

import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.emrobinso.lazycaptions.R
import kotlinx.coroutines.delay

fun clock(millis: Long): String = "%d:%02d".format(millis / 60000, millis / 1000 % 60)

@Composable
fun VideoPlayer(uri: Uri, name: String, onClose: () -> Unit) {
    var view by remember { mutableStateOf<VideoView?>(null) }
    var duration by remember { mutableStateOf(0) }
    var position by remember { mutableStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(view) {
        while (true) {
            view?.let { position = it.currentPosition; playing = it.isPlaying }
            delay(250)
        }
    }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = Color.Black, contentColor = Color.White) {
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose) { Icon(painterResource(R.drawable.ic_close), "Tutup") }
                    Text(name, maxLines = 1)
                }
                Box(Modifier.weight(1f).fillMaxWidth().background(Color.Black), contentAlignment = Alignment.Center) {
                    AndroidView(factory = { context ->
                        VideoView(context).apply {
                            setOnPreparedListener { duration = it.duration; start() }
                            setOnErrorListener { _, _, _ -> failed = true; true }
                            setVideoURI(uri)
                            view = this
                        }
                    }, onRelease = { it.stopPlayback() })
                    if (failed) Text("Video tidak bisa diputar.")
                }
                Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { view?.let { if (it.isPlaying) it.pause() else it.start() } }) {
                        Icon(painterResource(if (playing) R.drawable.ic_pause else R.drawable.ic_play), if (playing) "Jeda" else "Putar")
                    }
                    Slider(
                        value = position.toFloat().coerceIn(0f, maxOf(duration, 1).toFloat()),
                        onValueChange = { position = it.toInt(); view?.seekTo(it.toInt()) },
                        valueRange = 0f..maxOf(duration, 1).toFloat(),
                        modifier = Modifier.weight(1f),
                    )
                    Text(" ${clock(position.toLong())} / ${clock(duration.toLong())}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
