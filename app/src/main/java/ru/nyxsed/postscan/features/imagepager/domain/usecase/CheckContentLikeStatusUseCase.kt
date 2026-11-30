package ru.nyxsed.postscan.features.imagepager.domain.usecase

import ru.nyxsed.postscan.core.domain.models.Content
import ru.nyxsed.postscan.core.domain.models.toLikeTarget
import ru.nyxsed.postscan.core.domain.repository.VkRepository

class CheckContentLikeStatusUseCase(private val vkRepository: VkRepository) {
    /** @return null, если для такого вложения VK не сообщает о лайках */
    suspend operator fun invoke(content: Content): Boolean? {
        val target = content.toLikeTarget() ?: return null
        return vkRepository.isContentLiked(
            ownerId = target.ownerId,
            itemId = target.itemId,
            type = target.type,
            token = vkRepository.getAccessToken(),
        )
    }
}
