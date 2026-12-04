package ru.nyxsed.postscan.features.preferences.domain.usecase

import android.net.Uri
import ru.nyxsed.postscan.core.domain.repository.SavedPhotosRepository

class ExportSavedPhotosUseCase(private val repository: SavedPhotosRepository) {
    /** @return сколько картинок записано в файл */
    suspend operator fun invoke(uri: Uri): Int = repository.export(uri)
}
