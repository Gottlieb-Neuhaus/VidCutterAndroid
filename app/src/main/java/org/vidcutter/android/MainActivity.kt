package org.vidcutter.android

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { Editor() } }
    }
}

private fun clock(ms: Long): String {
    val t = ms.coerceAtLeast(0)
    return String.format(Locale.ROOT, "%02d:%02d:%02d.%03d", t / 3600000, t / 60000 % 60, t / 1000 % 60, t % 1000)
}

@Composable
private fun Editor() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val player = remember { ExoPlayer.Builder(context.applicationContext).build() }
    var source by rememberSaveable { mutableStateOf<String?>(null) }
    var sourceName by rememberSaveable { mutableStateOf("") }
    var bounds by rememberSaveable { mutableStateOf(longArrayOf()) }
    var markIn by rememberSaveable { mutableStateOf<Long?>(null) }
    var savedPosition by rememberSaveable { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var position by remember { mutableLongStateOf(0L) }
    var playing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var scrub by remember { mutableStateOf<Float?>(null) }
    var pendingSource by remember { mutableStateOf<Uri?>(null) }
    val clips = remember(bounds) { ClipEdits.unpack(bounds) }

    fun select(uri: Uri) {
        try {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: SecurityException) {
            // The current picker grant is still usable; a restored project may need reopening.
        }
        sourceName = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) it.getString(0) else null
            }
        }.getOrNull() ?: "Selected video"
        bounds = longArrayOf()
        markIn = null
        savedPosition = 0
        position = 0
        duration = 0
        scrub = null
        error = null
        if (source == uri.toString()) {
            player.pause()
            player.seekTo(0)
        } else {
            source = uri.toString()
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            if (clips.isNotEmpty() || markIn != null) pendingSource = uri else select(uri)
        }
    }

    DisposableEffect(player, lifecycleOwner) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
            override fun onPlayerError(e: PlaybackException) {
                error = "Cannot play this video: " + e.errorCodeName
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                savedPosition = player.currentPosition.coerceAtLeast(0)
                player.pause()
            }
        }
        player.addListener(listener)
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            player.removeListener(listener)
            player.release()
        }
    }

    LaunchedEffect(source, player) {
        if (source != null) {
            error = null
            player.setMediaItem(MediaItem.fromUri(Uri.parse(source!!)), savedPosition)
            player.prepare()
            player.pause()
        }
    }
    LaunchedEffect(player) {
        while (true) {
            val d = player.duration
            duration = if (d == C.TIME_UNSET || d < 0) 0L else d
            position = player.currentPosition.coerceAtLeast(0)
            savedPosition = position
            delay(100)
        }
    }

    fun seekBy(delta: Long) {
        if (duration > 0) player.seekTo((player.currentPosition + delta).coerceIn(0, duration))
    }

    if (pendingSource != null) {
        AlertDialog(onDismissRequest = { pendingSource = null },
            title = { Text("Open another video?") },
            text = { Text("The current clip selections will be cleared. Your source video is unchanged.") },
            confirmButton = { TextButton(onClick = { pendingSource?.let { select(it) }; pendingSource = null }) { Text("Open") } },
            dismissButton = { TextButton(onClick = { pendingSource = null }) { Text("Cancel") } })
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp)) {
            val wide = maxWidth > maxHeight
            val preview: @Composable (Modifier) -> Unit = { modifier ->
                Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("VidCutter", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                        TextButton(onClick = { picker.launch(arrayOf("video/*")) }) { Text("Open video") }
                    }
                    if (sourceName.isNotBlank()) Text(sourceName, maxLines = 1, style = MaterialTheme.typography.bodySmall)
                    Box(Modifier.fillMaxWidth().weight(1f).background(Color.Black), contentAlignment = Alignment.Center) {
                        if (source == null) {
                            Text("Select a video to begin", color = Color.White)
                        } else {
                            AndroidView(
                                factory = { ctx -> PlayerView(ctx).apply { useController = false; this.player = player } },
                                update = { it.player = player },
                                onRelease = { it.player = null },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Text(clock(scrub?.toLong() ?: position) + " / " + clock(duration), style = MaterialTheme.typography.bodySmall)
                    Slider(value = (scrub ?: position.toFloat()).coerceIn(0f, duration.coerceAtLeast(1L).toFloat()),
                        onValueChange = { scrub = it },
                        onValueChangeFinished = { scrub?.let { player.seekTo(it.toLong()) }; scrub = null },
                        valueRange = 0f..duration.coerceAtLeast(1L).toFloat(), enabled = duration > 0)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        TextButton(enabled = duration > 0, onClick = { seekBy(-1000) }) { Text("−1s") }
                        Button(enabled = duration > 0, onClick = { if (player.isPlaying) player.pause() else player.play() }) {
                            Text(if (playing) "Pause" else "Play")
                        }
                        TextButton(enabled = duration > 0, onClick = { seekBy(1000) }) { Text("+1s") }
                    }
                }
            }
            val selection: @Composable (Modifier) -> Unit = { modifier ->
                Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(enabled = duration > 0, modifier = Modifier.weight(1f),
                            onClick = { player.pause(); markIn = player.currentPosition.coerceIn(0, duration) }) {
                            Text("Mark in")
                        }
                        Button(enabled = markIn != null && position > (markIn ?: Long.MAX_VALUE) && duration > 0,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                player.pause()
                                val start = markIn
                                val end = player.currentPosition.coerceIn(0, duration)
                                if (start != null && end > start) {
                                    bounds = ClipEdits.pack(ClipEdits.append(clips, start, end, duration))
                                    markIn = null
                                }
                            }) { Text("Mark out") }
                    }
                    markIn?.let { Text("In: " + clock(it), style = MaterialTheme.typography.bodySmall) }
                    Text("Clips (" + clips.size + ") · " + clock(clips.sumOf { it.durationMs }))
                    LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                        itemsIndexed(clips) { index, clip ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                TextButton(modifier = Modifier.weight(1f), onClick = { player.seekTo(clip.startMs) }) {
                                    Text(clock(clip.startMs) + " – " + clock(clip.endMs), style = MaterialTheme.typography.bodySmall)
                                }
                                TextButton(enabled = index > 0, onClick = { bounds = ClipEdits.pack(ClipEdits.move(clips, index, index - 1)) }) { Text("↑") }
                                TextButton(enabled = index < clips.lastIndex, onClick = { bounds = ClipEdits.pack(ClipEdits.move(clips, index, index + 1)) }) { Text("↓") }
                                TextButton(onClick = { bounds = ClipEdits.pack(clips.filterIndexed { i, _ -> i != index }) }) { Text("×") }
                            }
                            HorizontalDivider()
                        }
                    }
                    Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) { Text("Export video") }
                    Text("Lossless export engine not yet available.", style = MaterialTheme.typography.bodySmall)
                }
            }
            if (wide) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    preview(Modifier.weight(1.3f).fillMaxHeight())
                    selection(Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    preview(Modifier.weight(1.2f).fillMaxWidth())
                    selection(Modifier.weight(1f).fillMaxWidth())
                }
            }
        }
    }
}
