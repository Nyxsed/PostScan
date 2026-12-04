package ru.nyxsed.postscan.core.data.models.response.photoscopy

import com.google.gson.annotations.SerializedName
import ru.nyxsed.postscan.core.data.models.response.ErrorResponse

data class PhotosCopyResponse(
    // идентификатор созданной копии
    @SerializedName("response")
    val response: Long?,
    @SerializedName("error")
    val error: ErrorResponse?,
)
