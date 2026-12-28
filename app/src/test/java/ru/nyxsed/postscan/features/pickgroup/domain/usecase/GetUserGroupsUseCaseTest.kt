package ru.nyxsed.postscan.features.pickgroup.domain.usecase

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.nyxsed.postscan.core.domain.models.VkApiException
import ru.nyxsed.postscan.core.domain.repository.VkRepository
import ru.nyxsed.postscan.stubGroup
import java.io.IOException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class GetUserGroupsUseCaseTest {

    private val vkRepository = mockk<VkRepository>()
    private lateinit var useCase: GetUserGroupsUseCase
    private val groups = listOf(stubGroup(groupId = 1L))

    @BeforeEach
    fun setup() {
        useCase = GetUserGroupsUseCase(vkRepository)
        every { vkRepository.getAccessToken() } returns "token"
    }

    @Test
    fun `token is requested only when flow is collected`() = runTest {
        coEvery { vkRepository.groupsGet("token") } returns groups

        val flow = useCase()
        verify(exactly = 0) { vkRepository.getAccessToken() }

        assertEquals(groups, flow.first())
        verify(exactly = 1) { vkRepository.getAccessToken() }
    }

    @Test
    fun `network failure is retried and succeeds`() = runTest {
        var attempts = 0
        coEvery { vkRepository.groupsGet("token") } answers {
            attempts++
            if (attempts < 3) throw IOException("network") else groups
        }

        assertEquals(groups, useCase().first())
        assertEquals(3, attempts)
    }

    @Test
    fun `VK error is not retried`() = runTest {
        coEvery { vkRepository.groupsGet("token") } throws VkApiException(5, "auth failed")

        val error = assertFailsWith<VkApiException> { useCase().first() }

        assertEquals(5, error.code)
        coVerify(exactly = 1) { vkRepository.groupsGet("token") }
    }
}
