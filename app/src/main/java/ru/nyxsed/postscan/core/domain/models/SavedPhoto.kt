package ru.nyxsed.postscan.core.domain.models

/** Сохранённая картинка и время, когда её добавили */
data class SavedPhoto(
    val content: Content,
    val savedAt: Long,
)
