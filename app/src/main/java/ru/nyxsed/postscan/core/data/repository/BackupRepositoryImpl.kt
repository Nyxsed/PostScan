package ru.nyxsed.postscan.core.data.repository

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.net.Uri
import android.util.Log
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import ru.nyxsed.postscan.core.data.database.AppDatabase
import ru.nyxsed.postscan.core.data.database.DbDao
import ru.nyxsed.postscan.core.data.database.MIGRATION_1_2
import ru.nyxsed.postscan.core.data.database.MIGRATION_2_3
import ru.nyxsed.postscan.core.data.database.MIGRATION_3_4
import ru.nyxsed.postscan.core.data.database.MIGRATION_4_6
import ru.nyxsed.postscan.core.data.database.MIGRATION_5_6
import ru.nyxsed.postscan.core.domain.models.BackupResult
import ru.nyxsed.postscan.core.domain.repository.BackupRepository
import java.io.File
import java.io.IOException

/**
 * Резервное копирование базы в файл SQLite.
 *
 * Файлы открытой базы напрямую не копируются и не подменяются: данные переносятся
 * через отдельную временную базу, поэтому в копию попадают и изменения из WAL,
 * а после импорта подписчики Room обновляются без перезапуска приложения.
 */
class BackupRepositoryImpl(
    private val context: Context,
    private val database: AppDatabase,
) : BackupRepository {

    private companion object {
        const val TAG = "Backup"
        const val EXPORT_DB_NAME = "backup_export.db"
        const val IMPORT_DB_NAME = "backup_import.db"
        const val CHUNK_SIZE = 500
        const val SQLITE_HEADER = "SQLite format 3\u0000"
        val REQUIRED_TABLES = setOf("room_master_table", "posts", "groups")
    }

    private class InvalidBackupException(message: String, cause: Throwable? = null) : Exception(message, cause)

    private val mutex = Mutex()

    override suspend fun exportDatabase(uri: Uri): BackupResult =
        runBackup(EXPORT_DB_NAME) { snapshotFile ->
            val snapshot = openTemporaryDatabase(EXPORT_DB_NAME)
            try {
                // транзакция гарантирует согласованный снимок, даже если идёт загрузка постов
                database.withTransaction {
                    copyData(from = database.DbDao(), to = snapshot.DbDao())
                }
            } finally {
                // после закрытия все данные находятся в одном файле
                snapshot.close()
            }

            // "wt" обрезает существующий файл, иначе от более длинного старого останется хвост
            val output = context.contentResolver.openOutputStream(uri, "wt")
                ?: throw IOException("Cannot open $uri for writing")
            output.use { snapshotFile.inputStream().use { input -> input.copyTo(it) } }
        }

    override suspend fun importDatabase(uri: Uri): BackupResult =
        runBackup(IMPORT_DB_NAME) { importFile ->
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IOException("Cannot open $uri for reading")
            input.use { importFile.outputStream().use { output -> it.copyTo(output) } }

            validateBackup(importFile)

            val source = openTemporaryDatabase(IMPORT_DB_NAME)
            try {
                // при открытии Room мигрирует старую копию и сверяет схему файла
                try {
                    source.openHelper.writableDatabase
                } catch (e: Exception) {
                    throw InvalidBackupException("Schema mismatch", e)
                }

                // при любой ошибке транзакция откатывается и текущие данные сохраняются
                database.withTransaction {
                    database.DbDao().deleteAllPosts()
                    database.DbDao().deleteAllGroups()
                    database.DbDao().deleteAllSavedPhotos()
                    copyData(from = source.DbDao(), to = database.DbDao())
                }
            } finally {
                source.close()
            }
        }

    private suspend fun runBackup(temporaryDbName: String, block: suspend (File) -> Unit): BackupResult =
        // уход с экрана не должен прерывать операцию на середине
        withContext(NonCancellable + Dispatchers.IO) {
            mutex.withLock {
                val temporaryFile = context.getDatabasePath(temporaryDbName)
                try {
                    context.deleteDatabase(temporaryDbName)
                    temporaryFile.parentFile?.mkdirs()
                    block(temporaryFile)
                    BackupResult.SUCCESS
                } catch (e: CancellationException) {
                    throw e
                } catch (e: InvalidBackupException) {
                    Log.w(TAG, "Invalid backup file", e)
                    BackupResult.INVALID_FILE
                } catch (e: Exception) {
                    Log.e(TAG, "Backup operation failed", e)
                    BackupResult.FAILURE
                } finally {
                    context.deleteDatabase(temporaryDbName)
                }
            }
        }

    // без fallbackToDestructiveMigration: неподходящий файл не должен молча очищаться
    private fun openTemporaryDatabase(name: String): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, name)
            .setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_6, MIGRATION_5_6)
            .build()

    // проверки до открытия через Room: пустую или чужую базу он бы принял за новую
    private fun validateBackup(file: File) {
        val header = ByteArray(SQLITE_HEADER.length)
        val headerLength = file.inputStream().use { it.read(header) }
        if (headerLength != header.size || String(header, Charsets.US_ASCII) != SQLITE_HEADER) {
            throw InvalidBackupException("Not a SQLite file")
        }

        val currentVersion = database.openHelper.readableDatabase.version
        try {
            // на запись, потому что старые копии сделаны в режиме WAL
            SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
                if (db.version !in 1..currentVersion) {
                    throw InvalidBackupException("Unsupported version ${db.version}")
                }

                val tables = db.rawQuery("SELECT name FROM sqlite_master WHERE type = 'table'", null).use { cursor ->
                    buildSet { while (cursor.moveToNext()) add(cursor.getString(0)) }
                }
                if (!tables.containsAll(REQUIRED_TABLES)) {
                    throw InvalidBackupException("Required tables are missing")
                }

                val isIntact = db.rawQuery("PRAGMA quick_check", null).use { cursor ->
                    cursor.moveToFirst() && cursor.getString(0) == "ok"
                }
                if (!isIntact) throw InvalidBackupException("Integrity check failed")
            }
        } catch (e: SQLiteException) {
            throw InvalidBackupException("Cannot read database", e)
        }
    }

    private suspend fun copyData(from: DbDao, to: DbDao) {
        to.insertGroups(from.getGroupsSnapshot())
        to.insertSavedPhotos(from.getSavedPhotosSnapshot())

        // посты переносятся порциями, чтобы не держать всю таблицу в памяти
        var lastOwnerId = Long.MIN_VALUE
        var lastPostId = Long.MIN_VALUE
        while (true) {
            val posts = from.getPostsAfter(lastOwnerId, lastPostId, CHUNK_SIZE)
            if (posts.isEmpty()) break
            to.insertPosts(posts)
            lastOwnerId = posts.last().ownerId
            lastPostId = posts.last().postId
        }
    }
}
