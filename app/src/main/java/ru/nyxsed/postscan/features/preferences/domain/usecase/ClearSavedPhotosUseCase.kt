package ru.nyxsed.postscan.features.preferences.domain.usecase

import ru.nyxsed.postscan.core.domain.repository.SavedPhotosRepository

class ClearSavedPhotosUseCase(private val repository: SavedPhotosRepository) {
    /** @return сколько записей удалено */
    suspend operator fun invoke(): Int = repository.clear()
}
