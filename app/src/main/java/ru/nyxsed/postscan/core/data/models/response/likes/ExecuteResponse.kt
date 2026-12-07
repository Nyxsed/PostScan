package ru.nyxsed.postscan.core.data.models.response.likes

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName
import ru.nyxsed.postscan.core.data.models.response.ErrorResponse

data class ExecuteResponse(
    // на месте неудачного вызова VK возвращает false
    @SerializedName("response")
    val response: List<JsonElement>?,
    @SerializedName("execute_errors")
    val executeErrors: List<ErrorResponse>?,
    @SerializedName("error")
    val error: ErrorResponse?,
)
