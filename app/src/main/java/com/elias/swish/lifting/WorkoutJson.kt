package com.elias.swish.lifting

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import com.elias.swish.schedule.Weekdays
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** O resultado de ler um JSON de treino: o treino, ou uma mensagem dizendo o que corrigir. */
sealed interface WorkoutParseResult {
    data class Ok(val workout: Workout) : WorkoutParseResult
    data class Error(val message: String) : WorkoutParseResult
}

/**
 * Lê e escreve o formato "swish-treino/1", o mesmo para importar o plano (gerado no GPT)
 * e exportar o treino feito. Os nomes dos campos ficam em português, como no pedido ao GPT.
 *
 * Usa só a árvore de JSON do kotlinx.serialization (sem anotações), para dar mensagens de
 * erro em português apontando o exercício e a série com problema.
 */
object WorkoutJson {
    const val FORMAT = "swish-treino/1"

    private val performedAtFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")

    @OptIn(ExperimentalSerializationApi::class)
    private val pretty = Json {
        prettyPrint = true
        prettyPrintIndent = "  "
    }

    /**
     * Lê um treino colado pelo usuário. Aceita texto em volta (o GPT às vezes escreve
     * "Aqui está:" ou põe o JSON entre ```), porque só vale o trecho do primeiro { ao último }.
     *
     * Por padrão devolve o plano: o que vier em "feito", "executado_em" e "duracao_min" é
     * descartado, para dar para importar de volta um treino exportado e fazê-lo de novo.
     * Com [keepDone] esses campos são mantidos (é assim que o app relê os treinos feitos).
     */
    fun parse(text: String, keepDone: Boolean = false): WorkoutParseResult =
        try {
            WorkoutParseResult.Ok(readWorkout(parseRoot(text), keepDone))
        } catch (e: InvalidWorkout) {
            WorkoutParseResult.Error(e.message)
        }

    /** O treino como objeto JSON, para o programa montar a lista "treinos" com ele. */
    internal fun encodeObject(workout: Workout, includeFormat: Boolean = true): JsonObject =
        buildWorkoutObject(workout, includeFormat)

    /** Para o JSON que o próprio app guardou: ele é sempre válido, então um erro aqui é bug. */
    fun decodeStored(json: String): Workout =
        when (val result = parse(json, keepDone = true)) {
            is WorkoutParseResult.Ok -> result.workout
            is WorkoutParseResult.Error -> error("JSON guardado inválido: ${result.message}")
        }

    /**
     * Escreve o treino no formato de importação. Um treino feito (com [Workout.performedAt])
     * leva também "executado_em", "duracao_min" e o "feito" de cada série (null se pulou).
     */
    fun encode(workout: Workout): String =
        pretty.encodeToString(JsonElement.serializer(), buildWorkoutObject(workout, includeFormat = true))

    /** Escreve qualquer árvore de JSON com a mesma indentação de [encode]. */
    internal fun prettyPrint(element: JsonElement): String = pretty.encodeToString(JsonElement.serializer(), element)

    private fun buildWorkoutObject(workout: Workout, includeFormat: Boolean): JsonObject {
        val performed = workout.performedAt != null
        return buildJsonObject {
            if (includeFormat) put("formato", FORMAT)
            put("nome", workout.name)
            workout.order?.let { put("ordem", it) }
            if (workout.days.isNotEmpty()) {
                putJsonArray("dias") { Weekdays.ORDER.filter { it in workout.days }.forEach { add(JsonPrimitive(Weekdays.code(it))) } }
            }
            put("descanso_padrao_s", workout.defaultRestSeconds)
            workout.performedAt?.let { put("executado_em", it.format(performedAtFormat)) }
            workout.durationMinutes?.let { put("duracao_min", it) }
            if (performed) workout.program?.let { put("programa", it) }
            putJsonArray("exercicios") {
                workout.exercises.forEach { e ->
                    add(buildJsonObject {
                        put("nome", e.name)
                        e.search?.let { put("busca", it) }
                        put("tipo", e.type.jsonName)
                        e.restSeconds?.let { put("descanso_s", it) }
                        putJsonArray("series") {
                            e.sets.forEach { s ->
                                add(buildJsonObject {
                                    writeValues(e.type, s.target)
                                    if (performed) {
                                        val done = s.done
                                        if (done == null) {
                                            put("feito", JsonNull)
                                        } else {
                                            putJsonObject("feito") {
                                                writeValues(e.type, done)
                                                if (e.type == ExerciseType.Reps) done.rir?.let { put("rir", it) }
                                            }
                                        }
                                    }
                                })
                            }
                        }
                        e.notes?.let { put("obs", it) }
                    })
                }
            }
        }
    }

    // ---------- leitura ----------

    /** Erro de formato; a mensagem vai direto para a tela. */
    internal class InvalidWorkout(override val message: String) : Exception(message)

    internal fun invalid(message: String): Nothing = throw InvalidWorkout(message)

    internal fun parseRoot(text: String): JsonElement {
        val notJson = "O texto não é um JSON válido. Confira se copiou tudo, do primeiro { até o último }."
        // Corta o que vier antes e depois do JSON. Se começar por [, é uma lista de treinos.
        val start = text.indexOfFirst { it == '{' || it == '[' }
        if (start < 0) invalid(notJson)
        val end = text.lastIndexOf(if (text[start] == '{') '}' else ']')
        if (end < start) invalid(notJson)
        return try {
            Json.parseToJsonElement(text.substring(start, end + 1))
        } catch (e: Exception) {
            invalid(notJson)
        }
    }

    internal fun readWorkout(root: JsonElement, keepDone: Boolean): Workout {
        if (root is JsonArray) {
            invalid("Mande um treino por vez, ou vários dentro de um programa (formato \"swish-programa/1\", com a lista \"treinos\").")
        }
        if (root !is JsonObject) invalid("Esperava um objeto com \"nome\" e \"exercicios\".")

        val name = root["nome"].text() ?: invalid("Falta o campo \"nome\" do treino.")
        val exercises = (root["exercicios"] as? JsonArray)?.takeIf { it.isNotEmpty() }
            ?: invalid("Falta a lista \"exercicios\" (precisa de pelo menos um).")
        val defaultRest = root["descanso_padrao_s"].seconds("O \"descanso_padrao_s\" do treino")
            ?: Workout.DEFAULT_REST_SECONDS

        return Workout(
            name = name,
            exercises = exercises.mapIndexed { i, e -> readExercise(i, e, keepDone) },
            defaultRestSeconds = defaultRest,
            days = readDays(root["dias"]),
            order = root["ordem"].text()?.uppercase()?.also {
                if (it.length > MAX_ORDER_LENGTH) invalid("A \"ordem\" precisa ser curta, como \"A\" ou \"B\".")
            },
            performedAt = if (keepDone) root["executado_em"].text()?.let(::parseDateTime) else null,
            durationMinutes = if (keepDone) root["duracao_min"].number()?.toInt() else null,
            program = if (keepDone) root["programa"].text() else null,
        )
    }

    /** "dias": ["seg", "qui"]. Também aceita "Segunda", "sábado"... e um texto só ("seg"). */
    internal fun readDays(element: JsonElement?, field: String = "dias", owner: String = "do treino"): Set<DayOfWeek> {
        val items = when (element) {
            null, is JsonNull -> return emptySet()
            is JsonArray -> element.toList()
            else -> listOf(element)
        }
        return items.map { item ->
            val text = item.text() ?: invalid("Os \"$field\" $owner precisam ser textos, como [\"seg\", \"qui\"].")
            Weekdays.parse(text) ?: invalid("O dia \"$text\" não existe. Use seg, ter, qua, qui, sex, sab ou dom.")
        }.toSet()
    }

    private fun readExercise(index: Int, element: JsonElement, keepDone: Boolean): Exercise {
        val obj = element as? JsonObject
        val name = obj?.get("nome").text()
        // "Exercício 2 ("Supino reto")", para a mensagem apontar exatamente onde está o erro.
        val ref = "Exercício ${index + 1}" + (name?.let { " (\"$it\")" } ?: "")
        if (obj == null || name == null) invalid("$ref: falta o \"nome\".")

        val series = (obj["series"] as? JsonArray)?.takeIf { it.isNotEmpty() }
            ?: invalid("$ref: falta a lista \"series\".")
        // Sem "tipo", deduz pela primeira série: se tem tempo_s, é por tempo.
        val type = when (val t = obj["tipo"].text()) {
            null -> if ((series[0] as? JsonObject)?.get("tempo_s").number() != null) ExerciseType.Time else ExerciseType.Reps
            else -> ExerciseType.entries.firstOrNull { it.jsonName == t.lowercase() }
                ?: invalid("$ref: \"tipo\" precisa ser \"reps\" ou \"tempo\".")
        }

        val sets = series.mapIndexed { j, s ->
            val setRef = "$ref, série ${j + 1}"
            val setObj = s as? JsonObject ?: invalid("$setRef: cada série precisa ser um objeto, como { \"reps\": 10, \"peso_kg\": 40 }.")
            val done = if (keepDone) (setObj["feito"] as? JsonObject)?.let { readDone(type, it, "$setRef, feito") } else null
            WorkoutSet(target = readValues(type, setObj, setRef), done = done)
        }

        return Exercise(
            name = name,
            type = type,
            sets = sets,
            search = obj["busca"].text(),
            restSeconds = obj["descanso_s"].seconds("$ref: o \"descanso_s\""),
            notes = obj["obs"].text(),
        )
    }

    /** O "feito" de uma série: os mesmos números do plano e, nas de reps, o "rir" se veio. */
    private fun readDone(type: ExerciseType, obj: JsonObject, ref: String): SetValues {
        val values = readValues(type, obj, ref)
        if (type != ExerciseType.Reps) return values
        val rir = obj["rir"]
        if (rir == null || rir is JsonNull) return values
        // "4+" também vale: é o jeito de escrever "4 ou mais".
        val number = rir.number() ?: (rir as? JsonPrimitive)?.content?.trim()?.removeSuffix("+")?.toDoubleOrNull()
        val value = number?.takeIf { it >= 0 } ?: invalid("$ref: \"rir\" precisa ser um número de 0 a 4 (4 = 4 ou mais).")
        return values.copy(rir = value.toInt().coerceAtMost(RIR_MAX))
    }

    private fun readValues(type: ExerciseType, obj: JsonObject, ref: String): SetValues = when (type) {
        ExerciseType.Reps -> {
            val reps = obj["reps"].number()?.takeIf { it > 0 } ?: invalid("$ref: falta \"reps\".")
            val weight = obj["peso_kg"]
            val weightKg = if (weight == null || weight is JsonNull) {
                null
            } else {
                weight.number()?.takeIf { it >= 0 }
                    ?: invalid("$ref: \"peso_kg\" precisa ser um número, ou null para peso do corpo.")
            }
            SetValues(reps = reps.toInt(), weightKg = weightKg)
        }
        ExerciseType.Time -> {
            val seconds = obj["tempo_s"].number()?.takeIf { it > 0 } ?: invalid("$ref: falta \"tempo_s\".")
            SetValues(seconds = seconds.toInt())
        }
    }

    /** Um campo opcional de segundos: ausente ou null é null; se veio, precisa ser um número >= 0. */
    private fun JsonElement?.seconds(ref: String): Int? {
        if (this == null || this is JsonNull) return null
        val value = number()?.takeIf { it >= 0 } ?: invalid("$ref precisa ser um número de segundos.")
        return value.toInt()
    }

    private fun parseDateTime(text: String): LocalDateTime? =
        try {
            LocalDateTime.parse(text)
        } catch (e: Exception) {
            null
        }

    /** Texto não vazio, ou null. Números também valem ("nome": 1 vira "1"). */
    internal fun JsonElement?.text(): String? =
        (this as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }

    /** Número, aceitando também texto como "10" ou "2,5" (vírgula decimal). */
    private fun JsonElement?.number(): Double? {
        val p = this as? JsonPrimitive ?: return null
        if (p is JsonNull) return null
        return p.doubleOrNull ?: p.content.trim().replace(',', '.').toDoubleOrNull()
    }

    // ---------- escrita ----------

    private val ExerciseType.jsonName: String
        get() = when (this) {
            ExerciseType.Reps -> "reps"
            ExerciseType.Time -> "tempo"
        }

    private fun JsonObjectBuilder.writeValues(type: ExerciseType, v: SetValues) {
        when (type) {
            ExerciseType.Reps -> {
                put("reps", v.reps)
                put("peso_kg", v.weightKg?.let(::kg) ?: JsonNull)
            }
            ExerciseType.Time -> put("tempo_s", v.seconds)
        }
    }

    /** 40.0 sai como 40; 22.5 sai como 22.5. */
    private fun kg(value: Double): JsonPrimitive =
        if (value % 1.0 == 0.0) JsonPrimitive(value.toLong()) else JsonPrimitive(value)
}
