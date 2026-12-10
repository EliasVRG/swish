package com.elias.swish.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDateTime

/** Em que pé está um programa. Só um fica [Active] por vez: é o que aparece em Treinos e na Agenda. */
enum class ProgramStatus { Active, Inactive, Archived }

/**
 * Um programa de treino: o conjunto de treinos da divisão (A, B, C) de uma fase, como
 * "Hipertrofia ABC – dezembro". Os treinos dele ficam em [SavedWorkout.programId].
 *
 * Excluir um programa apaga os planos dele, mas nunca os treinos feitos: cada treino feito
 * guarda a foto completa do que foi feito e o nome do programa da época.
 */
@Entity(tableName = "programs")
data class SavedProgram(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** O objetivo do programa, em texto livre ("hipertrofia", "força"...). */
    val notes: String? = null,
    val status: ProgramStatus,
    val createdAt: LocalDateTime,
    /** Duração prevista do ciclo, em semanas; null é "sem prazo". */
    val weeks: Int? = null,
)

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
    /** O programa do treino. Null só em bancos antigos antes da migração; o app sempre preenche. */
    val programId: Long? = null,
)

/**
 * Um treino de musculação feito: o JSON exportado, com o "feito" de cada série. É uma foto do
 * treino daquele dia: editar ou excluir o plano (ou o programa) depois não muda nada aqui.
 */
@Entity(tableName = "workout_logs")
data class WorkoutLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val performedAt: LocalDateTime,
    val json: String,
    /** O programa em que foi feito; vira null se o programa for excluído (o nome fica). */
    val programId: Long? = null,
    /** O nome do programa na época, para o histórico não depender do programa existir. */
    val programName: String? = null,
)
