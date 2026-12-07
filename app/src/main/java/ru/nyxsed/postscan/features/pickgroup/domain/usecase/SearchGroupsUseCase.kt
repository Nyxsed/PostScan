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

        // достаточно, чтобы ответил хотя бы один из запросов
        if (byId.error != null && search.error != null) {
            throw Exception("${byId.error} || ${search.error}")
        }

        return (byId.groups + search.groups).distinct()
    }
}