package ru.nyxsed.postscan.core.data.models.entity

import androidx.room.Entity
import androidx.room.Index

/**
 * Картинка, сохранённая пользователем из поста.
 *
 * Ключ натуральный: одна и та же картинка не попадает в таблицу дважды.
 */
@Entity(
    tableName = "saved_photos",
    primaryKeys = ["ownerId", "contentId", "type"],
    indices = [Index(value = ["savedAt"])],
)
data class SavedPhotoEntity(
    val ownerId: Long,
    val contentId: Long,
    val type: String,
    val urlSmall: String,
    val urlMedium: String,
    val urlBig: String,
    val title: String,
    val width: Int,
    val height: Int,
    val savedAt: Long,
)
