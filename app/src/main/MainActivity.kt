package com.nocturne.player

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay

data class Track(val uri: Uri, val name: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NocturneApp() }
    }
}

@Composable
fun NocturneApp() {
    val context = LocalContext.current
    val player = remember { ExoPlayer.Builder(context).build() }
    var tracks by remember { mutableStateOf(listOf<Track>()) }
    var current by remember { mutableIntStateOf(-1) }
    var playing by remember { mutableStateOf(false) }
    var duration by remember { mutableLongStateOf(0L) }
    var position by remember { mutableLongStateOf(0L) }
    var backgroundIndex by remember { mutableIntStateOf(0) }
    val backgrounds = listOf(
        listOf(Color(0xFF101B35), Color(0xFF402A63), Color(0xFF10121F)),
        listOf(Color(0xFF123B42), Color(0xFF236B68), Color(0xFF101B2B)),
        listOf(Color(0xFF4A1F35), Color(0xFF8A3E50), Color(0xFF1B1728)),
        listOf(Color(0xFF292929), Color(0xFF55515D), Color(0xFF141414)),
        listOf(Color(0xFF172A46), Color(0xFF355C7D), Color(0xFF1D2433))
    )
    var backgroundUri by remember { mutableStateOf<Uri?>(null) }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        val added = uris.map { uri ->
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            Track(uri, uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: "Неизвестный трек")
        }
        tracks = (tracks + added).distinctBy { it.uri }
        if (current == -1 && tracks.isNotEmpty()) current = 0
    }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { backgroundUri = it }
    }
    var backgroundUri by remember { mutableStateOf<Uri?>(null) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                current = player.currentMediaItemIndex
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener); player.release() }
    }
    LaunchedEffect(playing, current) {
        while (true) {
            position = player.currentPosition.coerceAtLeast(0)
            duration = player.duration.takeIf { it > 0 } ?: 0L
            delay(500)
        }
    }

    val bg = backgrounds[backgroundIndex]
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(bg))) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 22.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(.13f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.GraphicEq, null, tint = Color.White)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("NOCTURNE", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                    Text("YOUR MUSIC, YOUR MOOD", color = Color.White.copy(.55f), fontSize = 9.sp, letterSpacing = 2.sp)
                }
                IconButton(onClick = { audioPicker.launch(arrayOf("audio/*")) }) {
                    Icon(Icons.Default.Add, "Добавить музыку", tint = Color.White)
                }
            }

            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.fillMaxWidth(.82f).aspectRatio(1f).clip(RoundedCornerShape(28.dp))
                            .background(Brush.linearGradient(listOf(Color.White.copy(.16f), Color.Black.copy(.22f)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Album, null, tint = Color.White.copy(.86f), modifier = Modifier.fillMaxSize(.48f))
                        Box(Modifier.align(Alignment.BottomEnd).padding(16.dp).size(42.dp).clip(CircleShape).background(Color.Black.copy(.22f)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.GraphicEq, null, tint = Color.White)
                        }
                    }
                    Spacer(Modifier.height(28.dp))
                    Text(
                        tracks.getOrNull(current)?.name ?: "Выбери свою музыку",
                        color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(if (tracks.isEmpty()) "Добавь скачанные аудиофайлы" else "ЛОКАЛЬНАЯ КОЛЛЕКЦИЯ",
                        color = Color.White.copy(.55f), fontSize = 11.sp, letterSpacing = 2.sp, modifier = Modifier.padding(top = 8.dp))
                }
            }

            Column(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                Slider(
                    value = if (duration > 0) position.toFloat().coerceIn(0f, duration.toFloat()) else 0f,
                    onValueChange = { position = it.toLong() },
                    onValueChangeFinished = { player.seekTo(position) },
                    valueRange = 0f..(duration.coerceAtLeast(1L).toFloat()),
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color.White.copy(.22f))
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(time(position), color = Color.White.copy(.6f), fontSize = 11.sp)
                    Text(time(duration), color = Color.White.copy(.6f), fontSize = 11.sp)
                }
                Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 18.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (tracks.isNotEmpty()) { current = (current - 1).mod(tracks.size); playTrack(player, tracks, current) } }) {
                        Icon(Icons.Default.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(34.dp))
                    }
                    Spacer(Modifier.width(20.dp))
                    Box(Modifier.size(68.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                        IconButton(onClick = {
                            if (tracks.isNotEmpty()) {
                                if (player.currentMediaItem == null) playTrack(player, tracks, current.coerceAtLeast(0))
                                else if (player.isPlaying) player.pause() else player.play()
                            } else audioPicker.launch(arrayOf("audio/*"))
                        }) {
                            Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Color(0xFF20223A), modifier = Modifier.size(38.dp))
                        }
                    }
                    Spacer(Modifier.width(20.dp))
                    IconButton(onClick = { if (tracks.isNotEmpty()) { current = (current + 1) % tracks.size; playTrack(player, tracks, current) } }) {
                        Icon(Icons.Default.SkipNext, null, tint = Color.White, modifier = Modifier.size(34.dp))
                    }
                }
            }

            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("ОФОРМЛЕНИЕ", color = Color.White.copy(.7f), fontSize = 10.sp, letterSpacing = 2.sp, modifier = Modifier.weight(1f))
                backgrounds.forEachIndexed { index, colors ->
                    Box(Modifier.padding(start = 8.dp).size(25.dp).clip(CircleShape)
                        .background(Brush.linearGradient(colors)).clickable { backgroundIndex = index }
                        .then(if (backgroundIndex == index) Modifier.padding(2.dp).background(Color.White.copy(.9f), CircleShape) else Modifier))
                }
                IconButton(onClick = { imagePicker.launch("image/*") }) {
                    Icon(Icons.Default.Image, "Свой фон", tint = Color.White)
                }
            }
            if (tracks.isNotEmpty()) {
                Text("МОЯ МУЗЫКА  ·  ${tracks.size}", color = Color.White.copy(.7f), fontSize = 10.sp, letterSpacing = 2.sp, modifier = Modifier.padding(vertical = 8.dp))
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 150.dp).padding(bottom = 12.dp)) {
                    itemsIndexed(tracks) { index, track ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (index == current) Color.White.copy(.13f) else Color.Transparent)
                            .clickable { current = index; playTrack(player, tracks, index) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.MusicNote, null, tint = Color.White.copy(.8f))
                            Text(track.name, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 12.dp), fontSize = 13.sp)
                            if (index == current && playing) Icon(Icons.Default.Equalizer, null, tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}

private var backgroundUri: Uri? = null

private fun playTrack(player: ExoPlayer, tracks: List<Track>, index: Int) {
    if (index !in tracks.indices) return
    player.setMediaItem(MediaItem.fromUri(tracks[index].uri))
    player.prepare()
    player.play()
}

private fun time(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}
