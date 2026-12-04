package ru.nyxsed.postscan.core.domain.repository

import android.net.Uri
import kotlinx.coroutines.flow.Flow
import ru.nyxsed.postscan.core.domain.models.Content
import ru.nyxsed.postscan.core.domain.models.SavedPhoto
import ru.nyxsed.postscan.core.domain.models.SavePhotoResult

interface SavedPhotosRepository {
    fun getCount(): Flow<Int>

    /** Добавляет картинку; повторное сохранение не создаёт дубль */
    suspend fun save(content: Content): SavePhotoResult

    suspend fun getAll(): List<SavedPhoto>

    /** @return сколько записей удалено */
    suspend fun clear(): Int

    /** Записывает все сохранённые картинки в JSON по адресу [uri]. @return сколько записей выгружено */
    suspend fun export(uri: Uri): Int
}
