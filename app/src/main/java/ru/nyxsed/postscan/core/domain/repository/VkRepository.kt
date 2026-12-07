package ru.nyxsed.postscan.core.domain.repository

import ru.nyxsed.postscan.core.domain.models.Comment
import ru.nyxsed.postscan.core.domain.models.Group
import ru.nyxsed.postscan.core.domain.models.GroupsResult
import ru.nyxsed.postscan.core.domain.models.LikeTarget
import ru.nyxsed.postscan.core.domain.models.LikesBatch
import ru.nyxsed.postscan.core.domain.models.Post
import ru.nyxsed.postscan.core.domain.models.VkAccount

interface VkRepository {
    fun getAccessToken(): String
    // null, если вход не выполнен
    fun getAccount(): VkAccount?
    suspend fun isContentLiked(ownerId: Long, itemId: Long, type: String, token: String): Boolean
    /** Лайки на постах: (ownerId, postId) - стоит ли лайк. Ошибка VK - [VkApiException][ru.nyxsed.postscan.core.domain.models.VkApiException] */
    suspend fun getPostLikes(posts: String, token: String): Map<Pair<Long, Long>, Boolean>
    /** Проверяет фото одним запросом. В ответе только те, о которых VK ответил */
    suspend fun getPhotoLikes(photos: List<LikeTarget>, token: String): Map<LikeTarget, Boolean>
    /** Проверяет не больше 25 объектов одним запросом */
    suspend fun areContentsLiked(targets: List<LikeTarget>, token: String): LikesBatch
    suspend fun getComments(ownerId: Long, postId: Long, token: String): List<Comment>
    /** Страница стены. Пустой список - посты кончились */
    suspend fun wallGetPosts(ownerId: String, offset: Int, token: String): List<Post>
    suspend fun groupsGetById(token: String, groupId: String): GroupsResult
    suspend fun groupsSearch(token: String, searchQuery: String): GroupsResult
    suspend fun groupsGet(token: String): List<Group>
}