package ru.nyxsed.postscan.features.changegroup.presentation

import ru.nyxsed.postscan.core.domain.background.BackgroundTasksState

data class ChangeGroupState (
    val groupId: Long = 0L,
    val groupName : String = "",
    val screenName: String = "",
    val avatarUrl: String = "",
    val lastFetchDate: String = "",
    val keepViewedPosts: Boolean = false,
    // сколько постов группы сейчас сохранено
    val postCount: Int = 0,
    val showDeleteDialog: Boolean = false,
    val showDownloadDialog: Boolean = false,
    // удаление постов с лайками доступно, только если такие посты не загружаются
    val canDeleteLiked: Boolean = false,
    val showLikedCleanupDialog: Boolean = false,
    val tasks: BackgroundTasksState = BackgroundTasksState(),
)