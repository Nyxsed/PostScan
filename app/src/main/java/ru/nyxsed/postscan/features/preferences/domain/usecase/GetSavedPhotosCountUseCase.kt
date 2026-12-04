package ru.nyxsed.postscan.features.preferences.domain.usecase

import kotlinx.coroutines.flow.Flow
import ru.nyxsed.postscan.core.domain.repository.SavedPhotosRepository

class GetSavedPhotosCountUseCase(private val repository: SavedPhotosRepository) {
    operator fun invoke(): Flow<Int> = repository.getCount()
}
