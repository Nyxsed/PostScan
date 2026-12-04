package ru.nyxsed.postscan.features.posts.presentation

import ru.nyxsed.postscan.core.domain.background.BackgroundTasksState
import ru.nyxsed.postscan.core.domain.models.Group

data class PostsState(
    val postCounts : Map<Long, Int> = emptyMap(),
    val groups : List<Group> = emptyList(),
    // null, пока сортировка не прочитана из настроек
    val sortOption: SortOption? = null,
    val settingUseMihon: Boolean = false,
    val settingAutoDeleteViewed: Boolean = false,
    val showedTutorial: Boolean = false,
    val isRefreshing: Boolean = false,
    val tasks: BackgroundTasksState = BackgroundTasksState(),
    // посты (ownerId to postId), фото которых сейчас сохраняются
    val savingPosts: Set<Pair<Long, Long>> = emptySet(),
)
