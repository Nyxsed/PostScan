package ru.nyxsed.postscan.core.domain.usecase

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import ru.nyxsed.postscan.core.domain.repository.PhotoTokenStore
import ru.nyxsed.postscan.core.domain.repository.VkRepository
import ru.nyxsed.postscan.stubContent

class SavePhotosUseCaseTest {
    private val vkRepository = mockk<VkRepository>()
    private val photoTokenStore = mockk<PhotoTokenStore>()
    private val useCase = SavePhotosUseCase(vkRepository, photoTokenStore)

    @Test
    fun `copies photos and album covers, skips other attachments`() = runTest {
        every { photoTokenStore.get() } returns "token"
        coEvery { vkRepository.copyPhoto(any(), any(), any()) } returns Unit

        val saved = useCase(
            listOf(
                stubContent(contentId = 1, ownerId = -5, type = "photo"),
                stubContent(contentId = 2, type = "video"),
                stubContent(contentId = 3, type = "album"),
                stubContent(contentId = 4, type = "doc"),
            )
        )

        assertEquals(2, saved)
        coVerify(exactly = 1) { vkRepository.copyPhoto(-5, 1, "token") }
        coVerify(exactly = 1) { vkRepository.copyPhoto(1, 3, "token") }
        coVerify(exactly = 2) { vkRepository.copyPhoto(any(), any(), any()) }
    }
}
