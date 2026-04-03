package com.herta.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.herta.app.ai.GeminiService
import com.herta.app.data.models.Playlist
import com.herta.app.data.models.Song
import com.herta.app.data.repository.MusicRepository
import com.herta.app.service.PlayerController
import com.herta.app.service.PlayerState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class UiState(
    val isLoading: Boolean = false,
    val isScanning: Boolean = false,
    val scanProgress: String = "",
    val errorMessage: String? = null
)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val repository: MusicRepository,
    val playerController: PlayerController,
    private val geminiService: GeminiService
) : ViewModel() {

    val playerState: StateFlow<PlayerState> = playerController.playerState

    val allSongs: StateFlow<List<Song>>    = repository.getAllSongs().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val miscAudio: StateFlow<List<Song>>   = repository.getMiscAudio().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val favorites: StateFlow<List<Song>>   = repository.getFavorites().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val recentlyPlayed: StateFlow<List<Song>> = repository.getRecentlyPlayed().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val mostPlayed: StateFlow<List<Song>>  = repository.getMostPlayed().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val allPlaylists: StateFlow<List<Playlist>> = repository.getAllPlaylists().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val allAlbums: StateFlow<List<String>> = repository.getAllAlbums().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val allArtists: StateFlow<List<String>> = repository.getAllArtists().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val searchResults: StateFlow<List<Song>> = searchQuery
        .debounce(300)
        .flatMapLatest { q -> if (q.isBlank()) flowOf(emptyList()) else repository.searchSongs(q) }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _aiRecommendations = MutableStateFlow<List<Song>>(emptyList())
    val aiRecommendations: StateFlow<List<Song>> = _aiRecommendations.asStateFlow()

    private val _aiChatHistory = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val aiChatHistory: StateFlow<List<Pair<String, String>>> = _aiChatHistory.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    // Songs Herta suggested in the last chat message — shown as playable chips
    private val _chatSuggestedSongs = MutableStateFlow<List<Song>>(emptyList())
    val chatSuggestedSongs: StateFlow<List<Song>> = _chatSuggestedSongs.asStateFlow()

    private var progressJob: Job? = null

    init { startProgressTracking() }

    private fun startProgressTracking() {
        progressJob = viewModelScope.launch {
            while (true) {
                delay(500)
                if (playerController.playerState.value.isPlaying) playerController.updateProgress()
            }
        }
    }

    // ── Playback ────────────────────────────────────────────────────────────
    fun playSong(song: Song, queue: List<Song>? = null) {
        playerController.playSong(song, queue ?: allSongs.value)
        viewModelScope.launch { repository.incrementPlayCount(song.id) }
    }
    fun togglePlayPause() = playerController.playPause()
    fun skipNext()        = playerController.skipNext()
    fun skipPrevious()    = playerController.skipPrevious()
    fun seekTo(f: Float)  = playerController.seekToFraction(f)
    fun toggleRepeat()    = playerController.toggleRepeat()
    fun toggleShuffle()   = playerController.toggleShuffle()
    fun toggleFavorite(song: Song) { viewModelScope.launch { repository.toggleFavorite(song) } }

    // ── Search ──────────────────────────────────────────────────────────────
    fun setSearchQuery(query: String) { _searchQuery.value = query }

    // ── Scan ────────────────────────────────────────────────────────────────
    fun scanMedia() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = _uiState.value.copy(isScanning = true, scanProgress = "Scanning…")
            try {
                val count = repository.scanMediaFiles()
                _uiState.value = _uiState.value.copy(isScanning = false, scanProgress = "Found $count audio files")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isScanning = false, errorMessage = "Scan failed: ${e.message}")
            }
        }
    }

    // ── AI Recommendations ──────────────────────────────────────────────────
    fun getRecommendations(song: Song) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            try {
                val recs = geminiService.recommendSongs(song, allSongs.value)
                _aiRecommendations.value = recs
                _uiState.value = _uiState.value.copy(isLoading = false, scanProgress = "✨ ${recs.size} picks for \"${song.title}\"")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = "Recommendations: ${e.message}")
            }
        }
    }

    // ── Mood ────────────────────────────────────────────────────────────────
    fun getSongsByMood(mood: String): Flow<List<Song>> = repository.getSongsByMood(mood)

    fun playMoodSongs(mood: String) {
        viewModelScope.launch {
            repository.getSongsByMood(mood).first().let { songs ->
                val list = songs.ifEmpty { allSongs.value.shuffled() }
                if (list.isNotEmpty()) playSong(list.first(), list)
            }
        }
    }

    // ── AI Playlist ─────────────────────────────────────────────────────────
    fun generateAiPlaylist(mood: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, scanProgress = "")
            try {
                val (name, songs) = geminiService.generatePlaylist(mood, allSongs.value)
                val playlistId = repository.createPlaylist(name, "AI · $mood", true)
                songs.forEachIndexed { i, s -> repository.addSongToPlaylist(playlistId, s.id, i) }
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    scanProgress = "✨ Created \"$name\" — ${songs.size} songs! Check Playlists."
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = "Playlist failed: ${e.message}")
            }
        }
    }

    // ── Mood tagging ────────────────────────────────────────────────────────
    fun tagAllMoods() {
        viewModelScope.launch {
            val songs = allSongs.value.take(30)
            if (songs.isEmpty()) { _uiState.value = _uiState.value.copy(errorMessage = "No songs — scan library first"); return@launch }
            _uiState.value = _uiState.value.copy(isLoading = true, scanProgress = "Tagging 0/${songs.size}…")
            var done = 0
            songs.forEach { song ->
                try {
                    val tags = geminiService.tagMoods(song)
                    repository.updateMoodTags(song.id, tags.joinToString(","))
                } catch (_: Exception) {}
                done++
                _uiState.value = _uiState.value.copy(scanProgress = "Tagging $done/${songs.size}…")
            }
            _uiState.value = _uiState.value.copy(isLoading = false, scanProgress = "✨ Moods tagged for $done songs!")
        }
    }

    // ── Playlists ───────────────────────────────────────────────────────────
    fun createPlaylist(name: String, description: String = "") {
        viewModelScope.launch { repository.createPlaylist(name, description) }
    }
    fun deletePlaylist(playlist: Playlist) { viewModelScope.launch { repository.deletePlaylist(playlist) } }
    fun addToPlaylist(playlistId: Long, songId: Long) { viewModelScope.launch { repository.addSongToPlaylist(playlistId, songId) } }
    fun removeFromPlaylist(playlistId: Long, songId: Long) { viewModelScope.launch { repository.removeSongFromPlaylist(playlistId, songId) } }
    fun getSongsInPlaylist(playlistId: Long): Flow<List<Song>> = repository.getSongsInPlaylist(playlistId)
    fun getSongsByAlbum(album: String):   Flow<List<Song>> = repository.getSongsByAlbum(album)
    fun getSongsByArtist(artist: String): Flow<List<Song>> = repository.getSongsByArtist(artist)

    // ── Chat ────────────────────────────────────────────────────────────────
    fun sendChatMessage(message: String) {
        viewModelScope.launch {
            _isChatLoading.value = true
            _aiChatHistory.value = _aiChatHistory.value + Pair("user", message)
            try {
                val response = geminiService.chatWithHerta(
                    userMessage         = message,
                    conversationHistory = _aiChatHistory.value,
                    currentSong         = playerState.value.currentSong,
                    allSongs            = allSongs.value
                )
                _aiChatHistory.value = _aiChatHistory.value + Pair("assistant", response.text)
                _chatSuggestedSongs.value = response.suggestedSongs
            } catch (e: Exception) {
                _aiChatHistory.value = _aiChatHistory.value + Pair("assistant", "❌ ${e.message ?: "Connection failed"}")
                _chatSuggestedSongs.value = emptyList()
            }
            _isChatLoading.value = false
        }
    }

    // ── Misc ────────────────────────────────────────────────────────────────
    fun clearError() { _uiState.value = _uiState.value.copy(errorMessage = null) }

    override fun onCleared() { progressJob?.cancel(); super.onCleared() }
}
