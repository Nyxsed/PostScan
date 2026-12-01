package ru.nyxsed.postscan.core.data.mapper

import ru.nyxsed.postscan.core.data.models.response.likes.PhotosGetByIdResponse
import ru.nyxsed.postscan.core.domain.models.LikeTarget
import ru.nyxsed.postscan.core.domain.models.VkApiException

/** Отметки "мне нравится" из ответа photos.getById */
object PhotoLikesMapper {

    /** @return только фото, о которых VK ответил */
    fun mapResponse(response: PhotosGetByIdResponse): Map<LikeTarget, Boolean> {
        response.error?.let { throw VkApiException(it.errorCode, it.errorMsg) }
        val photos = checkNotNull(response.response) { "Empty photos.getById response" }
        return photos.mapNotNull { photo ->
            photo.likes?.let { LikeTarget("photo", photo.ownerId, photo.id) to (it.userLikes > 0) }
        }.toMap()
    }
}
