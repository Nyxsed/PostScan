package ru.nyxsed.postscan.core.domain.usecase

import ru.nyxsed.postscan.core.domain.models.Content
import ru.nyxsed.postscan.core.domain.models.isSavablePhoto
import ru.nyxsed.postscan.core.domain.repository.PhotoTokenStore
import ru.nyxsed.postscan.core.domain.repository.VkRepository

class SavePhotosUseCase(
    private val vkRepository: VkRepository,
    private val photoTokenStore: PhotoTokenStore,
) {
    /**
     * Добавляет фото из [contents] в сохранённые, остальные вложения пропускает.
     * Останавливается на первой ошибке
     *
     * @return сколько фото сохранено
     */
    suspend operator fun invoke(contents: List<Content>): Int {
        val photos = contents.filter { it.isSavablePhoto }
        if (photos.isEmpty()) return 0
        val token = checkNotNull(photoTokenStore.get()) { "No photo token" }
        photos.forEach { vkRepository.copyPhoto(it.ownerId, it.contentId, token) }
        return photos.size
    }
}
