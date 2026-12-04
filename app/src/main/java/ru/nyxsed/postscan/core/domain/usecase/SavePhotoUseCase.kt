package ru.nyxsed.postscan.core.domain.usecase

import ru.nyxsed.postscan.core.domain.models.Content
import ru.nyxsed.postscan.core.domain.models.SavePhotoResult
import ru.nyxsed.postscan.core.domain.repository.SavedPhotosRepository

class SavePhotoUseCase(private val repository: SavedPhotosRepository) {
    suspend operator fun invoke(content: Content): SavePhotoResult = repository.save(content)
}
