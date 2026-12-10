package com.elias.swish.lifting

import java.time.LocalDateTime

/** O que o gráfico de um exercício mede: a maior carga, as reps (peso do corpo) ou o tempo segurado. */
enum class ProgressMetric { WeightKg, Reps, Seconds }

/** Um ponto do gráfico de um exercício: o melhor número dele num treino feito. */
data class ProgressPoint(val performedAt: LocalDateTime, val value: Double)

/** A evolução de um exercício nos treinos feitos, do mais antigo ao mais recente. */
data class ExerciseProgress(val name: String, val metric: ProgressMetric, val points: List<ProgressPoint>) {
    val best: Double get() = points.maxOf { it.value }

    /** Quanto mudou do primeiro treino para o último (0 com um treino só). */
    val change: Double get() = points.last().value - points.first().value
}

/**
 * As contas dos gráficos da musculação, feitas sobre os treinos feitos.
 * Os exercícios são reconhecidos pelo nome, sem diferença de maiúsculas e espaços,
 * então o mesmo "Supino reto" no Treino A e num A importado de novo somam na mesma linha.
 */
object LiftingStats {

    /** Os treinos feitos com data, do mais antigo ao mais recente, os últimos [limit]. */
    fun chronological(logs: List<Workout>, limit: Int = Int.MAX_VALUE): List<Workout> =
        logs.filter { it.performedAt != null }
            .sortedBy { it.performedAt }
            .takeLast(limit)

    /**
     * Os exercícios que têm pelo menos uma série feita, o feito mais recentemente primeiro.
     * Com o mesmo exercício escrito de jeitos diferentes, vale o nome da vez mais recente.
     */
    fun exerciseNames(logs: List<Workout>): List<String> =
        chronological(logs).asReversed()
            .flatMap { w -> w.exercises.filter { e -> e.sets.any { it.isDone } }.map { it.name.trim() } }
            .distinctBy(::key)

    /**
     * A evolução de um exercício: um ponto por treino em que ele teve série feita.
     * Com alguma série com peso, mede a maior carga; sem peso (peso do corpo), as reps
     * da melhor série; por tempo, os segundos da melhor série. Null se nunca foi feito.
     */
    fun progress(logs: List<Workout>, exerciseName: String, limit: Int = Int.MAX_VALUE): ExerciseProgress? {
        val wanted = key(exerciseName)
        val sessions = chronological(logs).mapNotNull { w ->
            val done = w.exercises.filter { key(it.name) == wanted }
                .flatMap { e -> e.sets.mapNotNull { it.done }.map { e.type to it } }
            if (done.isEmpty()) null else w.performedAt!! to done
        }
        if (sessions.isEmpty()) return null

        val all = sessions.flatMap { it.second }
        val metric = when {
            all.any { (type, v) -> type == ExerciseType.Reps && v.weightKg != null } -> ProgressMetric.WeightKg
            all.any { (type, _) -> type == ExerciseType.Reps } -> ProgressMetric.Reps
            else -> ProgressMetric.Seconds
        }
        val points = sessions.mapNotNull { (at, done) ->
            val values = done.mapNotNull { (type, v) ->
                when (metric) {
                    ProgressMetric.WeightKg -> v.weightKg.takeIf { type == ExerciseType.Reps }
                    ProgressMetric.Reps -> v.reps.toDouble().takeIf { type == ExerciseType.Reps }
                    ProgressMetric.Seconds -> v.seconds.toDouble().takeIf { type == ExerciseType.Time }
                }
            }
            values.maxOrNull()?.let { ProgressPoint(at, it) }
        }.takeLast(limit)
        if (points.isEmpty()) return null
        return ExerciseProgress(exerciseNameIn(logs, wanted) ?: exerciseName.trim(), metric, points)
    }

    private fun exerciseNameIn(logs: List<Workout>, wanted: String): String? =
        exerciseNames(logs).firstOrNull { key(it) == wanted }

    private fun key(name: String): String = name.trim().lowercase().replace(Regex("\\s+"), " ")
}
