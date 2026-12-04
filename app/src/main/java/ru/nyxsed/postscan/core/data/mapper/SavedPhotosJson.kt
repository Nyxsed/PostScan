package ru.nyxsed.postscan.core.data.mapper

import com.google.gson.GsonBuilder
import com.google.gson.annotations.SerializedName
import ru.nyxsed.postscan.core.domain.models.SavedPhoto

/**
 * Формат файла postscan_data.json.
 *
 * Имена полей заданы явно: release-сборка обфусцируется, и без аннотаций
 * в JSON попали бы переименованные свойства.
 */
object SavedPhotosJson {
    private const val VERSION = 1
    private const val APP_NAME = "PostScan"

    // без HTML-экранирования: иначе Gson пишет & и = в ссылках как \u0026 и \u003d,
    // и файл выглядит так, будто ссылки битые
    private val gson = GsonBuilder()
        .disableHtmlEscaping()
        .setPrettyPrinting()
        .create()

    fun encode(photos: List<SavedPhoto>, exportedAt: Long): String =
        gson.toJson(
            ExportFile(
                app = APP_NAME,
                version = VERSION,
                exportedAt = exportedAt,
                count = photos.size,
                photos = photos.map { it.toExportPhoto() },
            )
        )

    private fun SavedPhoto.toExportPhoto(): ExportPhoto =
        ExportPhoto(
            savedAt = savedAt,
            contentId = content.contentId,
            ownerId = content.ownerId,
            type = content.type,
            urlSmall = content.urlSmall,
            urlMedium = content.urlMedium,
            urlBig = content.urlBig,
            title = content.title,
            width = content.width,
            height = content.height,
        )

    private data class ExportFile(
        @SerializedName("app") val app: String,
        @SerializedName("version") val version: Int,
        @SerializedName("exportedAt") val exportedAt: Long,
        @SerializedName("count") val count: Int,
        @SerializedName("photos") val photos: List<ExportPhoto>,
    )

    private data class ExportPhoto(
        @SerializedName("savedAt") val savedAt: Long,
        @SerializedName("contentId") val contentId: Long,
        @SerializedName("ownerId") val ownerId: Long,
        @SerializedName("type") val type: String,
        @SerializedName("urlSmall") val urlSmall: String,
        @SerializedName("urlMedium") val urlMedium: String,
        @SerializedName("urlBig") val urlBig: String,
        @SerializedName("title") val title: String,
        @SerializedName("width") val width: Int,
        @SerializedName("height") val height: Int,
    )
}
