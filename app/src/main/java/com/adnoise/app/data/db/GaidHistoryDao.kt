package com.adnoise.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GaidHistoryDao {
    @Insert
    suspend fun insert(entry: GaidHistoryEntity)

    @Query("SELECT * FROM gaid_history ORDER BY timestamp DESC LIMIT 1")
    suspend fun latest(): GaidHistoryEntity?

    @Query("SELECT * FROM gaid_history ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<GaidHistoryEntity>>
}
