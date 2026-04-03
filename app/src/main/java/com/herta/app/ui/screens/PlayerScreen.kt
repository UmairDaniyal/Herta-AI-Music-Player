package com.herta.app.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.herta.app.ui.components.VisualizerBars
import com.herta.app.ui.components.WaveformProgress
import com.herta.app.ui.components.formatDuration
import com.herta.app.ui.theme.*
import com.herta.app.viewmodel.MainViewModel
import kotlin.math.sin
import kotlin.math.cos

@Composable
fun PlayerScreen(navController: NavController, viewModel: MainViewModel = hiltViewModel()) {
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val favorites   by viewModel.favorites.collectAsStateWithLifecycle()
    val song = playerState.currentSong ?: return
    val isFav = favorites.any { it.id == song.id }

    val inf = rememberInfiniteTransition(label = "player")

    val rotation by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(20000, easing = LinearEasing)), label = "disk")
    val scale    by inf.animateFloat(0.95f, 1.05f, infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "scale")

    val bgColor = LavenderMist

    Box(modifier = Modifier.fillMaxSize().background(
        Brush.verticalGradient(listOf(bgColor.copy(alpha = 0.4f), DeepSpace))
    )) {
        // --- Top Bar ---
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.Default.KeyboardArrowDown, "Back", tint = LavenderMist, modifier = Modifier.size(32.dp))
            }
            Text("Now Playing", style = MaterialTheme.typography.titleMedium.copy(color = LavenderMist, fontWeight = FontWeight.Bold))
            IconButton(onClick = { /* menu */ }) {
                Icon(Icons.Default.MoreVert, "More", tint = LavenderMist)
            }
        }

        Column(
            modifier = Modifier.fillMaxSize().navigationBarsPadding().padding(top = 80.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ── Art Disk ──────────────────────────────────────────────
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(300.dp)) {
                // Glow
                Box(Modifier.size(260.dp).graphicsLayer { scaleX = scale; scaleY = scale }.shadow(40.dp, CircleShape, spotColor = bgColor, ambientColor = bgColor))

                Surface(
                    shape = CircleShape,
                    modifier = Modifier.size(280.dp).rotate(if (playerState.isPlaying) rotation else 0f).border(8.dp, Brush.sweepGradient(listOf(bgColor, RoyalPurple, bgColor)), CircleShape),
                    color = Color.Black
                ) {
                    AsyncImage(
                        model = song.albumArtUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().drawWithContent {
                            drawContent()
                            drawCircle(Color.Black, radius = 40.dp.toPx(), blendMode = BlendMode.DstOut)
                        }
                    )
                }
                // Center hole
                Surface(shape = CircleShape, color = DeepSpace, modifier = Modifier.size(40.dp)) {}
            }

            Spacer(Modifier.height(40.dp))

            // ── Info ──────────────────────────────────────────────────
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 40.dp)) {
                AnimatedContent(song.title, transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(250)) }, label = "title") { t ->
                    Text(t, style = MaterialTheme.typography.headlineMedium.copy(color = Color.White, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center),
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(4.dp))
                AnimatedContent(song.artist, transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(200)) }, label = "artist") { a ->
                    Text(a, style = MaterialTheme.typography.bodyMedium.copy(color = LavenderMist),
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Spacer(Modifier.height(28.dp))

            // ── Progress ───────────────────────────────────────────────
            Column(modifier = Modifier.padding(horizontal = 28.dp)) {
                // Waveform — tapping/dragging on it seeks the track
                var isSeeking by remember { mutableStateOf(false) }
                var seekTarget by remember { mutableFloatStateOf(0f) }
                val displayProgress = if (isSeeking) seekTarget else playerState.progress

                WaveformProgress(
                    progress  = displayProgress,
                    isPlaying = playerState.isPlaying && !isSeeking,
                    modifier  = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    isSeeking = true
                                    seekTarget = (offset.x / size.width).coerceIn(0f, 1f)
                                },
                                onHorizontalDrag = { change, _ ->
                                    seekTarget = (change.position.x / size.width).coerceIn(0f, 1f)
                                },
                                onDragEnd = {
                                    viewModel.seekTo(seekTarget)
                                    isSeeking = false
                                },
                                onDragCancel = { isSeeking = false }
                            )
                        }
                )
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text(formatDuration(playerState.position), style = MaterialTheme.typography.bodySmall.copy(color = VioletGlow))
                    Text(formatDuration(playerState.duration), style = MaterialTheme.typography.bodySmall.copy(color = VioletGlow))
                }
            }

            Spacer(Modifier.height(24.dp))

            // ── Controls ───────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewModel.toggleShuffle() }) {
                    Icon(Icons.Default.Shuffle, "Shuffle", tint = if (playerState.shuffleEnabled) RoseAura else LavenderMist)
                }

                IconButton(onClick = { viewModel.skipPrevious() }, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Default.SkipPrevious, "Prev", tint = Color.White, modifier = Modifier.size(40.dp))
                }

                Surface(
                    onClick = { viewModel.togglePlayPause() },
                    shape = CircleShape,
                    color = RoyalPurple,
                    modifier = Modifier.size(72.dp),
                    shadowElevation = 8.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (playerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = Color.White,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }

                IconButton(onClick = { viewModel.skipNext() }, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Default.SkipNext, "Next", tint = Color.White, modifier = Modifier.size(40.dp))
                }

                IconButton(onClick = { viewModel.toggleRepeat() }) {
                    Icon(
                        when (playerState.repeatMode) {
                            Player.REPEAT_MODE_ONE -> Icons.Default.RepeatOne
                            Player.REPEAT_MODE_ALL -> Icons.Default.Repeat
                            else -> Icons.Default.Repeat
                        },
                        "Repeat",
                        tint = if (playerState.repeatMode != Player.REPEAT_MODE_OFF) RoseAura else LavenderMist
                    )
                }
            }

            Spacer(Modifier.height(30.dp))

            // ── Footer ────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 40.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewModel.toggleFavorite(song) }) {
                    Icon(if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder, "Fav", tint = if (isFav) RoseAura else LavenderMist)
                }
                
                // Animated bars indicating something is playing
                Box(Modifier.width(100.dp).height(24.dp)) {
                   VisualizerBars(isPlaying = playerState.isPlaying, color = bgColor)
                }

                IconButton(onClick = { /* lyrics or something */ }) {
                    Icon(Icons.Default.List, "Queue", tint = LavenderMist)
                }
            }
        }
    }
}
