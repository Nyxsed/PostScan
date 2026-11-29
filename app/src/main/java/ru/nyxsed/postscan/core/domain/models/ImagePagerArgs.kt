package ru.nyxsed.postscan.core.domain.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class ImagePagerArgs(
    val listContent: List<Content>,
    val index: Int,
) : Parcelable