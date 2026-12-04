package ru.nyxsed.postscan.core.presentation

import kotlinx.coroutines.CancellationException
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.core.domain.models.Content
import ru.nyxsed.postscan.core.domain.models.VkApiException
import ru.nyxsed.postscan.core.domain.repository.PhotoTokenStore
import ru.nyxsed.postscan.core.domain.usecase.GetResourceUseCase
import ru.nyxsed.postscan.core.domain.usecase.SavePhotosUseCase

// токен недействителен: истёк или отозван
private const val AUTH_FAILED_CODE = 5

// у токена нет права на этот метод
private const val NO_PERMISSION_CODE = 7

/**
 * Сохраняет фото и возвращает сообщение о результате
 */
suspend fun savePhotosWithMessage(
    contents: List<Content>,
    savePhotosUseCase: SavePhotosUseCase,
    photoTokenStore: PhotoTokenStore,
    getResourceUseCase: GetResourceUseCase,
): String {
    val token = photoTokenStore.get()
    if (token == null) {
        return getResourceUseCase(R.string.photos_save_failed).format(getResourceUseCase(R.string.task_auth_required))
    }
    return try {
        getResourceUseCase(R.string.photos_saved).format(savePhotosUseCase(contents))
    } catch (e: CancellationException) {
        throw e
    } catch (e: VkApiException) {
        if (e.code == AUTH_FAILED_CODE) {
            photoTokenStore.clear()
            getResourceUseCase(R.string.photos_save_failed).format(getResourceUseCase(R.string.task_auth_required))
        } else {
            // при следующем нажатии вход предложат заново
            if (e.code == NO_PERMISSION_CODE) photoTokenStore.clear()
            getResourceUseCase(R.string.photos_save_failed).format(e.message)
        }
    } catch (e: Exception) {
        getResourceUseCase(R.string.photos_save_failed).format(e.message)
    }
}
