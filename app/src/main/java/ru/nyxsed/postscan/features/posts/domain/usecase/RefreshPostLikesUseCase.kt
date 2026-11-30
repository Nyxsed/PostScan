package ru.nyxsed.postscan.features.posts.domain.usecase

import ru.nyxsed.postscan.core.data.mapper.VkMapper
import ru.nyxsed.postscan.core.domain.models.Post
import ru.nyxsed.postscan.core.domain.repository.DbRepository
import ru.nyxsed.postscan.core.domain.repository.VkRepository

/** Узнаёт в VK, стоят ли сейчас лайки на постах, и сохраняет изменившиеся */
class RefreshPostLikesUseCase(
    private val vkRepository: VkRepository,
    private val dbRepository: DbRepository,
    private val mapper: VkMapper,
) {
    private companion object {
        const val MAX_POSTS_PER_REQUEST = 100
    }

    suspend operator fun invoke(posts: List<Post>) {
        val token = vkRepository.getAccessToken()
        posts.chunked(MAX_POSTS_PER_REQUEST).forEach { chunk ->
            val response = vkRepository.wallGetPostsById(
                posts = chunk.joinToString(",") { "${it.ownerId}_${it.postId}" },
                token = token,
            )
            response.error?.let { throw Exception(it.errorMsg) }

            // удалённых и закрытых постов в ответе нет, у них остаётся прежняя отметка
            val actual = mapper.mapWallGetResponseToLikes(response)
            chunk.forEach { post ->
                val isLiked = actual[post.ownerId to post.postId] ?: return@forEach
                if (isLiked != post.isLiked) {
                    dbRepository.updatePostLike(post.ownerId, post.postId, isLiked)
                }
            }
        }
    }
}
