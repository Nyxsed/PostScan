package ru.nyxsed.postscan.features.imagepager.data

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import ru.nyxsed.postscan.features.imagepager.domain.model.ImageSearchMatch

/**
 * Разбирает ответ SauceNAO API (output_type=2).
 * Возвращает совпадения с несколькими вариантами названия (английским, японским и оригинальным),
 * чтобы их можно было искать в Mihon
 */
object SauceNaoParser {

    fun parse(body: String, minSimilarity: Float = MIN_SIMILARITY): List<ImageSearchMatch> {
        val root = JsonParser.parseString(body).asJsonObject
        val status = root.objectOrNull("header")?.stringOrNull("status")?.toIntOrNull()
        require(status == 0) { "SauceNAO returned status $status" }
        val results = root.get("results")?.takeIf { it.isJsonArray }?.asJsonArray ?: return emptyList()

        return results.mapNotNull { element ->
            val item = element.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
            val header = item.objectOrNull("header") ?: return@mapNotNull null
            val data = item.objectOrNull("data") ?: return@mapNotNull null
            val similarity = header.stringOrNull("similarity")?.toFloatOrNull() ?: return@mapNotNull null
            if (similarity < minSimilarity) return@mapNotNull null

            val titles = listOfNotNull(
                clean(data.stringOrNull("eng_name")),
                clean(data.stringOrNull("jp_name")),
                clean(data.stringOrNull("title")),
            ).distinctBy { it.lowercase() }
            if (titles.isEmpty()) return@mapNotNull null

            val sourceUrl = data.arrayOrNull("ext_urls")
                ?.mapNotNull { it.takeIf { e -> e.isJsonPrimitive }?.asString }
                ?.firstOrNull { it.startsWith("http") }

            ImageSearchMatch(
                similarity = similarity,
                titles = titles,
                author = clean(data.stringOrNull("author_name")),
                sourceUrl = sourceUrl,
                site = clean(header.stringOrNull("index_name")),
            )
        }
    }

    private fun JsonObject.objectOrNull(name: String): JsonObject? =
        get(name)?.takeIf { it.isJsonObject }?.asJsonObject

    private fun JsonObject.arrayOrNull(name: String) =
        get(name)?.takeIf { it.isJsonArray }?.asJsonArray

    private fun JsonObject.stringOrNull(name: String): String? =
        get(name)?.takeIf { it.isJsonPrimitive }?.asString

    private fun clean(value: String?): String? =
        value
            ?.replace(HTML_TAG, "")
            ?.replace("&amp;", "&")
            ?.replace("&quot;", "\"")
            ?.replace("&#039;", "'")
            ?.replace("&#39;", "'")
            ?.replace("&lt;", "<")
            ?.replace("&gt;", ">")
            ?.trim()
            ?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }

    private const val MIN_SIMILARITY = 40f
    private val HTML_TAG = Regex("<[^>]*>")
}
