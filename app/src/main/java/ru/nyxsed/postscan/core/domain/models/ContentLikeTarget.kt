package ru.nyxsed.postscan.core.domain.models

/** @return null, если для такого вложения VK не сообщает о лайках */
fun Content.toLikeTarget(): LikeTarget? {
    val likeType = when (type) {
        // для альбома сохранены идентификаторы его обложки, то есть фотографии
        "photo", "album" -> "photo"
        "video" -> "video"
        else -> return null
    }
    return LikeTarget(likeType, ownerId, contentId)
}
