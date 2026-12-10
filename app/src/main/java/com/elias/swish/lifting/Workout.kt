package com.elias.swish.lifting

import java.time.DayOfWeek
import java.time.LocalDateTime

/** Como o exercício é medido: repetições com peso, ou tempo segurando (isometria, como a prancha). */
enum class ExerciseType { Reps, Time }

/**
 * Os números de uma série. Num exercício de [ExerciseType.Reps] valem [reps] e [weightKg]
 * (null é peso do corpo); num de [ExerciseType.Time] vale só [seconds].
 *
 * [rir] só existe no que foi feito, nunca no plano: quantas reps ainda sobravam no fim da
 * série (0 = falha, [RIR_MAX] = 4 ou mais). Null é "não anotei".
 */
data class SetValues(
    val reps: Int = 0,
    val weightKg: Double? = null,
    val seconds: Int = 0,
    val rir: Int? = null,
)

/** O maior RIR anotado. Guardado como 4, quer dizer "4 ou mais". */
const val RIR_MAX = 4

/** "0", "1", "2", "3", "4+" */
fun rirLabel(rir: Int): String = if (rir >= RIR_MAX) "$RIR_MAX+" else "$rir"

/** Uma série: o que o plano pede ([target]) e o que você fez ([done], null até marcar). */
data class WorkoutSet(
    val target: SetValues,
    val done: SetValues? = null,
) {
    val isDone: Boolean get() = done != null
}

data class Exercise(
    val name: String,
    val type: ExerciseType,
    val sets: List<WorkoutSet>,
    /** Nome em inglês, usado para achar o exercício na wger. */
    val search: String? = null,
    /** Descanso deste exercício; null usa o padrão do treino. */
    val restSeconds: Int? = null,
    val notes: String? = null,
) {
    val isDone: Boolean get() = sets.all { it.isDone }
}

/**
 * Um treino de musculação. Importado do JSON ele é um plano (sem [performedAt]);
 * depois de feito, guarda quando foi, quanto durou e o [WorkoutSet.done] de cada série.
 */
data class Workout(
    val name: String,
    val exercises: List<Exercise>,
    val defaultRestSeconds: Int = DEFAULT_REST_SECONDS,
    /** A posição na divisão de treinos ("A", "B", "C"...). Define a ordem da lista e do rodízio. */
    val order: String? = null,
    /** Os dias da semana em que este treino deve ser feito. Vazio é "sem dia fixo". */
    val days: Set<DayOfWeek> = emptySet(),
    val performedAt: LocalDateTime? = null,
    val durationMinutes: Int? = null,
    /**
     * O programa a que o treino pertencia quando foi feito. Só vale nos treinos feitos: é uma
     * foto do nome, que continua lá mesmo se o programa for renomeado ou excluído depois.
     */
    val program: String? = null,
) {
    fun restFor(exercise: Exercise): Int = exercise.restSeconds ?: defaultRestSeconds

    val totalSets: Int get() = exercises.sumOf { it.sets.size }
    val doneSets: Int get() = exercises.sumOf { e -> e.sets.count { it.isDone } }

    /** Volume em kg (reps × peso) das séries feitas. Peso do corpo e exercícios por tempo não entram. */
    val volumeKg: Double
        get() = exercises
            .filter { it.type == ExerciseType.Reps }
            .sumOf { e -> e.sets.sumOf { s -> s.done?.let { it.reps * (it.weightKg ?: 0.0) } ?: 0.0 } }

    /** O mesmo treino como plano, sem nada marcado, para fazer de novo. */
    fun asPlan(): Workout = copy(
        exercises = exercises.map { e -> e.copy(sets = e.sets.map { it.copy(done = null) }) },
        performedAt = null,
        durationMinutes = null,
        program = null,
    )

    companion object {
        const val DEFAULT_REST_SECONDS = 90

        /**
         * A ordem da divisão: primeiro os que têm "ordem" (A, B, C... e 2 antes de 10),
         * depois os sem ordem, que ficam na ordem em que já estavam.
         */
        val BY_ORDER: Comparator<Workout> = compareBy<Workout>({ it.order == null }, { it.order?.length }, { it.order })
    }
}
