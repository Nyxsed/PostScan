package ru.nyxsed.postscan.core.domain.usecase

import ru.nyxsed.postscan.core.domain.repository.VkRepository

class GetVkAccountUseCase(private val vkRepository: VkRepository) {
    operator fun invoke() = vkRepository.getAccount()
}
