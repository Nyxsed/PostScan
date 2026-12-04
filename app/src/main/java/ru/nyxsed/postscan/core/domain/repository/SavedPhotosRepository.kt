package ru.nyxsed.postscan.core.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.nyxsed.postscan.core.domain.models.Content
import ru.nyxsed.postscan.core.domain.models.SavedPhoto
import ru.nyxsed.postscan.core.domain.models.SavedPhotosExportResult
import ru.nyxsed.postscan.core.domain.models.SavePhotoResult

interface SavedPhotosRepository {
    fun getCount(): Flow<Int>

    /** Добавляет картинку; повторное сохранение не создаёт дубль */
    suspend fun save(content: Content): SavePhotoResult

    suspend fun getAll(): List<SavedPhoto>

    /** @return сколько записей удалено */
    suspend fun clear(): Int

    /**
     * Пишет все сохранённые картинки в JSON в папку Download и очищает таблицу.
     * Таблица очищается только после успешной записи файла.
     *
     * @return сколько картинок выгружено и итоговое имя файла
     */
    suspend fun exportAndClear(fileName: String): SavedPhotosExportResult
}
