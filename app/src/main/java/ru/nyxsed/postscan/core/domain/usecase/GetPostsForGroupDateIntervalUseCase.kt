package ru.nyxsed.postscan.core.domain.usecase

import ru.nyxsed.postscan.core.domain.models.Group
import ru.nyxsed.postscan.core.domain.models.Post
import ru.nyxsed.postscan.core.domain.models.SettingKey
import ru.nyxsed.postscan.core.domain.repository.DataStoreRepository
import ru.nyxsed.postscan.core.domain.repository.VkRepository

class GetPostsForGroupDateIntervalUseCase(
    private val vkRepository: VkRepository,
    private val dataStoreRepository: DataStoreRepository,
) {
    suspend operator fun invoke(group: Group, startDate: Long, endDate: Long) : List<Post> {
        var offset: Int = 0
        val posts = mutableListOf<Post>()
        val notLoadLikedPosts = dataStoreRepository.getBoolean(SettingKey.NOT_LOAD_LIKED_POSTS)
        val token = vkRepository.getAccessToken()
        val ownerId = (group.groupId * -1).toString()

        while (true) {
            val responsePosts = vkRepository.wallGetPosts(
                token = token,
                ownerId = ownerId,
                offset = offset
            )
            if (responsePosts.isEmpty()) break

            responsePosts
                .filter { it.publicationDate in startDate..endDate }
                .filter { if (notLoadLikedPosts) !it.isLiked else true }
                .forEach { posts.add(it) }

            if (responsePosts.last().publicationDate < startDate) break

            offset += 100
        }
        return posts.toList()
    }
}