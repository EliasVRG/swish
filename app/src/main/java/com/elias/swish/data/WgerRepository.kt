package com.elias.swish.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.elias.swish.lifting.HowTo
import com.elias.swish.lifting.Wger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** O resultado de buscar o "Como fazer" de um exercício. */
sealed interface HowToResult {
    data class Found(val howTo: HowTo, val image: Bitmap?) : HowToResult
    /** A wger respondeu, mas não tem um exercício com esse nome. */
    data object NotFound : HowToResult
    /** Sem internet (ou a wger fora do ar) e nada no cache. */
    data object Offline : HowToResult
}

/**
 * Busca o "Como fazer" na wger e guarda no celular (pasta wger dentro dos arquivos do app).
 * Na segunda vez o exercício abre do cache, sem internet: útil em academia com sinal ruim.
 */
class WgerRepository(context: Context) {

    private val dir = File(context.filesDir, "wger")

    suspend fun howTo(term: String): HowToResult = withContext(Dispatchers.IO) {
        dir.mkdirs()
        val key = term.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifEmpty { "exercicio" }
        val textFile = File(dir, "$key.json")
        val imageFile = File(dir, "$key.img")

        textFile.takeIf { it.exists() }?.let { Wger.fromCache(it.readText()) }?.let {
            return@withContext HowToResult.Found(it, decodeImage(imageFile))
        }

        val howTo = try {
            search(term)
        } catch (e: IOException) {
            return@withContext HowToResult.Offline
        } catch (e: Exception) {
            null // resposta num formato inesperado: trata como não encontrado
        }
        if (howTo == null) return@withContext HowToResult.NotFound

        textFile.writeText(Wger.toCache(howTo))
        howTo.imageUrl?.let { url -> runCatching { imageFile.writeBytes(download(url)) } }
        HowToResult.Found(howTo, decodeImage(imageFile))
    }

    private fun search(term: String): HowTo? {
        val q = URLEncoder.encode(term, "UTF-8")
        val found = Wger.pickFromSearch(text("${Wger.BASE_URL}exerciseinfo/?name__search=$q&language__code=en&limit=20"), term)
        if (found != null) return found
        // Plano B: a busca antiga. Se o servidor não tiver mais esse endereço, desiste sem erro.
        val ids = runCatching { Wger.idsFromSuggestions(text("${Wger.BASE_URL}exercise/search/?term=$q&language=en")) }
            .getOrDefault(emptyList())
        return ids.firstOrNull()?.let { Wger.parseInfo(text("${Wger.BASE_URL}exerciseinfo/$it/")) }
    }

    private fun text(url: String): String = download(url).decodeToString()

    private fun download(url: String): ByteArray {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", "Swish (app pessoal de treino)")
            if (connection.responseCode !in 200..299) throw IOException("HTTP ${connection.responseCode} em $url")
            return connection.inputStream.use { it.readBytes() }
        } finally {
            connection.disconnect()
        }
    }

    /** Lê a imagem já reduzida para uns 800 px, que é o que cabe na tela. */
    private fun decodeImage(file: File): Bitmap? {
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= 800) sample *= 2
        return BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
    }
}
