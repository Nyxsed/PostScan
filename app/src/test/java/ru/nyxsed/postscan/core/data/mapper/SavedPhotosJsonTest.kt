package ru.nyxsed.postscan.core.data.mapper

import com.google.gson.JsonParser
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import ru.nyxsed.postscan.core.domain.models.SavedPhoto
import ru.nyxsed.postscan.stubContent

class SavedPhotosJsonTest {

    @Test
    fun `encodes export object with stable field names`() {
        val photo = SavedPhoto(
            content = stubContent(
                contentId = 5,
                ownerId = -1,
                type = "photo",
                urlSmall = "small",
                urlMedium = "medium",
                urlBig = "big",
                title = "",
            ),
            savedAt = 123L,
        )

        val json = JsonParser.parseString(
            SavedPhotosJson.encode(listOf(photo), exportedAt = 456L)
        ).asJsonObject

        assertEquals("PostScan", json["app"].asString)
        assertEquals(1, json["version"].asInt)
        assertEquals(456L, json["exportedAt"].asLong)
        assertEquals(1, json["count"].asInt)

        val exported = json["photos"].asJsonArray[0].asJsonObject
        assertEquals(123L, exported["savedAt"].asLong)
        assertEquals(5L, exported["contentId"].asLong)
        assertEquals(-1L, exported["ownerId"].asLong)
        assertEquals("photo", exported["type"].asString)
        assertEquals("small", exported["urlSmall"].asString)
        assertEquals("medium", exported["urlMedium"].asString)
        assertEquals("big", exported["urlBig"].asString)
    }

    @Test
    fun `url query characters are not html escaped`() {
        val url = "https://sun9-87.userapi.com/a.jpg?quality=95&as=32x13&from=bu&cs=160x0"
        val photo = SavedPhoto(
            content = stubContent(urlBig = url),
            savedAt = 1L,
        )

        val raw = SavedPhotosJson.encode(listOf(photo), exportedAt = 1L)

        assertTrue(raw.contains(url))
        assertFalse(raw.contains("""\u003d"""))
        assertFalse(raw.contains("""\u0026"""))
        // файл остаётся корректным JSON и ссылка читается обратно без изменений
        val parsed = JsonParser.parseString(raw)
            .asJsonObject["photos"].asJsonArray[0].asJsonObject["urlBig"].asString
        assertEquals(url, parsed)
    }

    @Test
    fun `empty list is exported as empty photos array`() {
        val json = JsonParser.parseString(
            SavedPhotosJson.encode(emptyList(), exportedAt = 1L)
        ).asJsonObject

        assertEquals(0, json["count"].asInt)
        assertEquals(0, json["photos"].asJsonArray.size())
    }
}
