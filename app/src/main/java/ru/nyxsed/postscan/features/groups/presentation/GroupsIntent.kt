package ru.nyxsed.postscan.features.groups.presentation

import ru.nyxsed.postscan.core.domain.models.Group
import ru.nyxsed.postscan.core.domain.models.PickGroupMode

sealed class GroupsIntent {
    object DeleteGroupWithPosts : GroupsIntent()
    object DeleteAllPosts: GroupsIntent()
    object GroupsTutorialCompleted : GroupsIntent()
    object ToggleAddDialog : GroupsIntent()
    object ToggleDownloadDialog : GroupsIntent()
    object ToggleDeleteAllDialog : GroupsIntent()
    object ToggleDeleteAllGroupsDialog : GroupsIntent()
    object ToggleBulkDialog : GroupsIntent()
    object ToggleLikedCleanupDialog : GroupsIntent()
    object DeleteLikedPosts : GroupsIntent()
    object CancelTasks : GroupsIntent()
    object DismissTaskResult : GroupsIntent()
    object DeleteAllGroups : GroupsIntent()
    data class ChangeFilterQuery(val query: String) : GroupsIntent()
    data class SetAllLastFetchDate(val date: String) : GroupsIntent()
    data class ToggleDeleteDialog(val group: Group?) : GroupsIntent()
    data class NavigateToChangeGroupScreen(val group: Group) : GroupsIntent()
    data class NavigateToPickScreen(val dest: PickGroupMode): GroupsIntent()
    data class LoadPosts(val startDate: String, val endDate: String): GroupsIntent()
}