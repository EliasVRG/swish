package com.elias.swish.lifting

import com.elias.swish.lifting.WorkoutJson.invalid
import com.elias.swish.lifting.WorkoutJson.text
import com.elias.swish.schedule.Weekdays
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import java.time.DayOfWeek

/**
 * Um programa de treino como vem do GPT: o nome, o objetivo e os treinos da divisão (A, B, C),
 * cada um já com os dias da semana dele.
 */
data class ProgramPlan(
    val name: String,
    val workouts: List<Workout>,
    val goal: String? = null,
    /** Quanto o ciclo deve durar, em semanas ("duracao_semanas"). */
    val weeks: Int? = null,
)

/** O que saiu de um texto colado na importação: um programa inteiro, um treino só, ou o erro. */
sealed interface ImportParseResult {
    data class Program(val plan: ProgramPlan) : ImportParseResult
    data class Single(val workout: Workout) : ImportParseResult
    data class Error(val message: String) : ImportParseResult
}

/**
 * O formato "swish-programa/1": um programa com vários treinos. Cada item de "treinos" é um
 * treino no mesmo formato do "swish-treino/1" (sem precisar repetir o "formato").
 *
 * O "swish-treino/1" continua valendo na importação: [parse] reconhece os dois.
 */
object ProgramJson {
    const val FORMAT = "swish-programa/1"

    /**
     * Lê o texto colado. É programa quando o "formato" é "swish-programa/1" ou quando há a
     * lista "treinos"; senão é lido como um treino só ("swish-treino/1").
     */
    fun parse(text: String): ImportParseResult =
        try {
            val root = WorkoutJson.parseRoot(text)
            if (isProgram(root)) {
                ImportParseResult.Program(readProgram(root as JsonObject))
            } else {
                ImportParseResult.Single(WorkoutJson.readWorkout(root, keepDone = false))
            }
        } catch (e: WorkoutJson.InvalidWorkout) {
            ImportParseResult.Error(e.message)
        }

    /** O programa no formato de importação, para guardar uma cópia ou mandar para o GPT ajustar. */
    fun encode(plan: ProgramPlan): String {
        val root = buildJsonObject {
            put("formato", FORMAT)
            put("nome", plan.name)
            plan.goal?.let { put("objetivo", it) }
            plan.weeks?.let { put("duracao_semanas", it) }
            putJsonArray("treinos") {
                plan.workouts.forEach { add(WorkoutJson.encodeObject(it.asPlan(), includeFormat = false)) }
            }
        }
        return WorkoutJson.prettyPrint(root)
    }

    /**
     * Põe os treinos nos [days] da semana, em rodízio e na ordem da divisão: com A, B, C e
     * seg a sex, fica seg A, ter B, qua C, qui A, sex B. Se houver mais treinos do que dias,
     * os que sobram ficam sem dia. Os dias que cada treino já tinha são trocados.
     */
    fun distribute(workouts: List<Workout>, days: Set<DayOfWeek>): List<Workout> {
        if (workouts.isEmpty() || days.isEmpty()) return workouts
        // Índices na ordem da divisão (o sortedWith é estável: sem "ordem", vale a ordem da lista).
        val ordered = workouts.indices.sortedWith(compareBy(Workout.BY_ORDER) { workouts[it] })
        val byIndex = Weekdays.ORDER.filter { it in days }
            .mapIndexed { i, day -> ordered[i % ordered.size] to day }
            .groupBy({ it.first }, { it.second })
        return workouts.mapIndexed { i, w -> w.copy(days = byIndex[i].orEmpty().toSet()) }
    }

    private fun isProgram(root: JsonElement): Boolean {
        val obj = root as? JsonObject ?: return false
        return obj["formato"].text()?.lowercase() == FORMAT || obj["treinos"] is JsonArray
    }

    private fun readProgram(root: JsonObject): ProgramPlan {
        val name = root["nome"].text() ?: invalid("Falta o campo \"nome\" do programa.")
        val items = (root["treinos"] as? JsonArray)?.takeIf { it.isNotEmpty() }
            ?: invalid("Falta a lista \"treinos\" do programa (precisa de pelo menos um).")
        val available = WorkoutJson.readDays(root["dias_disponiveis"], field = "dias_disponiveis", owner = "do programa")

        var workouts = items.mapIndexed { i, item ->
            val itemName = (item as? JsonObject)?.get("nome").text()
            // "Treino 2 ("Treino B"): Exercício 1...", para a mensagem apontar o treino certo.
            val ref = "Treino ${i + 1}" + (itemName?.let { " (\"$it\")" } ?: "")
            if (item !is JsonObject) invalid("$ref: cada treino precisa ser um objeto com \"nome\" e \"exercicios\".")
            try {
                WorkoutJson.readWorkout(item, keepDone = false)
            } catch (e: WorkoutJson.InvalidWorkout) {
                invalid("$ref: ${e.message}")
            }
        }

        // Sem nenhuma "ordem", a ordem é a da lista: A, B, C...
        if (workouts.all { it.order == null }) {
            workouts = workouts.mapIndexed { i, w -> w.copy(order = letter(i)) }
        }
        // Os dias de cada treino ganham; sem nenhum, distribui pelos dias disponíveis.
        if (workouts.all { it.days.isEmpty() } && available.isNotEmpty()) {
            workouts = distribute(workouts, available)
        }
        val weeks = root["duracao_semanas"]?.takeIf { it !is JsonNull }?.let { element ->
            element.text()?.replace(',', '.')?.toDoubleOrNull()?.takeIf { it >= 1 }?.toInt()
                ?: invalid("\"duracao_semanas\" precisa ser um número de semanas, como 4.")
        }
        return ProgramPlan(name = name, workouts = workouts, goal = root["objetivo"].text(), weeks = weeks)
    }

    /** 0 → "A", 25 → "Z", 26 → "27" (mais de 26 treinos é raro; o número ainda ordena certo). */
    private fun letter(index: Int): String = if (index < 26) ('A' + index).toString() else "${index + 1}"
}
