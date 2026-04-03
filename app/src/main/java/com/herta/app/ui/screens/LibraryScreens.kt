package com.herta.app.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.herta.app.data.models.Playlist
import com.herta.app.data.models.Song
import com.herta.app.ui.components.*
import com.herta.app.ui.navigation.Screen
import com.herta.app.ui.theme.*
import com.herta.app.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// ── Shared scaffold ─────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HertaScaffold(
    title: String,
    navController: NavController,
    currentRoute: String = "",
    viewModel: MainViewModel,
    showBottomNav: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    Scaffold(
        containerColor = DeepSpace,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = StarWhite) },
                navigationIcon = {
                    IconButton(onClick = { navController.navigateUp() }) {
                        Icon(Icons.Default.ArrowBack, null, tint = LavenderMist)
                    }
                },
                actions = actions,
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MidnightPurple)
            )
        },
        bottomBar = {
            if (showBottomNav) Column {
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
                HertaBottomBar(navController, currentRoute)
            }
        },
        content = content
    )
}

// ── LIBRARY ──────────────────────────────────────────────────────────────────
@Composable
fun LibraryScreen(navController: NavController, viewModel: MainViewModel = hiltViewModel(), inPager: Boolean = false) {
    val allSongs   by viewModel.allSongs.collectAsStateWithLifecycle()
    val allAlbums  by viewModel.allAlbums.collectAsStateWithLifecycle()
    val allArtists by viewModel.allArtists.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) }

    HertaScaffold("Library", navController, Screen.Library.route, viewModel, showBottomNav = !inPager) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            TabRow(
                selectedTabIndex = tab,
                containerColor   = MidnightPurple,
                contentColor     = LavenderMist,
                indicator = { positions ->
                    Box(
                        Modifier.tabIndicatorOffset(positions[tab])
                            .height(3.dp).padding(horizontal = 24.dp)
                            .background(LavenderMist, RoundedCornerShape(2.dp))
                    )
                }
            ) {
                listOf("Songs", "Albums", "Artists").forEachIndexed { i, t ->
                    Tab(selected = tab == i, onClick = { tab = i },
                        text = {
                            Text(t,
                                color      = if (tab == i) LavenderMist else VioletGlow.copy(alpha = 0.6f),
                                fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Normal)
                        }
                    )
                }
            }
            AnimatedContent(tab,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(200)) },
                label = "library_tab"
            ) { t ->
                when (t) {
                    0 -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 80.dp)) {
                        items(allSongs, key = { it.id }) { song ->
                            SongListItem(
                                song      = song,
                                isPlaying = playerState.currentSong?.id == song.id,
                                onClick   = { viewModel.playSong(song, allSongs) }
                            )
                            GlowDivider()
                        }
                    }
                    1 -> LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 80.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement   = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(allAlbums) { album ->
                            Card(
                                modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                                    .clickable { navController.navigate(Screen.AlbumDetail.createRoute(album)) },
                                colors = CardDefaults.cardColors(containerColor = MidnightPurple),
                                shape  = RoundedCornerShape(14.dp),
                                elevation = CardDefaults.cardElevation(4.dp)
                            ) {
                                Box(Modifier.fillMaxSize()
                                    .background(Brush.radialGradient(listOf(DuskPurple, MidnightPurple))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(12.dp)) {
                                        Icon(Icons.Default.Album, null, tint = LavenderMist, modifier = Modifier.size(36.dp))
                                        Spacer(Modifier.height(8.dp))
                                        Text(album, color = StarWhite, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                            fontWeight = FontWeight.SemiBold, fontSize = 12.sp,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                    }
                                }
                            }
                        }
                    }
                    2 -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 80.dp)) {
                        items(allArtists) { artist ->
                            ListItem(
                                headlineContent   = { Text(artist, color = StarWhite) },
                                leadingContent    = {
                                    Box(Modifier.size(40.dp).background(Brush.radialGradient(listOf(DuskPurple, MidnightPurple)), CircleShape),
                                        contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Person, null, tint = LavenderMist)
                                    }
                                },
                                colors   = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable { navController.navigate(Screen.ArtistDetail.createRoute(artist)) }
                            )
                            GlowDivider()
                        }
                    }
                }
            }
        }
    }
}

// ── SEARCH ────────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(navController: NavController, viewModel: MainViewModel = hiltViewModel(), inPager: Boolean = false) {
    val query       by viewModel.searchQuery.collectAsStateWithLifecycle()
    val results     by viewModel.searchResults.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = DeepSpace,
        bottomBar = {
            if (!inPager) Column {
                AnimatedVisibility(visible = playerState.currentSong != null,
                    enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
                    MiniPlayer(playerState = playerState, onPlayPause = viewModel::togglePlayPause,
                        onSkipNext = viewModel::skipNext, onClick = { navController.navigate(Screen.Player.route) })
                }
                HertaBottomBar(navController, Screen.Search.route)
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding)
                .background(DeepSpace) // explicitly set — prevents white flash
        ) {
            Spacer(Modifier.height(20.dp))
            Text(
                "  Search",
                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold, color = StarWhite),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::setSearchQuery,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                placeholder = { Text("Songs, artists, albums…", color = VioletGlow) },
                leadingIcon  = { Icon(Icons.Default.Search, null, tint = LavenderMist) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setSearchQuery("") }) {
                            Icon(Icons.Default.Clear, null, tint = VioletGlow)
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor      = LavenderMist,
                    unfocusedBorderColor    = DimPurple,
                    focusedTextColor        = StarWhite,
                    unfocusedTextColor      = StarWhite,
                    cursorColor             = LavenderMist,
                    focusedContainerColor   = MidnightPurple,
                    unfocusedContainerColor = MidnightPurple
                )
            )
            Spacer(Modifier.height(12.dp))

            AnimatedContent(
                targetState = when {
                    query.isBlank()      -> "idle"
                    results.isEmpty()    -> "empty"
                    else                 -> "results"
                },
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                label = "search_state"
            ) { state ->
                when (state) {
                    "idle" -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Search, null, tint = VioletGlow.copy(alpha = 0.4f), modifier = Modifier.size(64.dp))
                            Spacer(Modifier.height(12.dp))
                            Text("Type to search your library", color = VioletGlow.copy(alpha = 0.5f))
                        }
                    }
                    "empty" -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.SearchOff, null, tint = VioletGlow.copy(alpha = 0.4f), modifier = Modifier.size(64.dp))
                            Spacer(Modifier.height(12.dp))
                            Text("No results for \"$query\"", color = VioletGlow.copy(alpha = 0.6f))
                        }
                    }
                    else -> Column {
                        Text(
                            "  ${results.size} results",
                            style = MaterialTheme.typography.bodySmall.copy(color = VioletGlow),
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        LazyColumn {
                            items(results, key = { it.id }) { song ->
                                SongListItem(
                                    song      = song,
                                    isPlaying = playerState.currentSong?.id == song.id,
                                    onClick   = { viewModel.playSong(song, results) }
                                )
                                GlowDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── PLAYLISTS ─────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistsScreen(navController: NavController, viewModel: MainViewModel = hiltViewModel()) {
    val playlists   by viewModel.allPlaylists.collectAsStateWithLifecycle()
    var showDialog  by remember { mutableStateOf(false) }
    var newName     by remember { mutableStateOf("") }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("New Playlist", color = StarWhite) },
            text  = {
                OutlinedTextField(
                    value = newName, onValueChange = { newName = it },
                    placeholder = { Text("Playlist name", color = VioletGlow) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LavenderMist, unfocusedBorderColor = DimPurple,
                        focusedTextColor   = StarWhite,    unfocusedTextColor   = StarWhite
                    )
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (newName.isNotBlank()) { viewModel.createPlaylist(newName); newName = ""; showDialog = false }
                }, colors = ButtonDefaults.buttonColors(containerColor = LavenderMist)) {
                    Text("Create", color = DeepSpace)
                }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel", color = VioletGlow) } },
            containerColor = MidnightPurple
        )
    }

    HertaScaffold("Playlists", navController, Screen.Playlists.route, viewModel, showBottomNav = true,
        actions = {
            IconButton(onClick = { showDialog = true }) {
                Icon(Icons.Default.Add, null, tint = LavenderMist)
            }
        }
    ) { padding ->
        if (playlists.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.PlaylistAdd, null, tint = VioletGlow, modifier = Modifier.size(64.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("No playlists yet", color = VioletGlow)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { showDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = LavenderMist)) {
                        Text("Create Playlist", color = DeepSpace)
                    }
                }
            }
        } else {
            LazyColumn(Modifier.padding(padding)) {
                items(playlists, key = { it.id }) { playlist ->
                    PlaylistRow(playlist,
                        onClick = { navController.navigate(Screen.PlaylistDetail.createRoute(playlist.id)) },
                        onDelete = { viewModel.deletePlaylist(playlist) }
                    )
                    GlowDivider()
                }
            }
        }
    }
}

@Composable
private fun PlaylistRow(playlist: Playlist, onClick: () -> Unit, onDelete: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Playlist?", color = StarWhite) },
            text  = { Text("This cannot be undone.", color = VioletGlow) },
            confirmButton = {
                Button(onClick = { onDelete(); showDeleteDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF6B9D))) {
                    Text("Delete", color = StarWhite)
                }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel", color = VioletGlow) } },
            containerColor = MidnightPurple
        )
    }
    ListItem(
        headlineContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(playlist.name, color = StarWhite, fontWeight = FontWeight.SemiBold)
                if (playlist.isAiGenerated) {
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Default.AutoAwesome, null, tint = GoldAccent, modifier = Modifier.size(14.dp))
                }
            }
        },
        supportingContent = { Text(playlist.description.ifBlank { "Manual playlist" }, color = VioletGlow, fontSize = 12.sp) },
        leadingContent = {
            Box(Modifier.size(48.dp)
                .background(Brush.linearGradient(listOf(RoyalPurple, DuskPurple)), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center) {
                Icon(Icons.Default.PlaylistPlay, null, tint = LavenderMist)
            }
        },
        trailingContent = {
            IconButton(onClick = { showDeleteDialog = true }) {
                Icon(Icons.Default.DeleteOutline, null, tint = VioletGlow.copy(alpha = 0.5f), modifier = Modifier.size(20.dp))
            }
        },
        colors   = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick)
    )
}

// ── PLAYLIST DETAIL with swipe-to-remove + add songs dialog ──────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(
    navController: NavController,
    playlistId: Long,
    viewModel: MainViewModel = hiltViewModel()
) {
    val songs       by viewModel.getSongsInPlaylist(playlistId).collectAsStateWithLifecycle(emptyList())
    val allSongs    by viewModel.allSongs.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var searchFilter  by remember { mutableStateOf("") }

    if (showAddDialog) {
        val filtered = if (searchFilter.isBlank()) allSongs
        else allSongs.filter { it.title.contains(searchFilter, true) || it.artist.contains(searchFilter, true) }
        val inPlaylist = songs.map { it.id }.toSet()

        AlertDialog(
            onDismissRequest = { showAddDialog = false; searchFilter = "" },
            title = { Text("Add Songs", color = StarWhite) },
            text  = {
                Column {
                    OutlinedTextField(
                        value = searchFilter, onValueChange = { searchFilter = it },
                        placeholder = { Text("Search…", color = VioletGlow) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LavenderMist, unfocusedBorderColor = DimPurple,
                            focusedTextColor = StarWhite, unfocusedTextColor = StarWhite
                        ),
                        shape = RoundedCornerShape(10.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(Modifier.heightIn(max = 380.dp)) {
                        items(filtered, key = { it.id }) { song ->
                            val already = song.id in inPlaylist
                            Row(
                                Modifier.fillMaxWidth().clickable {
                                    if (!already) viewModel.addToPlaylist(playlistId, song.id)
                                    else viewModel.removeFromPlaylist(playlistId, song.id)
                                }.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = already,
                                    onCheckedChange = {
                                        if (!already) viewModel.addToPlaylist(playlistId, song.id)
                                        else viewModel.removeFromPlaylist(playlistId, song.id)
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = LavenderMist, uncheckedColor = DimPurple)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(song.title, color = StarWhite, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
                                    Text(song.artist, color = VioletGlow, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showAddDialog = false; searchFilter = "" },
                    colors = ButtonDefaults.buttonColors(containerColor = LavenderMist)) {
                    Text("Done", color = DeepSpace)
                }
            },
            containerColor = MidnightPurple
        )
    }

    HertaScaffold("Playlist", navController, "", viewModel,
        actions = {
            IconButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, null, tint = LavenderMist)
            }
            if (songs.isNotEmpty()) {
                IconButton(onClick = { viewModel.playSong(songs.first(), songs) }) {
                    Icon(Icons.Default.PlayArrow, null, tint = LavenderMist)
                }
            }
        }
    ) { padding ->
        if (songs.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.LibraryAdd, null, tint = VioletGlow, modifier = Modifier.size(56.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("Playlist is empty", color = VioletGlow)
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = LavenderMist),
                        border = BorderStroke(1.dp, LavenderMist.copy(alpha = 0.4f))
                    ) { Text("Add Songs") }
                }
            }
        } else {
            Column(Modifier.padding(padding)) {
                // Hint
                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.SwipeLeft, null, tint = VioletGlow.copy(alpha = 0.5f), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Swipe left to remove", style = MaterialTheme.typography.bodySmall.copy(color = VioletGlow.copy(alpha = 0.5f)))
                }
                LazyColumn {
                    items(songs, key = { it.id }) { song ->
                        SwipeToRemoveItem(
                            onRemove = { viewModel.removeFromPlaylist(playlistId, song.id) }
                        ) {
                            SongListItem(
                                song      = song,
                                isPlaying = playerState.currentSong?.id == song.id,
                                onClick   = { viewModel.playSong(song, songs) }
                            )
                        }
                        GlowDivider()
                    }
                }
            }
        }
    }
}

// ── Swipe-to-remove wrapper ────────────────────────────────────────────────
@Composable
fun SwipeToRemoveItem(onRemove: () -> Unit, content: @Composable () -> Unit) {
    var offsetX by remember { mutableFloatStateOf(0f) }
    val animOffset by animateFloatAsState(offsetX, spring(Spring.DampingRatioMediumBouncy), label = "swipe")
    val threshold = -250f
    val removeAlpha = (-animOffset / (-threshold)).coerceIn(0f, 1f)

    Box(Modifier.fillMaxWidth()) {
        // Red delete background revealed by swipe
        Box(
            Modifier.fillMaxHeight().width(80.dp).align(Alignment.CenterEnd)
                .background(Color(0xFFFF4466).copy(alpha = removeAlpha), RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Delete, null, tint = StarWhite.copy(alpha = removeAlpha), modifier = Modifier.size(24.dp))
        }

        Box(
            Modifier
                .fillMaxWidth()
                .offset { IntOffset(animOffset.roundToInt(), 0) }
                .background(DeepSpace)
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        offsetX = (offsetX + delta).coerceIn(threshold, 0f)
                    },
                    onDragStopped = {
                        if (offsetX < threshold * 0.7f) {
                            onRemove()
                            offsetX = 0f
                        } else {
                            offsetX = 0f
                        }
                    }
                )
        ) {
            content()
        }
    }
}

// ── ALBUM DETAIL ──────────────────────────────────────────────────────────────
@Composable
fun AlbumDetailScreen(navController: NavController, albumName: String, viewModel: MainViewModel = hiltViewModel()) {
    val songs       by viewModel.getSongsByAlbum(albumName).collectAsStateWithLifecycle(emptyList())
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    HertaScaffold(albumName, navController, "", viewModel,
        actions = {
            if (songs.isNotEmpty()) IconButton(onClick = { viewModel.playSong(songs.first(), songs) }) {
                Icon(Icons.Default.PlayArrow, null, tint = LavenderMist)
            }
        }
    ) { padding ->
        LazyColumn(Modifier.padding(padding)) {
            items(songs, key = { it.id }) { song ->
                SongListItem(song = song, isPlaying = playerState.currentSong?.id == song.id, onClick = { viewModel.playSong(song, songs) })
                GlowDivider()
            }
        }
    }
}

// ── ARTIST DETAIL ─────────────────────────────────────────────────────────────
@Composable
fun ArtistDetailScreen(navController: NavController, artistName: String, viewModel: MainViewModel = hiltViewModel()) {
    val songs       by viewModel.getSongsByArtist(artistName).collectAsStateWithLifecycle(emptyList())
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    HertaScaffold(artistName, navController, "", viewModel,
        actions = {
            if (songs.isNotEmpty()) IconButton(onClick = { viewModel.playSong(songs.first(), songs) }) {
                Icon(Icons.Default.PlayArrow, null, tint = LavenderMist)
            }
        }
    ) { padding ->
        LazyColumn(Modifier.padding(padding)) {
            items(songs, key = { it.id }) { song ->
                SongListItem(song = song, isPlaying = playerState.currentSong?.id == song.id, onClick = { viewModel.playSong(song, songs) })
                GlowDivider()
            }
        }
    }
}

// ── MISC AUDIO ────────────────────────────────────────────────────────────────
@Composable
fun MiscAudioScreen(navController: NavController, viewModel: MainViewModel = hiltViewModel()) {
    val misc        by viewModel.miscAudio.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    HertaScaffold("Other Audio", navController, "", viewModel) { padding ->
        if (misc.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.VolumeUp, null, tint = VioletGlow, modifier = Modifier.size(64.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("No misc audio found", color = VioletGlow)
                    Text("Scan your library first", style = MaterialTheme.typography.bodySmall.copy(color = DimPurple))
                }
            }
        } else {
            LazyColumn(Modifier.padding(padding)) {
                items(misc, key = { it.id }) { song ->
                    SongListItem(song = song, isPlaying = playerState.currentSong?.id == song.id, onClick = { viewModel.playSong(song, misc) })
                    GlowDivider()
                }
            }
        }
    }
}

// ── MOOD PLAYER ───────────────────────────────────────────────────────────────
@Composable
fun MoodPlayerScreen(navController: NavController, mood: String, viewModel: MainViewModel = hiltViewModel()) {
    val songs       by viewModel.getSongsByMood(mood).collectAsStateWithLifecycle(emptyList())
    val allSongs    by viewModel.allSongs.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val display = if (songs.isEmpty()) allSongs.shuffled() else songs

    HertaScaffold("${mood.replaceFirstChar { it.uppercase() }} Mood", navController, "", viewModel,
        actions = {
            if (display.isNotEmpty()) IconButton(onClick = { viewModel.playSong(display.first(), display) }) {
                Icon(Icons.Default.PlayArrow, null, tint = LavenderMist)
            }
        }
    ) { padding ->
        LazyColumn(Modifier.padding(padding)) {
            if (songs.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text("No songs tagged with \"$mood\" yet — playing shuffled mix",
                            style = MaterialTheme.typography.bodySmall.copy(color = VioletGlow))
                    }
                }
            }
            items(display, key = { it.id }) { song ->
                SongListItem(song = song, isPlaying = playerState.currentSong?.id == song.id, onClick = { viewModel.playSong(song, display) })
                GlowDivider()
            }
        }
    }
}

// ── FAVORITES ─────────────────────────────────────────────────────────────────
@Composable
fun FavoritesScreen(navController: NavController, viewModel: MainViewModel = hiltViewModel()) {
    val favorites   by viewModel.favorites.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()

    HertaScaffold("Favorites", navController, "", viewModel,
        actions = {
            if (favorites.isNotEmpty()) {
                IconButton(onClick = { viewModel.playSong(favorites.shuffled().first(), favorites.shuffled()) }) {
                    Icon(Icons.Default.Shuffle, null, tint = LavenderMist)
                }
            }
        }
    ) { padding ->
        if (favorites.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.FavoriteBorder, null, tint = VioletGlow, modifier = Modifier.size(64.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("No favorites yet", color = VioletGlow)
                    Text("Tap ♡ on any song in the player", style = MaterialTheme.typography.bodySmall.copy(color = DimPurple))
                }
            }
        } else {
            LazyColumn(Modifier.padding(padding)) {
                item {
                    Text("  ${favorites.size} songs",
                        style = MaterialTheme.typography.bodySmall.copy(color = VioletGlow),
                        modifier = Modifier.padding(vertical = 8.dp))
                }
                items(favorites, key = { it.id }) { song ->
                    SongListItem(
                        song      = song,
                        isPlaying = playerState.currentSong?.id == song.id,
                        onClick   = { viewModel.playSong(song, favorites) }
                    )
                    GlowDivider()
                }
            }
        }
    }
}
