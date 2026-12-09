package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val uriString: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val artworkKey: String = "nebula",
    val isBuiltIn: Boolean = false,
    val addedAt: Long = System.currentTimeMillis(),
    val lyrics: String? = null,
    val genre: String = "Unknown Genre",
    val year: String? = null,
    val playCount: Int = 0,
    val lastPlayedAt: Long? = null
)
