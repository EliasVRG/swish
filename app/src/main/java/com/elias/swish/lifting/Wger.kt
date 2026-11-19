package com.elias.swish.lifting

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/** O "Como fazer" de um exercício, vindo da wger. */
data class HowTo(
    val name: String,
    /** Passo a passo em texto corrido (a wger manda HTML; aqui já vem limpo). */
    val description: String,
    val muscles: List<String>,
    val equipment: List<String>,
    val imageUrl: String?,
)

/**
 * Lê as respostas da API da wger (https://wger.de/api/v2/). Só a leitura do JSON fica aqui,
 * sem rede, para dar para testar. A busca é pelo campo "busca" do treino, o nome em inglês.
 *
 * Endpoints usados:
 * - `exerciseinfo/?name__search=...&language__code=en`: busca e já traz tudo do exercício.
 * - `exercise/search/?term=...`: a busca antiga, usada se a nova não achar nada
 *   (servidores da wger com versão mais velha ignoram o name__search).
 * - `exerciseinfo/{id}/`: um exercício, depois da busca antiga.
 */
object Wger {
    const val BASE_URL = "https://wger.de/api/v2/"

    // Ids das línguas na wger.de: 2 é inglês, 7 é português.
    private const val ENGLISH = 2
    private const val PORTUGUESE = 7

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Da lista de resultados de `exerciseinfo`, o primeiro exercício cujo nome (ou apelido)
     * bate com [term]. Conferir o nome evita mostrar um exercício qualquer se o servidor
     * ignorar o filtro de busca e devolver a lista inteira.
     */
    fun pickFromSearch(body: String, term: String): HowTo? {
        val results = json.parseToJsonElement(body).jsonObject["results"] as? JsonArray ?: return null
        return results
            .mapNotNull { it as? JsonObject }
            .firstOrNull { matches(it, term) }
            ?.let(::toHowTo)
    }

    /** Os ids da busca antiga (`exercise/search`), na ordem de relevância. */
    fun idsFromSuggestions(body: String): List<Int> {
        val suggestions = json.parseToJsonElement(body).jsonObject["suggestions"] as? JsonArray ?: return emptyList()
        return suggestions.mapNotNull { s ->
            val data = (s as? JsonObject)?.get("data") as? JsonObject ?: return@mapNotNull null
            // Em versões antigas "id" era da tradução e "base_id" do exercício.
            (data["base_id"] ?: data["id"]).int()
        }
    }

    /** Um exercício de `exerciseinfo/{id}/`. */
    fun parseInfo(body: String): HowTo? =
        (json.parseToJsonElement(body) as? JsonObject)?.let(::toHowTo)

    private fun matches(exercise: JsonObject, term: String): Boolean {
        val wanted = normalize(term)
        if (wanted.isEmpty()) return false
        val names = exercise.translations().flatMap { t ->
            listOfNotNull(t["name"].text()) +
                ((t["aliases"] as? JsonArray)?.mapNotNull { (it as? JsonObject)?.get("alias").text() } ?: emptyList())
        }
        return names.map(::normalize).any { it.isNotEmpty() && (it.contains(wanted) || wanted.contains(it)) }
    }

    private fun toHowTo(exercise: JsonObject): HowTo? {
        val translations = exercise.translations()
        if (translations.isEmpty()) return null
        fun inLanguage(id: Int) = translations.firstOrNull { it["language"].int() == id }
        val pt = inLanguage(PORTUGUESE)
        val en = inLanguage(ENGLISH)
        // Português se tiver descrição; senão inglês; senão o que houver.
        val chosen = listOfNotNull(pt, en).firstOrNull { !it["description"].text().isNullOrBlank() }
            ?: pt ?: en ?: translations.first()

        val images = (exercise["images"] as? JsonArray)?.mapNotNull { it as? JsonObject } ?: emptyList()
        val image = images.firstOrNull { (it["is_main"] as? JsonPrimitive)?.booleanOrNull == true } ?: images.firstOrNull()
        return HowTo(
            name = chosen["name"].text() ?: return null,
            description = htmlToText(chosen["description"].text().orEmpty()),
            muscles = names(exercise["muscles"]) { it["name_en"].text() ?: it["name"].text() },
            equipment = names(exercise["equipment"]) { it["name"].text() },
            imageUrl = image?.get("image").text(),
        )
    }

    /** Guarda um [HowTo] no cache do celular (o mesmo formato que [fromCache] lê). */
    fun toCache(howTo: HowTo): String = buildJsonObject {
        put("name", howTo.name)
        put("description", howTo.description)
        putJsonArray("muscles") { howTo.muscles.forEach { add(JsonPrimitive(it)) } }
        putJsonArray("equipment") { howTo.equipment.forEach { add(JsonPrimitive(it)) } }
        howTo.imageUrl?.let { put("imageUrl", it) }
    }.toString()

    fun fromCache(body: String): HowTo? = runCatching {
        val o = json.parseToJsonElement(body).jsonObject
        HowTo(
            name = o["name"].text()!!,
            description = o["description"].text().orEmpty(),
            muscles = o["muscles"]!!.jsonArray.mapNotNull { it.text() },
            equipment = o["equipment"]!!.jsonArray.mapNotNull { it.text() },
            imageUrl = o["imageUrl"].text(),
        )
    }.getOrNull()

    /**
     * A descrição da wger é HTML simples (<p>, <ol>, <li>, <br>). Vira texto com parágrafos
     * e "• " nos itens. Não precisa do Android, então dá para testar.
     */
    fun htmlToText(html: String): String = html
        .replace(Regex("(?i)<li[^>]*>"), "\n• ")
        .replace(Regex("(?i)<br\\s*/?>"), "\n")
        .replace(Regex("(?i)</(p|ol|ul|div|h\\d)>"), "\n\n")
        .replace(Regex("<[^>]+>"), "")
        .replace("&nbsp;", " ")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&amp;", "&")
        .lines()
        .joinToString("\n") { it.trim() }
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()

    private fun JsonObject.translations(): List<JsonObject> =
        (this["translations"] as? JsonArray)?.mapNotNull { it as? JsonObject } ?: emptyList()

    private fun names(element: JsonElement?, name: (JsonObject) -> String?): List<String> =
        (element as? JsonArray)?.mapNotNull { (it as? JsonObject)?.let(name) }?.distinct() ?: emptyList()

    private fun normalize(text: String): String = text.lowercase().filter { it.isLetterOrDigit() }

    private fun JsonElement?.text(): String? = (this as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }

    private fun JsonElement?.int(): Int? = (this as? JsonPrimitive)?.intOrNull
}
