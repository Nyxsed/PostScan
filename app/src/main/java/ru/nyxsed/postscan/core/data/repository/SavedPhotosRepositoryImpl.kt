package ru.nyxsed.postscan.core.data.repository

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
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
import ru.nyxsed.postscan.core.domain.models.SavedPhotosExportResult
import ru.nyxsed.postscan.core.domain.models.SavePhotoResult
import ru.nyxsed.postscan.core.domain.models.isSavablePhoto
import ru.nyxsed.postscan.core.domain.repository.SavedPhotosRepository
import java.io.File
import java.io.IOException

class SavedPhotosRepositoryImpl(
    private val context: Context,
    private val dbDao: DbDao,
) : SavedPhotosRepository {

    private companion object {
        const val MIME_TYPE = "application/json"
    }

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

    override suspend fun exportAndClear(fileName: String): SavedPhotosExportResult =
        // уход с экрана не должен оставить недописанный файл
        withContext(NonCancellable + Dispatchers.IO) {
            val photos = getAll()
            if (photos.isEmpty()) return@withContext SavedPhotosExportResult(count = 0, fileName = "")

            val json = SavedPhotosJson.encode(photos, exportedAt = System.currentTimeMillis())
            val savedFileName = writeToDownloads(fileName, json)
            // очищаем только после успешной записи файла
            dbDao.deleteAllSavedPhotos()
            SavedPhotosExportResult(count = photos.size, fileName = savedFileName)
        }

    private fun writeToDownloads(fileName: String, json: String): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            writeViaMediaStore(fileName, json)
        } else {
            writeToPublicDownloads(fileName, json)
            fileName
        }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun writeViaMediaStore(fileName: String, json: String): String {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, MIME_TYPE)
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("Cannot create $fileName in Downloads")
        try {
            resolver.openOutputStream(uri, "w")?.use { output ->
                output.write(json.toByteArray(Charsets.UTF_8))
            } ?: throw IOException("Cannot open $uri for writing")

            val ready = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            resolver.update(uri, ready, null, null)
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }

        // провайдер мог изменить имя, если такое уже было
        return runCatching {
            resolver.query(
                uri,
                arrayOf(MediaStore.MediaColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull() ?: fileName
    }

    @Suppress("DEPRECATION")
    private fun writeToPublicDownloads(fileName: String, json: String) {
        if (Environment.getExternalStorageState() != Environment.MEDIA_MOUNTED) {
            throw IOException("External storage is not mounted")
        }
        val directory = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!directory.exists() && !directory.mkdirs()) {
            throw IOException("Cannot create Downloads directory")
        }
        File(directory, fileName).writeText(json, Charsets.UTF_8)
    }
}
