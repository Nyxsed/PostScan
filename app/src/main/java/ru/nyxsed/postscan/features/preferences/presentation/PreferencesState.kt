package ru.nyxsed.postscan.features.preferences.presentation

import ru.nyxsed.postscan.core.domain.models.VkAccount

data class PreferencesState(
    val notLoadLikedPosts: Boolean = false,
    val useMihon: Boolean = false,
    val isBackupInProgress: Boolean = false,
    val account: VkAccount? = null,
    /** Записи журнала ошибок, пока он открыт, иначе null */
    val errorLog: List<String>? = null,
)