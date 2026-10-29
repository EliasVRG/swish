package com.elias.swish.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * Um treino salvo. Cada instância é uma linha da tabela training_sessions do banco.
 * O id fica 0 ao criar e o Room gera o número de verdade ao inserir.
 */
@Entity(tableName = "training_sessions")
data class TrainingSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    val made: Int,
    val attempts: Int,
    val durationMinutes: Int,
) {
    // Calculado, não vira coluna (não tem campo guardado).
    val pct: Int get() = pctOf(made, attempts)
}

fun pctOf(made: Int, attempts: Int): Int =
    if (attempts == 0) 0 else (made * 100f / attempts).roundToInt()
