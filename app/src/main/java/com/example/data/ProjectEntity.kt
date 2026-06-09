package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class Project(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val aspectRatio: String = "9:16", // "9:16" (TikTok), "16:9" (YouTube), "1:1" (Instagram)
    val clips: List<VideoClip> = emptyList(),
    val overlays: List<OverlayItem> = emptyList(),
    val audios: List<AudioItem> = emptyList(),
    val lastUpdated: Long = System.currentTimeMillis()
)
