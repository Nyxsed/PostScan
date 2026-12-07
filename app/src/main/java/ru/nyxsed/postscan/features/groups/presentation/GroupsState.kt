package ru.nyxsed.postscan.features.groups.presentation

import ru.nyxsed.postscan.core.domain.background.BackgroundTasksState
import ru.nyxsed.postscan.core.domain.models.Group
import ru.nyxsed.postscan.core.util.filterByQuery

data class GroupsState(
    val groups: List<Group> = emptyList(),
    val showTutorial: Boolean = false,
    val groupToDelete: Group? = null,
    val showAddDialog: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val showDeleteAllDialog: Boolean = false,
    val showDownloadDialog: Boolean = false,
    val showDeleteAllGroupsDialog: Boolean = false,
    val showBulkDialog: Boolean = false,
    // удаление постов с лайками доступно, только если такие посты не загружаются
    val canDeleteLiked: Boolean = false,
    val showLikedCleanupDialog: Boolean = false,
    val tasks: BackgroundTasksState = BackgroundTasksState(),
    val loadErrors: Map<Long, String> = emptyMap(),
    // сколько постов каждой группы сейчас сохранено; нет записи - ни одного
    val postCounts: Map<Long, Int> = emptyMap(),
    val filterQuery: String = "",
) {
    val visibleGroups: List<Group>
        get() = groups.filterByQuery(filterQuery)
}
