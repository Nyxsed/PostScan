package ru.nyxsed.postscan.core.domain.repository

import android.net.Uri
import ru.nyxsed.postscan.core.domain.models.BackupResult

interface BackupRepository {
    suspend fun exportDatabase(uri: Uri): BackupResult

    // заменяет все посты и группы содержимым файла; при ошибке данные не меняются
    suspend fun importDatabase(uri: Uri): BackupResult
}
