package ru.nyxsed.postscan.core.data.mapper

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import ru.nyxsed.postscan.core.data.mapper.SavedPhotoMapper.toDomain
import ru.nyxsed.postscan.core.data.mapper.SavedPhotoMapper.toEntity
import ru.nyxsed.postscan.stubContent

class SavedPhotoMapperTest {

    @Test
    fun `content and savedAt survive a round trip`() {
        val content = stubContent(
            contentId = 7,
            ownerId = -3,
            type = "album",
            urlSmall = "small",
            urlMedium = "medium",
            urlBig = "big",
            title = "album title",
        )

        val savedPhoto = content.toEntity(savedAt = 42L).toDomain()

        assertEquals(content, savedPhoto.content)
        assertEquals(42L, savedPhoto.savedAt)
    }
}
