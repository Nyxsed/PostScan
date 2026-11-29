package ru.nyxsed.postscan.core.domain.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class Post(
    val postId : Long,
    val ownerId: Long,
    val ownerName: String,
    val ownerImageUrl: String,
    val publicationDate: Long,
    val contentText: String,
    val content: List<Content>,
    val isLiked: Boolean,
    val haveReposts: Boolean,
) : Parcelable