package ru.nyxsed.postscan.features.preferences.domain.usecase

import android.net.Uri
import ru.nyxsed.postscan.core.domain.models.BackupResult
import ru.nyxsed.postscan.core.domain.repository.BackupRepository

class ImportDbUseCase(private val repo: BackupRepository) {
    suspend operator fun invoke(uri: Uri): BackupResult = repo.importDatabase(uri)
}