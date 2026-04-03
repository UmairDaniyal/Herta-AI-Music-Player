package com.herta.app.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.herta.app.data.models.Song
import com.herta.app.service.PlayerState
import com.herta.app.ui.navigation.Screen
import com.herta.app.ui.theme.*

// ── Album Artwork ──────────────────────────────────────────────────────────
@Composable
fun AlbumArtwork(
    uri: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Int = 12
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius.dp))
            .background(MidnightPurple)
    ) {
        if (uri != null) {
            AsyncImage(
                model = uri,
                contentDescription = "Album Art",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(RoyalPurple, DeepSpace)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = LavenderMist.copy(alpha = 0.5f),
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }
}

// ── Song List Item with smooth press animation ─────────────────────────────
@Composable
fun SongListItem(
    song: Song,
    isPlaying: Boolean = false,
    onClick: () -> Unit,
    onMoreClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "playing")
    val playingAlpha by infiniteTransition.animateFloat(
        initialValue = 0.5f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse
        ), label = "alpha"
    )
    val playingScale by infiniteTransition.animateFloat(
        initialValue = 0.95f, targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse
        ), label = "scale"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(
                if (isPlaying)
                    Brush.horizontalGradient(listOf(RoyalPurple.copy(alpha = 0.25f), Color.Transparent))
                else
                    Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            AlbumArtwork(
                uri = song.albumArtUri,
                modifier = Modifier.size(52.dp),
                cornerRadius = 10
            )
            if (isPlaying) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(DeepSpace.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    VisualizerBars(
                        isPlaying = true,
                        barCount = 4,
                        color = LavenderMist,
                        modifier = Modifier.scale(playingScale)
                    )
                }
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (isPlaying) FontWeight.Bold else FontWeight.Normal,
                    color = if (isPlaying) LavenderMist else StarWhite
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${song.artist} • ${song.album}",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = if (isPlaying) VioletGlow else VioletGlow.copy(alpha = 0.7f)
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (isPlaying) {
            Icon(
                Icons.Default.GraphicEq, null,
                tint = LavenderMist.copy(alpha = playingAlpha),
                modifier = Modifier.size(18.dp).padding(end = 4.dp)
            )
        }

        Text(
            text = formatDuration(song.duration),
            style = MaterialTheme.typography.bodySmall.copy(color = DimPurple),
            modifier = Modifier.padding(horizontal = 6.dp)
        )

        if (onMoreClick != null) {
            IconButton(onClick = onMoreClick, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.MoreVert, null, tint = VioletGlow, modifier = Modifier.size(18.dp))
            }
        }
    }
}

// ── Mini Player ────────────────────────────────────────────────────────────
@Composable
fun MiniPlayer(
    playerState: PlayerState,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val song = playerState.currentSong ?: return

    val infiniteTransition = rememberInfiniteTransition(label = "mini")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(10000, easing = LinearEasing)),
        label = "rot"
    )
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f, targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow"
    )

    Box(modifier = modifier.fillMaxWidth()) {
        // Glow behind mini player
        if (playerState.isPlaying) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                LavenderMist.copy(alpha = glowAlpha),
                                IcyBlue.copy(alpha = glowAlpha * 0.7f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            colors = CardDefaults.cardColors(containerColor = MidnightPurple),
            elevation = CardDefaults.cardElevation(12.dp)
        ) {
            Column {
                // Waveform progress bar
                WaveformProgress(
                    progress = playerState.progress,
                    isPlaying = playerState.isPlaying,
                    modifier = Modifier.fillMaxWidth().height(36.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Spinning disc
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .graphicsLayer {
                                rotationZ = if (playerState.isPlaying) rotation else 0f
                            }
                            .shadow(if (playerState.isPlaying) 8.dp else 2.dp, CircleShape,
                                ambientColor = LavenderMist, spotColor = LavenderMist)
                    ) {
                        AlbumArtwork(uri = song.albumArtUri, modifier = Modifier.size(46.dp).clip(CircleShape), cornerRadius = 23)
                        // Center hole
                        Box(Modifier.size(8.dp).background(DeepSpace, CircleShape).align(Alignment.Center))
                    }

                    Spacer(Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(song.title, style = MaterialTheme.typography.titleSmall.copy(color = StarWhite), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(song.artist, style = MaterialTheme.typography.bodySmall.copy(color = VioletGlow), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    IconButton(onClick = onPlayPause) {
                        AnimatedContent(
                            targetState = playerState.isPlaying,
                            transitionSpec = { scaleIn(spring(Spring.DampingRatioMediumBouncy)) togetherWith scaleOut(tween(100)) },
                            label = "pp"
                        ) { playing ->
                            Icon(
                                if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                                null, tint = LavenderMist, modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    IconButton(onClick = onSkipNext) {
                        Icon(Icons.Default.SkipNext, null, tint = VioletGlow, modifier = Modifier.size(26.dp))
                    }
                }
            }
        }
    }
}

// ── Visualizer Bars ────────────────────────────────────────────────────────
@Composable
fun VisualizerBars(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    barCount: Int = 5,
    color: Color = LavenderMist
) {
    val infiniteTransition = rememberInfiniteTransition(label = "viz")
    val bars = List(barCount) { i ->
        infiniteTransition.animateFloat(
            initialValue = 0.15f, targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween(350 + i * 90, easing = FastOutSlowInEasing),
                RepeatMode.Reverse,
                StartOffset(i * 70)
            ), label = "b$i"
        )
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        bars.forEach { anim ->
            val h = if (isPlaying) anim.value else 0.2f
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((18 * h).dp)
                    .background(
                        Brush.verticalGradient(listOf(IcyBlue, color)),
                        RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp)
                    )
            )
        }
    }
}

// ── Star particle background ───────────────────────────────────────────────
// Pauses animation while scrolling so it doesn't compete with 120fps fling frames
@Composable
fun StarField(modifier: Modifier = Modifier, starCount: Int = 40, isScrolling: Boolean = false) {
    val infiniteTransition = rememberInfiniteTransition(label = "stars")
    val twinkle by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3000, easing = LinearEasing)),
        label = "twinkle"
    )
    val frozenTwinkle = remember { mutableFloatStateOf(0f) }
    val displayTwinkle = if (isScrolling) frozenTwinkle.floatValue else twinkle.also { frozenTwinkle.floatValue = it }

    val stars = remember(starCount) {
        List(starCount) {
            Triple(
                (0..1000).random() / 1000f,
                (0..1000).random() / 1000f,
                (0..1000).random() / 1000f
            )
        }
    }
    androidx.compose.foundation.Canvas(modifier = modifier) {
        stars.forEach { (x, y, phase) ->
            val alpha = ((kotlin.math.sin((displayTwinkle + phase) * 2 * Math.PI) + 1) / 2).toFloat()
            drawCircle(
                color = LavenderMist.copy(alpha = alpha * 0.6f),
                radius = 1.5f + phase * 2f,
                center = Offset(x * size.width, y * size.height)
            )
        }
    }
}

// ── Waveform progress bar ──────────────────────────────────────────────────
// Looks like a real audio waveform: tall bars in middle, short at ends,
// played portion glows lavender→icy-blue, unplayed is dim. Bars animate
// up/down like a spectrum when playing.
@Composable
fun WaveformProgress(
    progress: Float,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "wf")
    // Two offset phases so adjacent bars feel independent
    val phase1 by inf.animateFloat(0f, (2f * Math.PI).toFloat(),
        infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "p1")
    val phase2 by inf.animateFloat(0f, (2f * Math.PI).toFloat(),
        infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "p2")

    val barCount = 46
    // Natural waveform envelope: peaks in the middle, tapers at edges
    val envelope = remember(barCount) {
        List(barCount) { i ->
            val pos    = i.toFloat() / (barCount - 1)           // 0..1
            val center = 1f - (2f * pos - 1f).let { it * it }  // bell: 0 at edges, 1 at center
            val detail = 0.25f + 0.75f * kotlin.math.abs(kotlin.math.sin(i * 1.3 + 0.5)).toFloat()
            (0.15f + 0.85f * center * detail).coerceIn(0.12f, 1f)
        }
    }

    androidx.compose.foundation.Canvas(modifier = modifier) {
        val totalGap  = size.width * 0.28f
        val barW      = (size.width - totalGap) / barCount
        val gap       = totalGap / (barCount - 1)
        val playedX   = size.width * progress.coerceIn(0f, 1f)
        val maxH      = size.height * 0.88f
        val minH      = size.height * 0.12f
        val midY      = size.height / 2f

        for (i in 0 until barCount) {
            val left   = i * (barW + gap)
            val cx     = left + barW / 2f
            val played = cx <= playedX

            // Animate height only on played bars when music is playing
            val wave = if (played && isPlaying) {
                val s1 = kotlin.math.sin((phase1 + i * 0.55).toDouble()).toFloat()
                val s2 = kotlin.math.sin((phase2 + i * 0.31).toDouble()).toFloat()
                (s1 * 0.35f + s2 * 0.15f)  // combined gives organic feel
            } else 0f

            val h = ((envelope[i] + wave) * maxH).coerceIn(minH, maxH)

            // Color: played = gradient lavender→icyblue, unplayed = dim purple
            val color = if (played) {
                val t = (cx / playedX.coerceAtLeast(0.001f)).coerceIn(0f, 1f)
                androidx.compose.ui.graphics.lerp(LavenderMist, IcyBlue, t * 0.7f)
            } else {
                DuskPurple.copy(alpha = if (isPlaying) 0.35f else 0.45f)
            }

            drawRoundRect(
                color        = color,
                topLeft      = androidx.compose.ui.geometry.Offset(left, midY - h / 2f),
                size         = androidx.compose.ui.geometry.Size(barW, h),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW / 2f)
            )
        }

        // Playhead dot: glowing circle at the progress point
        if (progress > 0.01f && progress < 0.99f) {
            drawCircle(
                color  = StarWhite.copy(alpha = 0.9f),
                radius = size.height * 0.22f,
                center = androidx.compose.ui.geometry.Offset(playedX, midY)
            )
            drawCircle(
                color  = LavenderMist.copy(alpha = 0.4f),
                radius = size.height * 0.38f,
                center = androidx.compose.ui.geometry.Offset(playedX, midY)
            )
        }
    }
}

// ── Glowing divider ────────────────────────────────────────────────────────
@Composable
fun GlowDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(Color.Transparent, LavenderMist.copy(alpha = 0.3f), IcyBlue.copy(alpha = 0.2f), Color.Transparent)
                )
            )
    )
}

@Composable
fun HertaBottomBar(navController: androidx.navigation.NavController, currentRoute: String) {
    NavigationBar(
        containerColor = MidnightPurple,
        tonalElevation = 0.dp,
        modifier = Modifier.shadow(16.dp, ambientColor = RoyalPurple.copy(alpha = 0.4f))
    ) {
        val items = listOf(
            Triple(Screen.Home.route,       Icons.Default.Home,          "Home"),
            Triple(Screen.Library.route,    Icons.Default.LibraryMusic,  "Library"),
            Triple(Screen.Search.route,     Icons.Default.Search,        "Search"),
            Triple(Screen.AiFeatures.route, Icons.Default.AutoAwesome,   "AI"),
        )
        items.forEach { (route, icon, label) ->
            val selected = currentRoute == route
            NavigationBarItem(
                selected = selected,
                onClick  = { if (!selected) navController.navigate(route) { launchSingleTop = true } },
                icon = {
                    Box(contentAlignment = Alignment.Center) {
                        if (selected) {
                            Box(
                                modifier = Modifier.size(36.dp)
                                    .background(LavenderMist.copy(alpha = 0.15f), CircleShape)
                            )
                        }
                        Icon(icon, label, modifier = Modifier.size(22.dp))
                    }
                },
                label = { Text(label, fontSize = 10.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor   = LavenderMist,
                    selectedTextColor   = LavenderMist,
                    unselectedIconColor = VioletGlow.copy(alpha = 0.6f),
                    unselectedTextColor = VioletGlow.copy(alpha = 0.6f),
                    indicatorColor      = Color.Transparent
                )
            )
        }
    }
}

@Composable
fun MoodPill(mood: String, emoji: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = DuskPurple),
        elevation = CardDefaults.cardElevation(6.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(emoji, fontSize = 20.sp)
            Spacer(Modifier.width(6.dp))
            Text(mood, style = MaterialTheme.typography.labelLarge.copy(color = LavenderMist, fontWeight = FontWeight.SemiBold))
        }
    }
}

@Composable
fun SongCard(song: Song, onClick: () -> Unit) {
    Card(
        modifier = Modifier.width(148.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MidnightPurple),
        elevation = CardDefaults.cardElevation(6.dp)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(148.dp)) {
                if (song.albumArtUri != null) {
                    AsyncImage(
                        model = song.albumArtUri, contentDescription = null,
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize()
                            .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                            .background(Brush.radialGradient(listOf(RoyalPurple, DeepSpace))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.MusicNote, null, tint = LavenderMist.copy(alpha = 0.4f), modifier = Modifier.size(40.dp))
                    }
                }
                // Bottom gradient overlay
                Box(
                    modifier = Modifier.fillMaxWidth().height(60.dp).align(Alignment.BottomCenter)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, MidnightPurple)))
                )
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(song.title, style = MaterialTheme.typography.bodyMedium.copy(color = StarWhite, fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song.artist, style = MaterialTheme.typography.bodySmall.copy(color = VioletGlow), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier) {
    Text(title, style = MaterialTheme.typography.titleMedium.copy(color = StarWhite, fontWeight = FontWeight.Bold), modifier = modifier)
}

@Composable
fun QuickCard(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MidnightPurple),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, null, tint = LavenderMist, modifier = Modifier.size(26.dp))
            Spacer(Modifier.height(6.dp))
            Text(title, style = MaterialTheme.typography.bodySmall.copy(color = StarWhite, fontWeight = FontWeight.Medium), textAlign = TextAlign.Center)
        }
    }
}

fun formatDuration(ms: Long): String {
    val s = ms / 1000
    return "%d:%02d".format(s / 60, s % 60)
}
