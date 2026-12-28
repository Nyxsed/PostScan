package ru.nyxsed.postscan.features.pickgroup.domain.usecase

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.retryWhen
import ru.nyxsed.postscan.core.domain.models.Group
import ru.nyxsed.postscan.core.domain.repository.VkRepository
import java.io.IOException

class GetUserGroupsUseCase(private val vkRepository: VkRepository) {
    operator fun invoke(): Flow<List<Group>> = flow {
        // токен запрашивается при сборе: ошибки входа не должны ронять создание экрана
        val token = vkRepository.getAccessToken()
        emit(vkRepository.groupsGet(token))
    }.retryWhen { cause, attempt ->
        // повторяем только сетевые сбои, ответ VK с ошибкой повторится так же
        if (cause is IOException && attempt < MAX_RETRIES) {
            delay(RETRY_DELAY_MS)
            true
        } else {
            false
        }
    }

    private companion object {
        const val MAX_RETRIES = 2
        const val RETRY_DELAY_MS = 1_000L
    }
}
