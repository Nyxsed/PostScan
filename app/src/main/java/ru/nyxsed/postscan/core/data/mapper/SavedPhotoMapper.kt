package ru.nyxsed.postscan.core.data.mapper

import ru.nyxsed.postscan.core.data.models.entity.SavedPhotoEntity
import ru.nyxsed.postscan.core.domain.models.Content
import ru.nyxsed.postscan.core.domain.models.SavedPhoto

object SavedPhotoMapper {
    fun SavedPhotoEntity.toDomain(): SavedPhoto =
        SavedPhoto(
            content = Content(
                contentId = contentId,
                ownerId = ownerId,
                type = type,
                urlSmall = urlSmall,
                urlMedium = urlMedium,
                urlBig = urlBig,
                title = title,
                width = width,
                height = height,
            ),
            savedAt = savedAt,
        )

    fun Content.toEntity(savedAt: Long): SavedPhotoEntity =
        SavedPhotoEntity(
            ownerId = ownerId,
            contentId = contentId,
            type = type,
            urlSmall = urlSmall,
            urlMedium = urlMedium,
            urlBig = urlBig,
            title = title,
            width = width,
            height = height,
            savedAt = savedAt,
        )
}
