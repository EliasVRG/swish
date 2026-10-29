package com.elias.swish.data.db

import androidx.room.TypeConverter
import java.time.LocalDate

/** O SQLite não conhece LocalDate; guardamos como número de dias desde 1970. */
class Converters {
    @TypeConverter
    fun fromEpochDay(value: Long): LocalDate = LocalDate.ofEpochDay(value)

    @TypeConverter
    fun toEpochDay(date: LocalDate): Long = date.toEpochDay()
}
