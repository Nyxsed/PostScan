package ru.nyxsed.postscan.core.data.mapper

import com.google.gson.JsonParser
import org.junit.jupiter.api.Assertions.assertEquals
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
    fun `empty list is exported as empty photos array`() {
        val json = JsonParser.parseString(
            SavedPhotosJson.encode(emptyList(), exportedAt = 1L)
        ).asJsonObject

        assertEquals(0, json["count"].asInt)
        assertEquals(0, json["photos"].asJsonArray.size())
    }
}
