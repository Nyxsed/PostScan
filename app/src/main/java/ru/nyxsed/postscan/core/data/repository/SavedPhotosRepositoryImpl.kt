package ru.nyxsed.postscan.core.data.repository

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import ru.nyxsed.postscan.core.data.database.DbDao
import ru.nyxsed.postscan.core.data.mapper.SavedPhotoMapper.toDomain
import ru.nyxsed.postscan.core.data.mapper.SavedPhotoMapper.toEntity
import ru.nyxsed.postscan.core.data.mapper.SavedPhotosJson
import ru.nyxsed.postscan.core.domain.models.Content
import ru.nyxsed.postscan.core.domain.models.SavedPhoto
import ru.nyxsed.postscan.core.domain.models.SavePhotoResult
import ru.nyxsed.postscan.core.domain.models.isSavablePhoto
import ru.nyxsed.postscan.core.domain.repository.SavedPhotosRepository
import java.io.IOException

class SavedPhotosRepositoryImpl(
    private val context: Context,
    private val dbDao: DbDao,
) : SavedPhotosRepository {

    override fun getCount(): Flow<Int> = dbDao.getSavedPhotosCount()

    override suspend fun save(content: Content): SavePhotoResult {
        if (!content.isSavablePhoto) return SavePhotoResult.NOT_SAVABLE
        // -1 означает конфликт с существующей записью
        val rowId = dbDao.insertSavedPhoto(content.toEntity(savedAt = System.currentTimeMillis()))
        return if (rowId == -1L) SavePhotoResult.ALREADY_SAVED else SavePhotoResult.SAVED
    }

    override suspend fun getAll(): List<SavedPhoto> =
        dbDao.getSavedPhotosSnapshot().map { it.toDomain() }

    override suspend fun clear(): Int = dbDao.deleteAllSavedPhotos()

    override suspend fun export(uri: Uri): Int =
        // уход с экрана не должен оставить недописанный файл
        withContext(NonCancellable + Dispatchers.IO) {
            val photos = getAll()
            val json = SavedPhotosJson.encode(photos, exportedAt = System.currentTimeMillis())
            val output = context.contentResolver.openOutputStream(uri, "wt")
                ?: throw IOException("Cannot open $uri for writing")
            output.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            photos.size
        }
}
