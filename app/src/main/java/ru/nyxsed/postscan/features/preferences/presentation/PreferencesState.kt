package ru.nyxsed.postscan.features.preferences.presentation

import ru.nyxsed.postscan.core.domain.models.VkAccount

data class PreferencesState(
    val notLoadLikedPosts: Boolean = false,
    val useMihon: Boolean = false,
    val autoDeleteViewed: Boolean = false,
    val isBackupInProgress: Boolean = false,
    val account: VkAccount? = null,
)