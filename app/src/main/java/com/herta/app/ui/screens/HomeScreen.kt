package com.herta.app.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.herta.app.data.models.Song
import com.herta.app.data.models.moods
import com.herta.app.ui.components.*
import com.herta.app.ui.navigation.Screen
import com.herta.app.ui.theme.*
import com.herta.app.viewmodel.MainViewModel
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(navController: NavController, viewModel: MainViewModel = hiltViewModel(), inPager: Boolean = false) {
    val allSongs       by viewModel.allSongs.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val mostPlayed     by viewModel.mostPlayed.collectAsStateWithLifecycle()
    val playerState    by viewModel.playerState.collectAsStateWithLifecycle()
    val uiState        by viewModel.uiState.collectAsStateWithLifecycle()
    val aiRecs         by viewModel.aiRecommendations.collectAsStateWithLifecycle()

    val listState = rememberLazyListState()
    val inf = rememberInfiniteTransition(label = "home_bg")

    // Animated nebula orbs
    val nebula1 by inf.animateFloat(0f, (2 * Math.PI).toFloat(),
        infiniteRepeatable(tween(8000, easing = LinearEasing)), label = "n1")
    val nebula2 by inf.animateFloat(0f, (2 * Math.PI).toFloat(),
        infiniteRepeatable(tween(11000, easing = LinearEasing)), label = "n2")
    val pulseAlpha by inf.animateFloat(0.4f, 0.85f,
        infiniteRepeatable(tween(2500, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pa")

    Scaffold(
        containerColor = DeepSpace,
        bottomBar = {
            if (!inPager) Column {
                AnimatedVisibility(
                    visible = playerState.currentSong != null,
                    enter = slideInVertically { it } + fadeIn(),
                    exit  = slideOutVertically { it } + fadeOut()
                ) {
                    MiniPlayer(
                        playerState = playerState,
                        onPlayPause = viewModel::togglePlayPause,
                        onSkipNext  = viewModel::skipNext,
                        onClick     = { navController.navigate(Screen.Player.route) }
                    )
                }
                HertaBottomBar(navController, Screen.Home.route)
            }
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(padding).graphicsLayer { },
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {

            // ── Hero Header ──────────────────────────────────────────────
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                ) {
                    // Deep space gradient bg
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.verticalGradient(listOf(Color(0xFF12073A), Color(0xFF0A0814)))
                        )
                    )
                    // Star field
                    StarField(modifier = Modifier.fillMaxSize(), isScrolling = listState.isScrollInProgress)

                    // Nebula orbs
                    Box(
                        modifier = Modifier.size(220.dp)
                            .offset(x = (sin(nebula1) * 30 + 20).dp, y = (-40).dp)
                            .alpha(0.12f)
                            .background(RoyalPurple, CircleShape)
                            .align(Alignment.TopEnd)
                    )
                    Box(
                        modifier = Modifier.size(160.dp)
                            .offset(x = (-10).dp, y = (sin(nebula2) * 20 + 30).dp)
                            .alpha(0.08f)
                            .background(IcyBlue, CircleShape)
                            .align(Alignment.CenterStart)
                    )

                    // Content
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        // Herta badge
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(8.dp)
                                    .background(IcyBlue.copy(alpha = pulseAlpha), CircleShape)
                                    .shadow(4.dp, CircleShape, ambientColor = IcyBlue, spotColor = IcyBlue)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "HERTA MUSIC",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = IcyBlue, letterSpacing = 3.sp, fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = goodTimeOfDay(),
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = LavenderMist.copy(alpha = 0.8f)
                            )
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Your Universe\nof Music",
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = StarWhite,
                                lineHeight = 50.sp
                            )
                        )
                        Spacer(Modifier.height(16.dp))

                        if (uiState.isScanning) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), color = LavenderMist, strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text(uiState.scanProgress, style = MaterialTheme.typography.bodySmall.copy(color = LavenderMist))
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = viewModel::scanMedia,
                                    colors = ButtonDefaults.buttonColors(containerColor = LavenderMist),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Refresh, null, tint = DeepSpace, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Scan", color = DeepSpace, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { if (allSongs.isNotEmpty()) viewModel.playSong(allSongs.shuffled().first(), allSongs.shuffled()) },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = LavenderMist),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, LavenderMist.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Shuffle, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Shuffle All")
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "${allSongs.size} songs in orbit",
                            style = MaterialTheme.typography.bodySmall.copy(color = VioletGlow)
                        )
                    }
                }
            }

            // ── Mood Selector ────────────────────────────────────────────
            item { Spacer(Modifier.height(24.dp)) }
            item {
                Text(
                    "  Play By Mood",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = StarWhite, fontWeight = FontWeight.Bold
                    )
                )
                Spacer(Modifier.height(12.dp))
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(moods) { mood ->
                        MoodPill(mood.name, mood.emoji) {
                            navController.navigate(Screen.MoodPlayer.createRoute(mood.name.lowercase()))
                        }
                    }
                }
            }

            // ── Recently Played ───────────────────────────────────────────
            if (recentlyPlayed.isNotEmpty()) {
                item { SectionTitle("Recently Played", Modifier.padding(top = 28.dp, start = 16.dp, end = 16.dp)) }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(recentlyPlayed.take(10), key = { it.id }) { song ->
                            SongCard(song) { viewModel.playSong(song, recentlyPlayed) }
                        }
                    }
                }
            }

            // ── AI Picks ──────────────────────────────────────────────────
            if (aiRecs.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.padding(top = 28.dp, start = 16.dp, end = 16.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.AutoAwesome, null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("AI Picks For You", style = MaterialTheme.typography.titleMedium.copy(color = StarWhite, fontWeight = FontWeight.Bold))
                    }
                }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(aiRecs.take(10), key = { it.id }) { song ->
                            SongCard(song) { viewModel.playSong(song, aiRecs) }
                        }
                    }
                }
            }

            // ── Most Played ───────────────────────────────────────────────
            if (mostPlayed.isNotEmpty()) {
                item { SectionTitle("Most Played", Modifier.padding(top = 28.dp, start = 16.dp, end = 16.dp, bottom = 8.dp)) }
                items(mostPlayed.take(6), key = { "mp_${it.id}" }) { song ->
                    SongListItem(
                        song = song,
                        isPlaying = playerState.currentSong?.id == song.id,
                        onClick = { viewModel.playSong(song, mostPlayed) }
                    )
                }
            }

            // ── Quick Access ──────────────────────────────────────────────
            item {
                Spacer(Modifier.height(28.dp))
                Text("  Quick Access", style = MaterialTheme.typography.titleMedium.copy(color = StarWhite, fontWeight = FontWeight.Bold))
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickCard("Playlists",   Icons.Default.PlaylistPlay, Modifier.weight(1f)) { navController.navigate(Screen.Playlists.route) }
                    QuickCard("Favorites",   Icons.Default.Favorite,     Modifier.weight(1f)) { navController.navigate(Screen.Favorites.route) }
                    QuickCard("Other Audio", Icons.Default.VolumeUp,     Modifier.weight(1f)) { navController.navigate(Screen.MiscAudio.route) }
                }
            }
        }
    }
}

// ── Reusable sub-composables ───────────────────────────────────────────────

@Composable
fun HertaBottomBar(navController: NavController, currentRoute: String) {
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
    val inf = rememberInfiniteTransition(label = "mood")
    val glow by inf.animateFloat(0.6f, 1f,
        infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "g")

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
            Text(title, style = MaterialTheme.typography.bodySmall.copy(color = StarWhite, fontWeight = FontWeight.Medium), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

private fun goodTimeOfDay(): String {
    val h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    return when { h < 12 -> "Good Morning ✨"; h < 17 -> "Good Afternoon ✨"; else -> "Good Evening ✨" }
}
