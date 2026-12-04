package ru.nyxsed.postscan.core.domain.models

/** Результат выгрузки: сколько картинок выгружено и под каким именем создан файл */
data class SavedPhotosExportResult(
    val count: Int,
    val fileName: String,
)
