package ru.nyxsed.postscan.features.imagepager.domain.model

import java.io.File

enum class ImageSearchSource {
    GOOGLE_LENS,
    YANDEX,
    SAUCENAO,
    ASCII2D,
}

enum class ShareTarget(val packageName: String?) {
    ANY(null),
    CHATGPT("com.openai.chatgpt"),
    GEMINI("com.google.android.apps.bard"),
}

data class SearchImage(
    val file: File,
    val mimeType: String,
)

data class ImageSearchMatch(
    val similarity: Float,
    val titles: List<String>,
    val author: String?,
    val sourceUrl: String?,
    val site: String?,
)
