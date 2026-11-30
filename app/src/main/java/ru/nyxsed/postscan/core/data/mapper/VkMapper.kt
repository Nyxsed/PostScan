package ru.nyxsed.postscan.core.data.mapper

import ru.nyxsed.postscan.core.data.models.response.groupsget.GroupsGetResponse
import ru.nyxsed.postscan.core.data.models.response.newsfeedget.AttachmentResponse
import ru.nyxsed.postscan.core.data.models.response.newsfeedget.WallGetResponse
import ru.nyxsed.postscan.core.data.models.response.wallgetcomments.ItemResponse
import ru.nyxsed.postscan.core.data.models.response.wallgetcomments.ProfilesResponse
import ru.nyxsed.postscan.core.data.models.response.wallgetcomments.WallGetCommentsResponse
import ru.nyxsed.postscan.core.domain.models.Comment
import ru.nyxsed.postscan.core.domain.models.Content
import ru.nyxsed.postscan.core.domain.models.Group
import ru.nyxsed.postscan.core.domain.models.Post
import kotlin.math.absoluteValue

class VkMapper {
    fun mapWallGetResponseToPosts(response: WallGetResponse): List<Post> {
        val result = mutableListOf<Post>()

        val posts = response.content?.items
        val groups = response.content?.groups

        posts?.let { posts ->
            for (post in posts) {
                val group = groups?.find { it.id == post.ownerId?.absoluteValue ?: 0 } ?: continue

                val listContent: MutableList<Content> = mutableListOf()

                post.attachments?.forEach { attachment ->
                    val content = getContentEntity(attachment)
                    if (content != null) {
                        listContent.add(content)
                    }
                }

                val copyHistory = post.copyHistory
                copyHistory?.forEach { repost ->
                    val listRepostContent: MutableList<Content> = mutableListOf()

                    repost.attachments?.forEach { attachment ->
                        val content = getContentEntity(attachment)
                        if (content != null) {
                            listRepostContent.add(content)
                        }
                    }
                    listContent.addAll(listRepostContent)
                }

                val isLiked = post.likes?.userLikes?.let { it > 0 } ?: false
                val safeOwnerId = post.ownerId ?: 0
                val publicationDate = (post.date ?: 0) * 1000

                val postEnt = Post(
                    postId = post.id ?: 0,
                    ownerId = safeOwnerId,
                    ownerName = group.name ?: "",
                    ownerImageUrl = group.photo50 ?: "",
                    publicationDate = publicationDate,
                    contentText = post.text ?: "",
                    isLiked = isLiked,
                    content = listContent,
                    haveReposts = !copyHistory.isNullOrEmpty()
                )

                result.add(postEnt)
            }
        }

        return result
    }

    /** Отметки "мне нравится" по постам: (ownerId, postId) - стоит ли лайк */
    fun mapWallGetResponseToLikes(response: WallGetResponse): Map<Pair<Long, Long>, Boolean> =
        response.content?.items.orEmpty()
            .associate { post -> (post.ownerId to post.id) to ((post.likes?.userLikes ?: 0) > 0) }

    fun mapGroupsGetResponseToGroups(response: GroupsGetResponse): List<Group> {
        val result = mutableListOf<Group>()

        val items = response.response?.items
        val groups = response.response?.groups

        items?.forEach { groupItem ->
            val group = Group(
                groupId = groupItem.id,
                name = groupItem.name,
                screenName = groupItem.screenName,
                avatarUrl = groupItem.photo50,
                lastFetchDate = System.currentTimeMillis()
            )
            result.add(group)
        }

        groups?.forEach { groupItem ->
            val group = Group(
                groupId = groupItem.id,
                name = groupItem.name,
                screenName = groupItem.screenName,
                avatarUrl = groupItem.photo50,
                lastFetchDate = System.currentTimeMillis()
            )
            result.add(group)
        }

        return result
    }

    fun mapWallGetCommentsResponseToComments(response: WallGetCommentsResponse): List<Comment> {
        val result = mutableListOf<Comment>()

        val comments = response.content?.items
        val profiles = response.content?.profiles

        comments?.let { comments ->
            for (comment in comments) {

                val threadComments = comment.thread?.items
                threadComments?.let { threadComments ->

                    for (threadComment in threadComments) {
                        val threadProfile = profiles?.find { it.id == threadComment.fromId.absoluteValue } ?: continue
                        val threadCommentEntity = getCommentEntity(
                            comment = threadComment,
                            profile = threadProfile,
                        )
                        result.add(threadCommentEntity)
                    }
                }

                val profile = profiles?.find { it.id == comment.fromId.absoluteValue } ?: continue
                val commentEntity = getCommentEntity(
                    comment = comment,
                    profile = profile,
                )

                result.add(commentEntity)
            }
        }

        return result
    }

    private fun getCommentEntity(comment: ItemResponse, profile: ProfilesResponse): Comment {
        val listContent: MutableList<Content> = mutableListOf()

        comment.attachments?.forEach { attachment ->
            val content = getContentEntity(attachment)
            if (content != null) {
                listContent.add(content)
            }
        }

        return Comment(
            commentId = comment.commentId,
            ownerId = comment.ownerId,
            ownerName = "${profile.firstName} ${profile.lastName}",
            ownerImageUrl = profile.photo50,
            publicationDate = comment.date,
            contentText = comment.text,
            content = listContent,
            parentStack = comment.parentsStack.firstOrNull()
        )
    }

    private fun getContentEntity(attachment: AttachmentResponse): Content? {
        var contentId: Long = 0
        var ownerId: Long = 0
        var sizes: List<ImageSize> = emptyList()
        var title: String = ""

        when (attachment.type) {
            "photo" -> attachment.photo?.let { photo ->
                contentId = photo.id
                ownerId = photo.ownerId
                sizes = photo.sizes.map { ImageSize(it.url, it.width, it.height, it.type) }
            }

            "video" -> attachment.video?.let { video ->
                contentId = video.id
                ownerId = video.ownerId
                sizes = video.image.map { ImageSize(it.url, it.width, it.height) }
            }

            "album" -> attachment.album?.let { album ->
                contentId = album.thumb.id
                ownerId = album.thumb.ownerId
                sizes = album.thumb.sizes.map { ImageSize(it.url, it.width, it.height, it.type) }
                title = album.title
            }

            "doc" -> attachment.doc?.let { doc ->
                contentId = doc.id
                ownerId = doc.ownerId
                sizes = doc.preview?.photo?.sizes.orEmpty().map { ImageSize(it.src, it.width, it.height, it.type) }
            }
        }

        if (contentId == 0L) return null

        val preview = ImageSizeSelector.select(sizes, ImageSizeSelector.PREVIEW)

        return Content(
            contentId = contentId,
            ownerId = ownerId,
            type = attachment.type.orEmpty(),
            urlSmall = ImageSizeSelector.select(sizes, ImageSizeSelector.THUMBNAIL)?.url.orEmpty(),
            urlMedium = preview?.url.orEmpty(),
            urlBig = ImageSizeSelector.select(sizes, ImageSizeSelector.GALLERY)?.url.orEmpty(),
            title = title,
            width = preview?.width ?: 0,
            height = preview?.height ?: 0,
        )
    }
}
