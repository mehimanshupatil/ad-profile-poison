package com.adnoise.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [NoiseActionEntity::class, GaidHistoryEntity::class, AdClickEntity::class],
    version = 1,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun noiseActionDao(): NoiseActionDao
    abstract fun gaidHistoryDao(): GaidHistoryDao
    abstract fun adClickDao(): AdClickDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "adnoise.db",
                ).build().also { instance = it }
            }
    }
}
