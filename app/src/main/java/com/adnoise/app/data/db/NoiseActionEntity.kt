package com.adnoise.app.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class NoiseMode { BACKGROUND, FOREGROUND }

/** One URL visit within a noise session (#16: direct URL visits, not search queries). */
@Entity(tableName = "noise_action_log")
data class NoiseActionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val category: String,
    val url: String,
    val mode: NoiseMode,
)
