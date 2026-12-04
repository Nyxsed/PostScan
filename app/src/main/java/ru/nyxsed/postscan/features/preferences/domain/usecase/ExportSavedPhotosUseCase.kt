package ru.nyxsed.postscan.features.preferences.domain.usecase

import ru.nyxsed.postscan.core.domain.models.SavedPhotosExportResult
import ru.nyxsed.postscan.core.domain.repository.SavedPhotosRepository

class ExportSavedPhotosUseCase(private val repository: SavedPhotosRepository) {
    /** Пишет JSON в Download и очищает таблицу; возвращает число картинок и имя файла */
    suspend operator fun invoke(fileName: String): SavedPhotosExportResult =
        repository.exportAndClear(fileName)
}
