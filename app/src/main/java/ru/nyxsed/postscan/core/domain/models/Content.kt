package ru.nyxsed.postscan.core.domain.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class Content(
    val contentId: Long,
    val ownerId: Long,
    val type: String,
    val urlSmall: String,
    val urlMedium: String,
    val urlBig: String,
    val title: String,
    // размеры превью, 0 - неизвестны (посты, загруженные раньше)
    val width: Int = 0,
    val height: Int = 0,
) : Parcelable
