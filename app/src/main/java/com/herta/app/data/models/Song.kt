package com.herta.app.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "songs")
data class Song(
    @PrimaryKey val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Long,
    val path: String,
    val albumArtUri: String?,
    val dateAdded: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val playCount: Int = 0,
    val lastPlayed: Long = 0L,
    val isMusic: Boolean = true, // false = miscellaneous audio
    val genre: String = "",
    val size: Long = 0L,
    val moodTags: String = "" // comma separated mood tags from Gemini
)

data class Mood(
    val name: String,
    val emoji: String,
    val color: Long,
    val gradient: List<Long>
)

val moods = listOf(
    Mood("Happy", "😊", 0xFFDDBD92, listOf(0xFFDDBD92, 0xFFF9F4E9)),
    Mood("Chill", "😌", 0xFF7D6844, listOf(0xFF7D6844, 0xFFDDBD92)),
    Mood("Energetic", "⚡", 0xFF3B3521, listOf(0xFF3B3521, 0xFF7D6844)),
    Mood("Sad", "😢", 0xFF5C4A2A, listOf(0xFF5C4A2A, 0xFF3B3521)),
    Mood("Focus", "🎯", 0xFF9E8060, listOf(0xFF9E8060, 0xFFDDBD92)),
    Mood("Party", "🎉", 0xFFCCA872, listOf(0xFFCCA872, 0xFFF9F4E9))
)
