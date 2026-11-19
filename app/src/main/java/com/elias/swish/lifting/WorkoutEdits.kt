package com.elias.swish.lifting

import java.time.DayOfWeek
import kotlin.math.round

/**
 * As mudanças que a tela de edição faz num plano. Como no resto do modelo, cada uma devolve
 * uma cópia nova. Os limites são os mesmos do treino em andamento: reps a partir de 1,
 * tempo a partir de 5 s e peso a partir de 0.
 */

fun Workout.renamed(name: String): Workout = copy(name = name)

/** A letra do treino na divisão; vazio tira a ordem. */
fun Workout.withOrder(order: String): Workout = copy(order = order.trim().uppercase().take(MAX_ORDER_LENGTH).ifEmpty { null })

/** "A" é curto o bastante para a etiqueta do cartão; 3 caracteres permitem "A1" ou "10". */
const val MAX_ORDER_LENGTH = 3

/** Liga ou desliga um dia da semana do treino. */
fun Workout.toggleDay(day: DayOfWeek): Workout = copy(days = if (day in days) days - day else days + day)

fun Workout.withDefaultRest(seconds: Int): Workout = copy(defaultRestSeconds = seconds.coerceAtLeast(0))

fun Workout.updateExercise(index: Int, change: (Exercise) -> Exercise): Workout =
    copy(exercises = exercises.mapIndexed { i, e -> if (i == index) change(e) else e })

/** Exercício novo no fim, com 3 séries de 10 reps no peso do corpo, para você ajustar. */
fun Workout.addExercise(): Workout = copy(
    exercises = exercises + Exercise(
        name = "",
        type = ExerciseType.Reps,
        sets = List(3) { WorkoutSet(SetValues(reps = 10)) },
    ),
)

fun Workout.removeExercise(index: Int): Workout = copy(exercises = exercises.filterIndexed { i, _ -> i != index })

/** Sobe ([delta] = -1) ou desce (+1) um exercício na ordem do treino. */
fun Workout.moveExercise(index: Int, delta: Int): Workout {
    val target = index + delta
    if (index !in exercises.indices || target !in exercises.indices) return this
    val list = exercises.toMutableList()
    list[index] = exercises[target]
    list[target] = exercises[index]
    return copy(exercises = list)
}

/**
 * Troca entre reps e tempo. As séries continuam na mesma quantidade:
 * por tempo começam em 30 s; por reps, 10 reps no peso do corpo.
 */
fun Exercise.withType(newType: ExerciseType): Exercise {
    if (newType == type) return this
    val fresh = if (newType == ExerciseType.Time) SetValues(seconds = 30) else SetValues(reps = 10)
    return copy(type = newType, sets = sets.map { WorkoutSet(fresh) })
}

/** Peso do corpo liga ou desliga para todas as séries do exercício. Ao desligar, o peso começa em 0. */
fun Exercise.withBodyweight(bodyweight: Boolean): Exercise =
    copy(sets = sets.map { s -> s.copy(target = s.target.copy(weightKg = if (bodyweight) null else s.target.weightKg ?: 0.0)) })

val Exercise.isBodyweight: Boolean get() = sets.all { it.target.weightKg == null }

/** Série nova igual à última (o normal é repetir), ou o padrão do tipo se não houver nenhuma. */
fun Exercise.addSet(): Exercise {
    val last = sets.lastOrNull()?.target
        ?: if (type == ExerciseType.Time) SetValues(seconds = 30) else SetValues(reps = 10)
    return copy(sets = sets + WorkoutSet(last))
}

fun Exercise.removeSet(index: Int): Exercise = copy(sets = sets.filterIndexed { i, _ -> i != index })

fun Exercise.updateSet(index: Int, change: (SetValues) -> SetValues): Exercise =
    copy(
        sets = sets.mapIndexed { i, s ->
            if (i != index) s else s.copy(target = change(s.target).clamped(type))
        },
    )

/** Só limita o que vale para o tipo: reps e peso nas séries de reps, tempo nas de tempo. */
private fun SetValues.clamped(type: ExerciseType): SetValues = when (type) {
    ExerciseType.Reps -> copy(reps = reps.coerceAtLeast(1), weightKg = weightKg?.let { round(it.coerceAtLeast(0.0) * 10) / 10 })
    ExerciseType.Time -> copy(seconds = seconds.coerceAtLeast(WorkoutRun.MIN_SECONDS))
}

/**
 * O que impede salvar, na mesma linguagem das mensagens da importação, ou null se está tudo certo.
 * Assim um treino editado sempre pode ser exportado e importado de novo.
 */
fun Workout.problem(): String? {
    if (name.isBlank()) return "Falta o nome do treino."
    if (exercises.isEmpty()) return "O treino precisa de pelo menos um exercício."
    exercises.forEachIndexed { i, e ->
        if (e.name.isBlank()) return "Exercício ${i + 1}: falta o nome."
        if (e.sets.isEmpty()) return "Exercício ${i + 1} (\"${e.name}\"): precisa de pelo menos uma série."
    }
    return null
}

/** Tira espaços sobrando dos textos e transforma busca e observação vazias em "sem". */
fun Workout.tidied(): Workout = copy(
    name = name.trim(),
    exercises = exercises.map { e ->
        e.copy(
            name = e.name.trim(),
            search = e.search?.trim()?.ifEmpty { null },
            notes = e.notes?.trim()?.ifEmpty { null },
        )
    },
)
