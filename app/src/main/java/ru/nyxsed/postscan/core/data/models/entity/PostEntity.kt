package ru.nyxsed.postscan.core.data.models.entity

import androidx.room.Entity
import androidx.room.Index

// номер поста уникален только в пределах стены, поэтому ключ составной
@Entity(
    tableName = "posts",
    primaryKeys = ["ownerId", "postId"],
    indices = [Index(value = ["publicationDate", "ownerId", "postId"])],
)
data class PostEntity(
    val postId : Long,
    val ownerId: Long,
    val ownerName: String,
    val ownerImageUrl: String,
    val publicationDate: Long,
    val contentText: String,
    val content: List<ContentEntity>,
    val isLiked: Boolean,
    val haveReposts: Boolean,
)
