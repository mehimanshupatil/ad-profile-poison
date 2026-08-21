package com.adnoise.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AdClickDao {
    @Insert
    suspend fun insert(click: AdClickEntity)

    @Query("SELECT * FROM ad_click_log ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<AdClickEntity>>
}
