package ru.nyxsed.postscan.core.data.models.response.likes

import com.google.gson.annotations.SerializedName

data class IsLikedContentResponse(
    @SerializedName("liked")
    val liked: Int,
)
