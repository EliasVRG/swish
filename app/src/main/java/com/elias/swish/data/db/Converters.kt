package com.elias.swish.data.db

import androidx.room.TypeConverter
import com.elias.swish.data.ProgramStatus
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

/** O SQLite não conhece as datas do Java; guardamos como números. */
class Converters {
    /** LocalDate como número de dias desde 1970. */
    @TypeConverter
    fun fromEpochDay(value: Long): LocalDate = LocalDate.ofEpochDay(value)

    @TypeConverter
    fun toEpochDay(date: LocalDate): Long = date.toEpochDay()

    /**
     * LocalDateTime (hora do celular, sem fuso) como segundos desde 1970. O UTC aqui é só
     * a régua da conversão: a hora volta igual e a ordem no ORDER BY fica certa.
     */
    @TypeConverter
    fun fromEpochSecond(value: Long): LocalDateTime = LocalDateTime.ofEpochSecond(value, 0, ZoneOffset.UTC)

    @TypeConverter
    fun toEpochSecond(dateTime: LocalDateTime): Long = dateTime.toEpochSecond(ZoneOffset.UTC)

    /** O estado do programa pelo nome ("Active"), que continua legível olhando o banco. */
    @TypeConverter
    fun fromProgramStatus(status: ProgramStatus): String = status.name

    @TypeConverter
    fun toProgramStatus(value: String): ProgramStatus =
        ProgramStatus.entries.firstOrNull { it.name == value } ?: ProgramStatus.Inactive
}
