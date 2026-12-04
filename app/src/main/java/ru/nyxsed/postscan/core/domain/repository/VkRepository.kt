package ru.nyxsed.postscan.core.domain.repository

import ru.nyxsed.postscan.core.data.models.response.groupsget.GroupsGetResponse
import ru.nyxsed.postscan.core.data.models.response.newsfeedget.WallGetResponse
import ru.nyxsed.postscan.core.domain.models.Comment
import ru.nyxsed.postscan.core.domain.models.Group
import ru.nyxsed.postscan.core.domain.models.LikeTarget
import ru.nyxsed.postscan.core.domain.models.LikesBatch
import ru.nyxsed.postscan.core.domain.models.VkAccount

interface VkRepository {
    fun getAccessToken(): String
    // null, если вход не выполнен
    fun getAccount(): VkAccount?
    suspend fun isContentLiked(ownerId: Long, itemId: Long, type: String, token: String): Boolean
    suspend fun wallGetPostsById(posts: String, token: String): WallGetResponse
    /** Проверяет фото одним запросом. В ответе только те, о которых VK ответил */
    suspend fun getPhotoLikes(photos: List<LikeTarget>, token: String): Map<LikeTarget, Boolean>
    /** Проверяет не больше 25 объектов одним запросом */
    suspend fun areContentsLiked(targets: List<LikeTarget>, token: String): LikesBatch
    /** Копирует фото в альбом "Сохранённые фотографии" */
    suspend fun copyPhoto(ownerId: Long, photoId: Long, token: String)
    suspend fun getComments(ownerId: Long, postId: Long, token: String): List<Comment>
    suspend fun wallGetPosts(ownerId: String, offset: Int, token: String): WallGetResponse
    suspend fun groupsGetById(token: String, groupId: String): GroupsGetResponse
    suspend fun groupsSearch(token: String, searchQuery: String): GroupsGetResponse
    suspend fun groupsGet(token: String): List<Group>
}