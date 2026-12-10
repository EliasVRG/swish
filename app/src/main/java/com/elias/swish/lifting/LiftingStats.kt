package com.elias.swish.lifting

import java.time.LocalDateTime

/**
 * O que o gráfico de um exercício mede em cada treino: a maior carga, as reps da melhor série,
 * o tempo da melhor série (isometria), o volume (reps × peso) ou o RIR médio das séries.
 */
enum class ProgressMetric { WeightKg, Reps, Seconds, VolumeKg, Rir }

/** Um ponto do gráfico de um exercício: o número dele num treino feito. */
data class ProgressPoint(val performedAt: LocalDateTime, val value: Double)

/** A evolução de um exercício nos treinos feitos, do mais antigo ao mais recente. */
data class ExerciseProgress(val name: String, val metric: ProgressMetric, val points: List<ProgressPoint>) {
    val best: Double get() = points.maxOf { it.value }

    /** Quanto mudou do primeiro treino para o último (0 com um treino só). */
    val change: Double get() = points.last().value - points.first().value
}

/**
 * Um exercício num treino feito: as séries feitas dele (com o tipo de cada uma, porque o mesmo
 * nome pode ter sido por reps num programa e por tempo em outro) e os números do dia.
 */
data class ExerciseSession(
    val performedAt: LocalDateTime,
    val workoutName: String,
    val program: String?,
    val sets: List<Pair<ExerciseType, SetValues>>,
) {
    private val repSets get() = sets.filter { it.first == ExerciseType.Reps }.map { it.second }
    private val timeSets get() = sets.filter { it.first == ExerciseType.Time }.map { it.second }

    /** A maior carga do dia, ou null se foi tudo no peso do corpo (ou por tempo). */
    val topWeightKg: Double? get() = repSets.mapNotNull { it.weightKg }.maxOrNull()

    /** As reps da melhor série, ou null sem série de reps. */
    val bestReps: Int? get() = repSets.maxOfOrNull { it.reps }

    val totalReps: Int get() = repSets.sumOf { it.reps }

    /** O tempo da melhor série por tempo, ou null. */
    val bestSeconds: Int? get() = timeSets.maxOfOrNull { it.seconds }

    /** Reps × peso das séries com peso. */
    val volumeKg: Double get() = repSets.sumOf { it.reps * (it.weightKg ?: 0.0) }

    /** A média do RIR das séries em que ele foi anotado, ou null se não foi anotado em nenhuma. */
    val averageRir: Double?
        get() = repSets.mapNotNull { it.rir }.takeIf { it.isNotEmpty() }?.average()

    /** O número do dia para [metric], ou null se não se aplica (ex.: RIR não anotado). */
    fun value(metric: ProgressMetric): Double? = when (metric) {
        ProgressMetric.WeightKg -> topWeightKg
        ProgressMetric.Reps -> bestReps?.toDouble()
        ProgressMetric.Seconds -> bestSeconds?.toDouble()
        ProgressMetric.VolumeKg -> volumeKg.takeIf { topWeightKg != null }
        ProgressMetric.Rir -> averageRir
    }
}

/**
 * As contas dos gráficos e do histórico da musculação, feitas sobre os treinos feitos.
 * Os exercícios são reconhecidos pelo nome, sem diferença de maiúsculas e espaços,
 * então o mesmo "Supino reto" no Treino A e num A importado de novo (ou num programa novo)
 * somam na mesma linha.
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

    /** Cada treino feito em que o exercício teve série feita, do mais antigo ao mais recente. */
    fun history(logs: List<Workout>, exerciseName: String): List<ExerciseSession> {
        val wanted = key(exerciseName)
        return chronological(logs).mapNotNull { w ->
            val done = w.exercises.filter { key(it.name) == wanted }
                .flatMap { e -> e.sets.mapNotNull { it.done }.map { e.type to it } }
            if (done.isEmpty()) null else ExerciseSession(w.performedAt!!, w.name, w.program, done)
        }
    }

    /**
     * As medidas que fazem sentido para o exercício, a principal primeiro: com peso, carga,
     * reps e volume; no peso do corpo, reps; por tempo, segundos. RIR entra se foi anotado
     * em alguma série.
     */
    fun metrics(history: List<ExerciseSession>): List<ProgressMetric> =
        listOf(ProgressMetric.WeightKg, ProgressMetric.Reps, ProgressMetric.Seconds, ProgressMetric.VolumeKg, ProgressMetric.Rir)
            .filter { metric -> history.any { it.value(metric) != null } }

    /**
     * A evolução de um exercício na medida principal: com alguma série com peso, a maior
     * carga; sem peso (peso do corpo), as reps da melhor série; por tempo, os segundos da
     * melhor série. Null se nunca foi feito.
     */
    fun progress(logs: List<Workout>, exerciseName: String, limit: Int = Int.MAX_VALUE): ExerciseProgress? {
        val history = history(logs, exerciseName)
        val metric = metrics(history).firstOrNull() ?: return null
        return progress(logs, exerciseName, metric, limit, history)
    }

    /** A evolução de um exercício numa medida escolhida; null se ela não se aplica a nenhum treino. */
    fun progress(
        logs: List<Workout>,
        exerciseName: String,
        metric: ProgressMetric,
        limit: Int = Int.MAX_VALUE,
        history: List<ExerciseSession> = history(logs, exerciseName),
    ): ExerciseProgress? {
        val points = history.mapNotNull { s -> s.value(metric)?.let { ProgressPoint(s.performedAt, it) } }.takeLast(limit)
        if (points.isEmpty()) return null
        val wanted = key(exerciseName)
        val name = exerciseNames(logs).firstOrNull { key(it) == wanted } ?: exerciseName.trim()
        return ExerciseProgress(name, metric, points)
    }

    private fun key(name: String): String = name.trim().lowercase().replace(Regex("\\s+"), " ")
}
