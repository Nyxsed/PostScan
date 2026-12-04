package ru.nyxsed.postscan.core.domain.usecase

import ru.nyxsed.postscan.core.data.mapper.VkMapper
import ru.nyxsed.postscan.core.domain.models.Group
import ru.nyxsed.postscan.core.domain.models.Post
import ru.nyxsed.postscan.core.domain.models.VkApiException
import ru.nyxsed.postscan.core.domain.repository.VkRepository

class GetPostsForGroupDateIntervalUseCase(
    private val vkRepository: VkRepository,
    private val mapper: VkMapper,
) {
    suspend operator fun invoke(group: Group, startDate: Long, endDate: Long) : List<Post> {
        var offset: Int = 0
        val posts = mutableListOf<Post>()
        val token = vkRepository.getAccessToken()
        val ownerId = (group.groupId * -1).toString()

        while (true) {
            val response = vkRepository.wallGetPosts(
                token = token,
                ownerId = ownerId,
                offset = offset
            )
            response.error?.let { throw VkApiException(it.errorCode, it.errorMsg) }

            if (response.content == null || response.content.items.isNullOrEmpty()) break

            val responsePosts = mapper.mapWallGetResponseToPosts(response)

            responsePosts
                .filter { it.publicationDate in startDate..endDate }
                .forEach { posts.add(it) }

            if (responsePosts.last().publicationDate < startDate) break

            offset += 100
        }
        return posts.toList()
    }
}