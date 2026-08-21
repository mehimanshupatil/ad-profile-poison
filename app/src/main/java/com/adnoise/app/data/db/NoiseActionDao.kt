package com.adnoise.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NoiseActionDao {
    @Insert
    suspend fun insert(action: NoiseActionEntity)

    @Query("SELECT * FROM noise_action_log ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<NoiseActionEntity>>
}
