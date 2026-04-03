package com.herta.app.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.herta.app.data.models.Song
import com.herta.app.data.models.moods
import com.herta.app.ui.components.MiniPlayer
import com.herta.app.ui.components.StarField
import com.herta.app.ui.navigation.Screen
import com.herta.app.ui.theme.*
import com.herta.app.viewmodel.MainViewModel
import kotlin.math.sin
import kotlinx.coroutines.launch

// ── AI FEATURES HUB ────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun AiFeaturesScreen(navController: NavController, viewModel: MainViewModel = hiltViewModel(), inPager: Boolean = false) {
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val uiState     by viewModel.uiState.collectAsStateWithLifecycle()
    val allSongs    by viewModel.allSongs.collectAsStateWithLifecycle()
    val aiRecs      by viewModel.aiRecommendations.collectAsStateWithLifecycle()

    val inf = rememberInfiniteTransition(label = "ai_hub")
    val orbPhase by inf.animateFloat(0f, (2 * Math.PI).toFloat(),
        infiniteRepeatable(tween(5000, easing = LinearEasing)), label = "orb")
    val pulse by inf.animateFloat(0.7f, 1f,
        infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "p")

    Scaffold(
        containerColor = DeepSpace,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, null, tint = GoldAccent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Herta AI", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MidnightPurple, titleContentColor = StarWhite)
            )
        },
        bottomBar = {
            if (!inPager) Column {
                AnimatedVisibility(visible = playerState.currentSong != null,
                    enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
                    MiniPlayer(playerState = playerState, onPlayPause = viewModel::togglePlayPause,
                        onSkipNext = viewModel::skipNext, onClick = { navController.navigate(Screen.Player.route) })
                }
                HertaBottomBar(navController, Screen.AiFeatures.route)
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero banner
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().height(170.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF1A0A4A), Color(0xFF0D1535), Color(0xFF0A0814))))
                ) {
                    StarField(modifier = Modifier.fillMaxSize(), starCount = 30)
                    Box(
                        modifier = Modifier.size(100.dp).align(Alignment.TopEnd)
                            .offset(x = (sin(orbPhase) * 10 + 20).dp, y = (-20).dp)
                            .alpha(0.18f).background(LavenderMist, CircleShape)
                    )
                    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
                        Box(
                            Modifier.size(52.dp).scale(pulse)
                                .background(LavenderMist.copy(alpha = 0.15f), CircleShape)
                                .border(1.dp, LavenderMist.copy(alpha = 0.3f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Default.AutoAwesome, null, tint = GoldAccent, modifier = Modifier.size(26.dp)) }
                        Spacer(Modifier.height(10.dp))
                        Text("Groq + LLaMA 3", style = MaterialTheme.typography.titleMedium.copy(color = StarWhite, fontWeight = FontWeight.Bold))
                        Text("Your intelligent music companion", style = MaterialTheme.typography.bodySmall.copy(color = LavenderMist))
                    }
                }
            }

            // Chat button
            item {
                AiCard(icon = Icons.Default.Chat, iconColor = IcyBlue,
                    title = "Chat with Herta",
                    description = "Ask anything — Herta recommends songs from your library with play buttons.",
                    buttonText = "Open Chat",
                    isLoading = false,
                    onClick = { navController.navigate(Screen.AiChat.route) })
            }

            // Success / error banner
            if (uiState.scanProgress.isNotBlank()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0E2A1A)),
                        shape = RoundedCornerShape(12.dp)) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF66BB6A), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(uiState.scanProgress, style = MaterialTheme.typography.bodySmall.copy(color = StarWhite))
                        }
                    }
                }
            }
            if (uiState.errorMessage != null) {
                item {
                    Card(modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF3A1020)),
                        shape = RoundedCornerShape(12.dp)) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.ErrorOutline, null, tint = Color(0xFFFF6B9D), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(uiState.errorMessage!!, style = MaterialTheme.typography.bodySmall.copy(color = StarWhite))
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = viewModel::clearError, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.Close, null, tint = VioletGlow, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }

            // Mood playlists
            item { Text("Generate AI Playlists", style = MaterialTheme.typography.titleSmall.copy(color = LavenderMist, letterSpacing = 1.sp)) }
            item {
                if (uiState.isLoading) {
                    Box(Modifier.fillMaxWidth().padding(16.dp), Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = LavenderMist)
                            Spacer(Modifier.height(8.dp))
                            Text("Working…", color = LavenderMist, fontSize = 12.sp)
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(moods) { mood ->
                            Card(
                                modifier = Modifier.width(112.dp).clickable {
                                    if (allSongs.isNotEmpty()) viewModel.generateAiPlaylist(mood.name)
                                    else viewModel.scanMedia()
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = DuskPurple),
                                elevation = CardDefaults.cardElevation(4.dp)
                            ) {
                                Column(Modifier.padding(12.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(mood.emoji, fontSize = 24.sp)
                                    Spacer(Modifier.height(4.dp))
                                    Text(mood.name, style = MaterialTheme.typography.bodySmall.copy(color = LavenderMist, fontWeight = FontWeight.SemiBold))
                                    Text("Generate", style = MaterialTheme.typography.bodySmall.copy(color = VioletGlow, fontSize = 10.sp))
                                }
                            }
                        }
                    }
                }
            }

            // Auto-tag
            item {
                AiCard(icon = Icons.Default.Label, iconColor = GoldAccent,
                    title = "Auto-Tag Moods",
                    description = "AI reads your song titles & artists and tags them with mood labels for mood playlists.",
                    buttonText = if (uiState.isLoading) "Tagging…" else "Tag Library",
                    isLoading = uiState.isLoading,
                    onClick = { if (!uiState.isLoading && allSongs.isNotEmpty()) viewModel.tagAllMoods() })
            }

            // Smart recommendations
            item {
                AiCard(icon = Icons.Default.ThumbUp, iconColor = RoseAura,
                    title = "Smart Recommendations",
                    description = "AI picks similar songs from your library based on what's playing.",
                    buttonText = when {
                        uiState.isLoading                -> "Working…"
                        playerState.currentSong != null  -> "Get Picks for \"${playerState.currentSong!!.title.take(18)}\""
                        else                             -> "Play a song first"
                    },
                    isLoading = uiState.isLoading,
                    onClick = {
                        if (!uiState.isLoading) {
                            playerState.currentSong?.let { viewModel.getRecommendations(it) }
                        }
                    })
            }

            // AI Recommendations result
            if (aiRecs.isNotEmpty()) {
                item {
                    Text("AI Picks", style = MaterialTheme.typography.titleSmall.copy(color = LavenderMist, letterSpacing = 1.sp))
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(aiRecs.take(10), key = { it.id }) { song ->
                            SongCard(song) { viewModel.playSong(song, aiRecs) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    title: String,
    description: String,
    buttonText: String,
    isLoading: Boolean,
    onClick: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MidnightPurple),
        elevation = CardDefaults.cardElevation(4.dp)) {
        Row(Modifier.padding(16.dp)) {
            Box(Modifier.size(44.dp)
                .background(iconColor.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                .border(1.dp, iconColor.copy(alpha = 0.25f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = iconColor, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(color = StarWhite, fontWeight = FontWeight.Bold))
                Spacer(Modifier.height(3.dp))
                Text(description, style = MaterialTheme.typography.bodySmall.copy(color = VioletGlow))
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onClick,
                    enabled = !isLoading,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = LavenderMist),
                    border = BorderStroke(1.dp, if (isLoading) DimPurple else LavenderMist.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(Modifier.size(12.dp), color = LavenderMist, strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(buttonText, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

// ── AI CHAT ────────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiChatScreen(navController: NavController, viewModel: MainViewModel = hiltViewModel()) {
    val chatHistory    by viewModel.aiChatHistory.collectAsStateWithLifecycle()
    val isLoading      by viewModel.isChatLoading.collectAsStateWithLifecycle()
    val suggestedSongs by viewModel.chatSuggestedSongs.collectAsStateWithLifecycle()
    var input          by remember { mutableStateOf("") }
    val listState      = rememberLazyListState()

    LaunchedEffect(chatHistory.size) {
        if (chatHistory.isNotEmpty()) listState.animateScrollToItem(chatHistory.size - 1)
    }

    Scaffold(
        containerColor = DeepSpace,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(34.dp)
                            .background(Brush.radialGradient(listOf(LavenderMist, RoyalPurple)), CircleShape),
                            contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.AutoAwesome, null, tint = DeepSpace, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Herta", style = MaterialTheme.typography.titleMedium.copy(color = StarWhite, fontWeight = FontWeight.Bold))
                            Text("AI Music Companion", style = MaterialTheme.typography.bodySmall.copy(color = LavenderMist, fontSize = 10.sp))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MidnightPurple),
                navigationIcon = {
                    IconButton(onClick = { navController.navigateUp() }) {
                        Icon(Icons.Default.ArrowBack, null, tint = LavenderMist)
                    }
                }
            )
        },
        bottomBar = {
            Column(Modifier.background(MidnightPurple).navigationBarsPadding()) {
                // Suggested songs strip (appears above input when AI suggests songs)
                AnimatedVisibility(visible = suggestedSongs.isNotEmpty(),
                    enter = slideInVertically { it } + fadeIn(tween(200)),
                    exit  = slideOutVertically { it } + fadeOut(tween(150))
                ) {
                    Column {
                        HorizontalDivider(color = DimPurple.copy(alpha = 0.4f))
                        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.MusicNote, null, tint = GoldAccent, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Tap to play:", style = MaterialTheme.typography.bodySmall.copy(color = GoldAccent, fontWeight = FontWeight.SemiBold))
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(suggestedSongs, key = { it.id }) { song ->
                                ChatSongChip(song) { viewModel.playSong(song, suggestedSongs) }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }

                // Input row
                Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = input, onValueChange = { input = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Ask Herta anything…", color = VioletGlow) },
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LavenderMist, unfocusedBorderColor = DimPurple,
                            focusedTextColor = StarWhite, unfocusedTextColor = StarWhite,
                            cursorColor = LavenderMist, focusedContainerColor = DuskPurple, unfocusedContainerColor = DuskPurple
                        ),
                        maxLines = 3
                    )
                    Spacer(Modifier.width(8.dp))
                    AnimatedContent(isLoading, label = "send") { loading ->
                        if (loading) {
                            CircularProgressIndicator(Modifier.size(44.dp), color = LavenderMist, strokeWidth = 3.dp)
                        } else {
                            Box(
                                Modifier.size(44.dp)
                                    .background(Brush.radialGradient(listOf(LavenderMist, RoyalPurple)), CircleShape)
                                    .clickable {
                                        if (input.isNotBlank()) { viewModel.sendChatMessage(input); input = "" }
                                    },
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Default.Send, null, tint = DeepSpace, modifier = Modifier.size(20.dp)) }
                        }
                    }
                }
            }
        }
    ) { padding ->
        if (chatHistory.isEmpty()) {
            // Empty state
            Box(Modifier.fillMaxSize().padding(padding)) {
                StarField(Modifier.fillMaxSize(), starCount = 40)
                Column(
                    Modifier.fillMaxSize().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    val inf = rememberInfiniteTransition(label = "idle")
                    val p by inf.animateFloat(0.88f, 1f,
                        infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "p")
                    Box(Modifier.size(72.dp).scale(p)
                        .background(Brush.radialGradient(listOf(LavenderMist, RoyalPurple)), CircleShape),
                        contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.AutoAwesome, null, tint = DeepSpace, modifier = Modifier.size(32.dp))
                    }
                    Spacer(Modifier.height(20.dp))
                    Text("Hey! I'm Herta 🎵", style = MaterialTheme.typography.titleLarge.copy(color = StarWhite, fontWeight = FontWeight.ExtraBold))
                    Spacer(Modifier.height(6.dp))
                    Text("Ask me to recommend songs — I'll suggest ones from your library with play buttons!",
                        style = MaterialTheme.typography.bodyMedium.copy(color = LavenderMist, textAlign = TextAlign.Center))
                    Spacer(Modifier.height(28.dp))
                    listOf(
                        "Recommend me something chill",
                        "What should I play for studying?",
                        "Suggest upbeat songs for a workout"
                    ).forEach { prompt ->
                        OutlinedButton(
                            onClick = { viewModel.sendChatMessage(prompt) },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = LavenderMist),
                            border = BorderStroke(1.dp, DimPurple),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text(prompt, fontSize = 13.sp) }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(chatHistory, key = { it.hashCode() }) { (role, message) ->
                    ChatBubble(role, message)
                }
                if (isLoading) {
                    item { Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(28.dp).background(Brush.radialGradient(listOf(LavenderMist, RoyalPurple)), CircleShape), Alignment.Center) {
                            Icon(Icons.Default.AutoAwesome, null, tint = DeepSpace, modifier = Modifier.size(14.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        TypingDots()
                    }}
                }
            }
        }
    }
}

@Composable
private fun ChatSongChip(song: Song, onClick: () -> Unit) {
    Card(
        modifier = Modifier.width(160.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = DuskPurple),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(8.dp))
                .background(MidnightPurple)) {
                if (song.albumArtUri != null) {
                    AsyncImage(model = song.albumArtUri, contentDescription = null,
                        modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.MusicNote, null, tint = LavenderMist.copy(alpha = 0.5f), modifier = Modifier.size(18.dp))
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(song.title, color = StarWhite, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song.artist, color = VioletGlow, fontSize = 10.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Default.PlayArrow, null, tint = LavenderMist, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun ChatBubble(role: String, message: String) {
    val isUser = role == "user"
    Row(Modifier.fillMaxWidth(), if (isUser) Arrangement.End else Arrangement.Start) {
        if (!isUser) {
            Box(Modifier.size(26.dp).background(Brush.radialGradient(listOf(LavenderMist, RoyalPurple)), CircleShape), Alignment.Center) {
                Icon(Icons.Default.AutoAwesome, null, tint = DeepSpace, modifier = Modifier.size(13.dp))
            }
            Spacer(Modifier.width(8.dp))
        }
        val bubbleShape = RoundedCornerShape(
            topStart = if (isUser) 16.dp else 4.dp, topEnd = if (isUser) 4.dp else 16.dp,
            bottomStart = 16.dp, bottomEnd = 16.dp
        )
        Box(
            modifier = Modifier.widthIn(max = 270.dp)
                .background(
                    if (isUser) Brush.linearGradient(listOf(RoyalPurple.copy(alpha = 0.9f), DuskPurple))
                    else Brush.linearGradient(listOf(MidnightPurple, DuskPurple.copy(alpha = 0.8f))),
                    bubbleShape
                )
                .border(1.dp, if (isUser) LavenderMist.copy(alpha = 0.3f) else DimPurple.copy(alpha = 0.5f), bubbleShape)
                .padding(12.dp)
        ) {
            Text(message, style = MaterialTheme.typography.bodyMedium.copy(color = StarWhite))
        }
    }
}

@Composable
private fun TypingDots() {
    val inf = rememberInfiniteTransition(label = "dots")
    val dots = List(3) { i ->
        inf.animateFloat(0.2f, 1f,
            infiniteRepeatable(tween(500), RepeatMode.Reverse, StartOffset(i * 160)), label = "d$i")
    }
    Box(Modifier.background(MidnightPurple, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            dots.forEach { a ->
                Box(Modifier.size(7.dp).alpha(a.value).background(Brush.radialGradient(listOf(IcyBlue, LavenderMist)), CircleShape))
            }
        }
    }
}
