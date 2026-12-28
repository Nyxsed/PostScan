package ru.nyxsed.postscan.features.pickgroup.domain.usecase

import ru.nyxsed.postscan.core.domain.models.Group
import ru.nyxsed.postscan.core.domain.repository.VkRepository

class SearchGroupsUseCase(
    private val vkRepository: VkRepository,
) {
    suspend operator fun invoke(searchQuery: String): List<Group> {
        val token = vkRepository.getAccessToken()
        val byId = vkRepository.groupsGetById(token = token, groupId = searchQuery)
        val search = vkRepository.groupsSearch(token = token, searchQuery = searchQuery)

        // достаточно, чтобы ответило хотя бы одно из двух
        if (byId.error != null && search.error != null) {
            throw IllegalStateException(byId.error)
        }

        return (byId.groups + search.groups).distinct()
    }
}
