package ru.nyxsed.postscan.core.domain.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class Group(
    val groupId: Long,
    val name: String,
    val screenName: String,
    val avatarUrl: String,
    var lastFetchDate: Long,
    // посты группы не удаляются при прокрутке
    val keepViewedPosts: Boolean = false,
) : Parcelable
