package ru.nyxsed.postscan.core.data.repository

import com.vk.id.VKID
import ru.nyxsed.postscan.core.data.mapper.LikesExecuteMapper
import ru.nyxsed.postscan.core.data.mapper.PhotoLikesMapper
import ru.nyxsed.postscan.core.data.mapper.VkMapper
import ru.nyxsed.postscan.core.data.models.response.groupsget.GroupsGetResponse
import ru.nyxsed.postscan.core.data.network.ApiService
import ru.nyxsed.postscan.core.domain.models.Comment
import ru.nyxsed.postscan.core.domain.models.Group
import ru.nyxsed.postscan.core.domain.models.GroupsResult
import ru.nyxsed.postscan.core.domain.models.Post
import ru.nyxsed.postscan.core.domain.models.LikeTarget
import ru.nyxsed.postscan.core.domain.models.LikesBatch
import ru.nyxsed.postscan.core.domain.models.VkApiException
import ru.nyxsed.postscan.core.domain.models.VkAccount
import ru.nyxsed.postscan.core.domain.repository.VkRepository

class VkRepositoryImpl(
    private val apiService: ApiService,
    private val mapper: VkMapper,
) : VkRepository {

    override fun getAccessToken(): String {
        return VKID.Companion.instance.accessToken?.token ?: throw IllegalStateException("Token is null")
    }

    override fun getAccount(): VkAccount? {
        val accessToken = VKID.instance.accessToken ?: return null
        val user = accessToken.userData
        return VkAccount(
            name = "${user.firstName} ${user.lastName}".trim(),
            avatarUrl = user.photo200 ?: user.photo100 ?: "",
        )
    }

    override suspend fun groupsGet(
        token: String,
    ): List<Group> {
        val response = apiService.groupsGet(
            token = token,
        )
        response.error?.let { throw VkApiException(it.errorCode, it.errorMsg) }
        return mapper.mapGroupsGetResponseToGroups(response)
    }

    override suspend fun groupsSearch(
        token: String,
        searchQuery: String,
    ): GroupsResult {
        return apiService.groupsSearch(token, searchQuery).toResult()
    }

    override suspend fun groupsGetById(
        token: String,
        groupId: String,
    ): GroupsResult {
        return apiService.groupsGetById(token, groupId).toResult()
    }

    private fun GroupsGetResponse.toResult() =
        GroupsResult(mapper.mapGroupsGetResponseToGroups(this), error?.errorMsg)

    override suspend fun wallGetPosts(
        ownerId: String,
        offset: Int,
        token: String,
    ): List<Post> {
        val response = apiService.wallGet(token, ownerId, offset)
        response.error?.let { throw VkApiException(it.errorCode, it.errorMsg) }
        return mapper.mapWallGetResponseToPosts(response)
    }

    override suspend fun isContentLiked(
        ownerId: Long,
        itemId: Long,
        type: String,
        token: String,
    ): Boolean {
        val response = apiService.isLiked(token, ownerId, itemId, type)
        response.error?.let { throw VkApiException(it.errorCode, it.errorMsg) }
        val content = checkNotNull(response.response) { "Empty likes.isLiked response" }
        return content.liked == 1
    }

    override suspend fun getPostLikes(
        posts: String,
        token: String,
    ): Map<Pair<Long, Long>, Boolean> {
        val response = apiService.wallGetById(token, posts)
        response.error?.let { throw VkApiException(it.errorCode, it.errorMsg) }
        return mapper.mapWallGetResponseToLikes(response)
    }

    override suspend fun getPhotoLikes(
        photos: List<LikeTarget>,
        token: String,
    ): Map<LikeTarget, Boolean> {
        val ids = photos.joinToString(",") { "${it.ownerId}_${it.itemId}" }
        return PhotoLikesMapper.mapResponse(apiService.photosGetById(token, ids))
    }

    override suspend fun areContentsLiked(
        targets: List<LikeTarget>,
        token: String,
    ): LikesBatch {
        val response = apiService.execute(token, LikesExecuteMapper.buildCode(targets))
        return LikesExecuteMapper.mapResponse(response, targets.size)
    }

    override suspend fun getComments(
        ownerId: Long,
        postId: Long,
        token: String,
    ): List<Comment> {
        val response = apiService.wallGetComments(
            token = token,
            ownerId = ownerId,
            postId = postId
        )
        return mapper.mapWallGetCommentsResponseToComments(response)
    }
}