package ru.nyxsed.postscan.core.data.mapper

import ru.nyxsed.postscan.core.data.models.response.likes.ExecuteResponse
import ru.nyxsed.postscan.core.domain.models.LikeTarget
import ru.nyxsed.postscan.core.domain.models.LikesBatch
import ru.nyxsed.postscan.core.domain.models.VkApiException

/** Объединяет вызовы likes.isLiked в один запрос execute */
object LikesExecuteMapper {

    fun buildCode(targets: List<LikeTarget>): String =
        targets.joinToString(separator = ",", prefix = "return [", postfix = "];") {
            """API.likes.isLiked({"type":"${it.type}","owner_id":${it.ownerId},"item_id":${it.itemId}})"""
        }

    fun mapResponse(response: ExecuteResponse, size: Int): LikesBatch {
        response.error?.let { throw VkApiException(it.errorCode, it.errorMsg) }
        val items = checkNotNull(response.response) { "Empty execute response" }
        val liked = List(size) { index ->
            val item = items.getOrNull(index)
            if (item != null && item.isJsonObject) {
                item.asJsonObject.get("liked")?.asInt?.let { it == 1 }
            } else {
                null
            }
        }
        val errors = response.executeErrors.orEmpty()
        return LikesBatch(
            liked = liked,
            errorCodes = errors.map { it.errorCode },
            errorMessages = errors.associate { it.errorCode to it.errorMsg },
        )
    }
}
