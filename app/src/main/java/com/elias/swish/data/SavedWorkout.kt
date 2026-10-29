package com.elias.swish.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDateTime

/**
 * Um treino de musculação importado (o plano). O treino em si fica no [json], no mesmo
 * formato da importação: assim o banco não precisa de uma tabela para exercícios e outra
 * para séries, e o formato pode ganhar campos sem migração.
 */
@Entity(tableName = "workouts")
data class SavedWorkout(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val json: String,
    val importedAt: LocalDateTime,
)

/** Um treino de musculação feito: o JSON exportado, com o "feito" de cada série. */
@Entity(tableName = "workout_logs")
data class WorkoutLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val performedAt: LocalDateTime,
    val json: String,
)
