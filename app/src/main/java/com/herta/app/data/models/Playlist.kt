package com.herta.app.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "playlists")
data class Playlist(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val coverArtUri: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isAiGenerated: Boolean = false,
    val songIds: String = "" // JSON array of song IDs
)

@Entity(tableName = "playlist_songs", primaryKeys = ["playlistId", "songId"])
data class PlaylistSong(
    val playlistId: Long,
    val songId: Long,
    val position: Int = 0
)
