package com.adnoise.app.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A GAID reading, kept to diff against the previous value and detect manual resets (#7). */
@Entity(tableName = "gaid_history")
data class GaidHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val gaid: String,
)
