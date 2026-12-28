package ru.nyxsed.postscan.core.data.repository

import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import ru.nyxsed.postscan.core.data.mapper.VkMapper
import ru.nyxsed.postscan.core.data.models.response.ErrorResponse
import ru.nyxsed.postscan.core.data.models.response.groupsget.GroupResponse
import ru.nyxsed.postscan.core.data.models.response.groupsget.GroupsGetContentResponse
import ru.nyxsed.postscan.core.data.models.response.groupsget.GroupsGetResponse
import ru.nyxsed.postscan.core.data.network.ApiService
import ru.nyxsed.postscan.core.domain.models.VkApiException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class VkRepositoryImplTest {

    private val apiService = mockk<ApiService>()
    private val repository = VkRepositoryImpl(apiService, VkMapper())

    @Test
    fun `groupsGet throws VkApiException when VK returns an error`() = runTest {
        coEvery { apiService.groupsGet("token") } returns GroupsGetResponse(
            response = null,
            error = ErrorResponse(errorCode = 5, errorMsg = "User authorization failed", errorText = "auth"),
        )

        val error = assertFailsWith<VkApiException> {
            repository.groupsGet("token")
        }

        assertEquals(5, error.code)
        assertEquals("User authorization failed", error.message)
    }

    @Test
    fun `groupsGet maps groups from successful response`() = runTest {
        coEvery { apiService.groupsGet("token") } returns GroupsGetResponse(
            response = GroupsGetContentResponse(
                groups = null,
                items = listOf(GroupResponse(id = 42L, name = "Group", photo50 = "url", screenName = "group")),
            ),
            error = null,
        )

        val groups = repository.groupsGet("token")

        assertEquals(1, groups.size)
        assertEquals(42L, groups.single().groupId)
        assertEquals("Group", groups.single().name)
    }
}
