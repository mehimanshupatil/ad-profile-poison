package com.adnoise.app.data.db

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromNoiseMode(mode: NoiseMode): String = mode.name

    @TypeConverter
    fun toNoiseMode(value: String): NoiseMode = NoiseMode.valueOf(value)
}
