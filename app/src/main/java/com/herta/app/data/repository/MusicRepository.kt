package com.herta.app.data.repository

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.MediaStore
import com.herta.app.data.local.HertaDatabase
import com.herta.app.data.models.Playlist
import com.herta.app.data.models.PlaylistSong
import com.herta.app.data.models.Song
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MusicRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: HertaDatabase
) {
    private val songDao     = db.songDao()
    private val playlistDao = db.playlistDao()

    fun getAllSongs(): Flow<List<Song>>         = songDao.getAllSongs()
    fun getMiscAudio(): Flow<List<Song>>        = songDao.getMiscAudio()
    fun getFavorites(): Flow<List<Song>>        = songDao.getFavorites()
    fun getRecentlyPlayed(): Flow<List<Song>>   = songDao.getRecentlyPlayed()
    fun getMostPlayed(): Flow<List<Song>>       = songDao.getMostPlayed()
    fun getSongsByMood(mood: String): Flow<List<Song>> = songDao.getSongsByMood(mood)
    fun searchSongs(query: String): Flow<List<Song>>   = songDao.searchSongs(query)
    fun getAllAlbums(): Flow<List<String>>       = songDao.getAllAlbums()
    fun getAllArtists(): Flow<List<String>>      = songDao.getAllArtists()
    fun getSongsByAlbum(album: String): Flow<List<Song>>   = songDao.getSongsByAlbum(album)
    fun getSongsByArtist(artist: String): Flow<List<Song>> = songDao.getSongsByArtist(artist)

    suspend fun getSongById(id: Long): Song? = songDao.getSongById(id)

    suspend fun toggleFavorite(song: Song) { songDao.setFavorite(song.id, !song.isFavorite) }
    suspend fun incrementPlayCount(songId: Long) { songDao.incrementPlayCount(songId) }
    suspend fun updateMoodTags(songId: Long, tags: String) { songDao.updateMoodTags(songId, tags) }

    // Playlists
    fun getAllPlaylists(): Flow<List<Playlist>>          = playlistDao.getAllPlaylists()
    fun getSongsInPlaylist(playlistId: Long): Flow<List<Song>> = playlistDao.getSongsInPlaylist(playlistId)

    suspend fun createPlaylist(name: String, description: String = "", isAiGenerated: Boolean = false): Long =
        playlistDao.insertPlaylist(Playlist(name = name, description = description, isAiGenerated = isAiGenerated))

    suspend fun deletePlaylist(playlist: Playlist) {
        playlistDao.deletePlaylist(playlist)
        playlistDao.clearPlaylist(playlist.id)
    }

    suspend fun addSongToPlaylist(playlistId: Long, songId: Long, position: Int = 0) {
        playlistDao.addSongToPlaylist(PlaylistSong(playlistId, songId, position))
    }

    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        playlistDao.removeSongFromPlaylist(playlistId, songId)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Scan device for audio files
    // Uses path-based heuristics to properly separate call recordings / voice
    // memos / ringtones / notifications from actual music — MediaStore IS_MUSIC
    // alone is unreliable on many Android ROMs.
    // ─────────────────────────────────────────────────────────────────────────
    suspend fun scanMediaFiles(): Int = withContext(Dispatchers.IO) {
        val songs = mutableListOf<Song>()
        val contentResolver: ContentResolver = context.contentResolver

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.IS_MUSIC,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.SIZE
        )

        val cursor: Cursor? = contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection, null, null,
            "${MediaStore.Audio.Media.TITLE} ASC"
        )

        cursor?.use {
            val idCol       = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol    = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol   = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol    = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dataCol     = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            val albumIdCol  = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val dateCol     = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val isMusicCol  = it.getColumnIndexOrThrow(MediaStore.Audio.Media.IS_MUSIC)
            val sizeCol     = it.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)

            while (it.moveToNext()) {
                val id       = it.getLong(idCol)
                val path     = it.getString(dataCol) ?: ""
                val albumId  = it.getLong(albumIdCol)
                val duration = it.getLong(durationCol)
                val isMusicFlag = it.getInt(isMusicCol) == 1
                val title    = it.getString(titleCol) ?: ""

                // Skip very short clips (under 30 seconds) — almost always notifications/UI sounds/ringtones
                if (duration < 30_000) continue

                val albumArtUri = ContentUris.withAppendedId(
                    Uri.parse("content://media/external/audio/albumart"), albumId
                ).toString()

                // Proper classification by path patterns (covers all OEM variants)
                val pathLower  = path.lowercase()
                val titleLower = title.lowercase()

                val isSuspectByPath = pathLower.contains("/call_rec") ||
                    pathLower.contains("/callrecord") ||
                    pathLower.contains("/call record") ||
                    pathLower.contains("/recorded call") ||
                    pathLower.contains("/phonerecord") ||
                    pathLower.contains("/voicerecorder") ||
                    pathLower.contains("/voice recorder") ||
                    pathLower.contains("/voice_recorder") ||
                    pathLower.contains("/voicememo") ||
                    pathLower.contains("/voice memo") ||
                    pathLower.contains("/recorder") ||
                    pathLower.contains("/recordings") ||
                    pathLower.contains("/ringtones") ||
                    pathLower.contains("/notifications") ||
                    pathLower.contains("/alarms") ||
                    pathLower.contains("/sounds/ui") ||
                    pathLower.contains("call_rec_") ||
                    pathLower.contains("_call_") ||
                    (pathLower.contains("record") && duration < 600_000)

                // Also catch ringtones/notifications that ended up in Download folder by title
                val isSuspectByTitle = titleLower.contains("ringtone") ||
                    titleLower.contains("notification") ||
                    titleLower.contains("alarm tone") ||
                    titleLower.contains("message tone") ||
                    titleLower.contains("sms tone")

                val isActuallyMusic = isMusicFlag && !isSuspectByPath && !isSuspectByTitle

                songs.add(
                    Song(
                        id          = id,
                        title       = title.ifBlank { "Unknown" },
                        artist      = it.getString(artistCol) ?: "Unknown",
                        album       = it.getString(albumCol) ?: "Unknown",
                        duration    = duration,
                        path        = path,
                        albumArtUri = albumArtUri,
                        dateAdded   = it.getLong(dateCol),
                        isMusic     = isActuallyMusic,
                        size        = it.getLong(sizeCol)
                    )
                )
            }
        }

        songDao.deleteAll()
        songDao.insertSongs(songs)
        songs.size
    }
}
