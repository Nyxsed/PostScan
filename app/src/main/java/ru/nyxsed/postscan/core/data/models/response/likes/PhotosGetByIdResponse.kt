package ru.nyxsed.postscan.core.data.models.response.likes

import com.google.gson.annotations.SerializedName
import ru.nyxsed.postscan.core.data.models.response.ErrorResponse
import ru.nyxsed.postscan.core.data.models.response.newsfeedget.LikesResponse

data class PhotosGetByIdResponse(
    @SerializedName("response")
    val response: List<PhotoLikesResponse>?,
    @SerializedName("error")
    val error: ErrorResponse?,
)

data class PhotoLikesResponse(
    @SerializedName("id")
    val id: Long,
    @SerializedName("owner_id")
    val ownerId: Long,
    // есть только при extended=1
    @SerializedName("likes")
    val likes: LikesResponse?,
)
