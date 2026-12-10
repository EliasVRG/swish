package com.elias.swish.lifting

import java.time.Duration
import java.time.LocalDateTime
import kotlin.math.max
import kotlin.math.round

/**
 * Um treino em andamento. Guarda o treino com as séries já marcadas, os valores que você
 * ajustou em cada série ainda não feita ([drafts]) e o exercício que está na tela.
 *
 * É imutável: cada ação devolve uma cópia nova. O ViewModel troca a cópia e a tela redesenha.
 * O avanço entre exercícios é sempre manual: marcar a última série não muda de exercício.
 */
data class WorkoutRun(
    val workout: Workout,
    /** Para cada exercício e série, os números que vão para o "feito" ao marcar. Começam iguais ao plano. */
    val drafts: List<List<SetValues>>,
    val exerciseIndex: Int,
    val startedAt: LocalDateTime,
) {
    val exercise: Exercise get() = workout.exercises[exerciseIndex]
    val isFirstExercise: Boolean get() = exerciseIndex == 0
    val isLastExercise: Boolean get() = exerciseIndex == workout.exercises.lastIndex
    val nextExercise: Exercise? get() = workout.exercises.getOrNull(exerciseIndex + 1)

    /** A próxima série a fazer no exercício da tela, ou null se todas já foram feitas. */
    val nextSet: Int? get() = exercise.sets.indexOfFirst { !it.isDone }.takeIf { it >= 0 }

    fun draft(set: Int): SetValues = drafts[exerciseIndex][set]

    fun goTo(exercise: Int): WorkoutRun = copy(exerciseIndex = exercise.coerceIn(workout.exercises.indices))

    // ---------- Ajustes antes de fazer a série ----------

    fun stepReps(set: Int, delta: Int) = editDraft(set) { it.copy(reps = (it.reps + delta).coerceAtLeast(1)) }

    /** Peso do corpo (null) continua null: não tem o que somar. */
    fun stepWeight(set: Int, delta: Double) = editDraft(set) { v -> v.copy(weightKg = v.weightKg?.let { roundKg(it + delta) }) }

    fun stepSeconds(set: Int, delta: Int) = editDraft(set) { it.copy(seconds = (it.seconds + delta).coerceAtLeast(MIN_SECONDS)) }

    fun setReps(set: Int, reps: Int) = editDraft(set) { it.copy(reps = reps.coerceAtLeast(1)) }

    fun setWeight(set: Int, kg: Double) = editDraft(set) { v -> v.copy(weightKg = v.weightKg?.let { roundKg(kg) }) }

    fun setSeconds(set: Int, seconds: Int) = editDraft(set) { it.copy(seconds = seconds.coerceAtLeast(MIN_SECONDS)) }

    // ---------- Marcar ----------

    /** Marca a série com os números ajustados; se já estava marcada, desmarca. */
    fun toggleDone(set: Int): WorkoutRun {
        val current = exercise.sets[set]
        return editSet(exerciseIndex, set) { it.copy(done = if (current.isDone) null else draft(set)) }
    }

    /** Fecha uma série por tempo com os segundos que você segurou de verdade. */
    fun completeTimed(exercise: Int, set: Int, heldSeconds: Int): WorkoutRun =
        editSet(exercise, set) { it.copy(done = SetValues(seconds = heldSeconds.coerceAtLeast(1))) }

    /**
     * Anota o RIR (reps que ainda sobravam) de uma série já feita; null apaga a anotação.
     * Série ainda não feita fica como está: o RIR é do que aconteceu, não do plano.
     */
    fun setRir(exercise: Int, set: Int, rir: Int?): WorkoutRun {
        if (workout.exercises.getOrNull(exercise)?.sets?.getOrNull(set)?.done == null) return this
        return editSet(exercise, set) { it.copy(done = it.done?.copy(rir = rir?.coerceIn(0, RIR_MAX))) }
    }

    /** O treino feito, com a hora de início e a duração em minutos (pelo menos 1). */
    fun finish(now: LocalDateTime): Workout = workout.copy(
        performedAt = startedAt,
        durationMinutes = max(1L, Duration.between(startedAt, now).toMinutes()).toInt(),
    )

    private fun editDraft(set: Int, change: (SetValues) -> SetValues): WorkoutRun =
        copy(
            drafts = drafts.mapIndexed { i, sets ->
                if (i != exerciseIndex) sets else sets.mapIndexed { j, v -> if (j == set) change(v) else v }
            },
        )

    private fun editSet(exercise: Int, set: Int, change: (WorkoutSet) -> WorkoutSet): WorkoutRun =
        copy(
            workout = workout.copy(
                exercises = workout.exercises.mapIndexed { i, e ->
                    if (i != exercise) e else e.copy(sets = e.sets.mapIndexed { j, s -> if (j == set) change(s) else s })
                },
            ),
        )

    companion object {
        const val MIN_SECONDS = 5

        fun start(plan: Workout, now: LocalDateTime): WorkoutRun = WorkoutRun(
            workout = plan,
            drafts = plan.exercises.map { e -> e.sets.map { it.target } },
            exerciseIndex = 0,
            startedAt = now,
        )

        /** Arredonda para 0,1 kg (evita 42.50000001) e não deixa ficar negativo. */
        private fun roundKg(kg: Double): Double = round(kg.coerceAtLeast(0.0) * 10) / 10
    }
}
