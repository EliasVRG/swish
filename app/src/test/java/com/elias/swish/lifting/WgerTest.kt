package com.elias.swish.lifting

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WgerTest {

    // Recorte de uma resposta de exerciseinfo, só com os campos que o app lê.
    private val search = """
        {"count": 2, "next": null, "previous": null, "results": [
          {"id": 9, "category": {"id": 11, "name": "Chest"},
           "muscles": [{"id": 4, "name": "Pectoralis major", "name_en": "Chest"}],
           "equipment": [{"id": 3, "name": "Dumbbell"}],
           "images": [],
           "translations": [{"id": 1, "name": "Incline Dumbbell Fly", "language": 2, "description": "<p>x</p>", "aliases": []}]},
          {"id": 192, "category": {"id": 11, "name": "Chest"},
           "muscles": [{"id": 4, "name": "Pectoralis major", "name_en": "Chest"}, {"id": 5, "name": "Triceps brachii", "name_en": ""}],
           "equipment": [{"id": 1, "name": "Barbell"}, {"id": 8, "name": "Bench"}],
           "images": [
             {"id": 1, "image": "https://wger.de/media/exercise-images/192/Bench-press-2.png", "is_main": false},
             {"id": 2, "image": "https://wger.de/media/exercise-images/192/Bench-press-1.png", "is_main": true}],
           "translations": [
             {"id": 73, "name": "Bench Press", "language": 2,
              "description": "<p>Lay down on a bench.</p><ol><li>Lower the bar</li><li>Push it up &amp; repeat</li></ol>",
              "aliases": [{"id": 1, "alias": "Flat bench"}]},
             {"id": 74, "name": "Bankdrücken", "language": 1, "description": "<p>...</p>", "aliases": []}]}
        ]}
    """.trimIndent()

    @Test
    fun escolheOExercicioCujoNomeBate() {
        val howTo = Wger.pickFromSearch(search, "bench press")!!
        assertEquals("Bench Press", howTo.name)
        assertEquals(listOf("Chest", "Triceps brachii"), howTo.muscles) // sem name_en, usa o nome em latim
        assertEquals(listOf("Barbell", "Bench"), howTo.equipment)
        assertEquals("https://wger.de/media/exercise-images/192/Bench-press-1.png", howTo.imageUrl)
        assertEquals("Lay down on a bench.\n\n• Lower the bar\n• Push it up & repeat", howTo.description)
    }

    @Test
    fun achaPeloApelido() {
        assertEquals("Bench Press", Wger.pickFromSearch(search, "flat bench")?.name)
    }

    @Test
    fun naoMostraExercicioQualquerSeNadaBate() {
        assertNull(Wger.pickFromSearch(search, "wall sit"))
    }

    @Test
    fun preferePortuguesComDescricao() {
        val body = """
            {"id": 5, "muscles": [], "equipment": [], "images": [], "translations": [
              {"name": "Plank", "language": 2, "description": "<p>Hold.</p>"},
              {"name": "Prancha", "language": 7, "description": "<p>Segure o corpo reto.</p>"}]}
        """.trimIndent()
        val howTo = Wger.parseInfo(body)!!
        assertEquals("Prancha", howTo.name)
        assertEquals("Segure o corpo reto.", howTo.description)
        assertNull(howTo.imageUrl)
    }

    @Test
    fun buscaAntigaDevolveOsIds() {
        val body = """{"suggestions": [{"value": "Bench Press", "data": {"id": 73, "base_id": 192}}, {"value": "Fly", "data": {"id": 9}}]}"""
        assertEquals(listOf(192, 9), Wger.idsFromSuggestions(body))
    }

    @Test
    fun cacheIdaEVolta() {
        val howTo = Wger.pickFromSearch(search, "bench press")!!
        assertEquals(howTo, Wger.fromCache(Wger.toCache(howTo)))
    }
}
