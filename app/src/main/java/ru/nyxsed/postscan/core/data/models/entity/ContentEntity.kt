package ru.nyxsed.postscan.core.data.models.entity

import com.google.gson.annotations.SerializedName

// хранится в базе как JSON, поэтому имена заданы явно и не зависят от обфускации и переименований
data class ContentEntity(
    @SerializedName("contentId")
    val contentId: Long,
    @SerializedName("ownerId")
    val ownerId: Long,
    @SerializedName("type")
    val type: String,
    @SerializedName("urlSmall")
    val urlSmall: String,
    @SerializedName("urlMedium")
    val urlMedium: String,
    @SerializedName("urlBig")
    val urlBig: String,
    @SerializedName("title")
    val title: String,
    @SerializedName("width")
    val width: Int = 0,
    @SerializedName("height")
    val height: Int = 0,
)
