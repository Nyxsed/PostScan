package ru.nyxsed.postscan.features.preferences.presentation

import ru.nyxsed.postscan.core.domain.models.VkAccount

data class PreferencesState(
    val notLoadLikedPosts: Boolean = false,
    val useMihon: Boolean = false,
    val isFileOperationInProgress: Boolean = false,
    val account: VkAccount? = null,
    val savedPhotosCount: Int = 0,
    val showClearSavedPhotosDialog: Boolean = false,
    /** Записи журнала ошибок, пока он открыт, иначе null */
    val errorLog: List<String>? = null,
)
