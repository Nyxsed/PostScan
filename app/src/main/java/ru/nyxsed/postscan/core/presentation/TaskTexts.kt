package ru.nyxsed.postscan.core.presentation

import android.content.Context
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.core.domain.background.TaskOutcome
import ru.nyxsed.postscan.core.domain.background.TaskProgress
import ru.nyxsed.postscan.core.domain.background.TaskResult
import ru.nyxsed.postscan.core.domain.background.TaskType

// Тексты фоновых задач, общие для уведомления и карточки в приложении

fun Context.taskTitle(type: TaskType): String = getString(
    when (type) {
        TaskType.UPDATE_ALL -> R.string.task_update_all
        TaskType.LOAD_PERIOD -> R.string.task_load_period
        TaskType.CLEAN_LIKED -> R.string.liked_cleanup_running
    }
)

/** Номер группы и, для проверки лайков, сколько постов удалено */
fun Context.taskDetails(progress: TaskProgress): String {
    val counter = getString(R.string.task_group_counter, progress.groupNumber, progress.groupCount)
    if (progress.type != TaskType.CLEAN_LIKED) return counter
    return "$counter · ${getString(R.string.liked_cleanup_deleted, progress.deleted)}"
}

fun Context.taskResultTitle(result: TaskResult): String {
    val isCleanup = result.type == TaskType.CLEAN_LIKED
    return when (result.outcome) {
        TaskOutcome.COMPLETED ->
            getString(if (isCleanup) R.string.liked_cleanup_completed else R.string.loading_completed)

        TaskOutcome.CANCELLED ->
            getString(if (isCleanup) R.string.liked_cleanup_cancelled else R.string.loading_cancelled)

        TaskOutcome.LIMIT -> getString(R.string.liked_cleanup_limit)
        TaskOutcome.AUTH -> getString(R.string.task_auth_required)
        TaskOutcome.FAILED -> getString(R.string.task_failed, result.message)
    }
}

fun Context.taskDetails(result: TaskResult): String = buildList {
    if (result.type == TaskType.CLEAN_LIKED) {
        add(getString(R.string.liked_cleanup_deleted, result.deleted))
        if (result.unchecked > 0) add(getString(R.string.liked_cleanup_unchecked, result.unchecked))
    } else if (result.outcome == TaskOutcome.COMPLETED) {
        add(getString(R.string.task_groups_processed, result.groupCount))
    }
    if (result.outcome == TaskOutcome.LIMIT) {
        if (result.postponed > 0) add(getString(R.string.liked_cleanup_postponed, result.postponed))
        add(getString(R.string.task_vk_error, result.message))
        if (result.type == TaskType.CLEAN_LIKED) add(getString(R.string.liked_cleanup_resume))
    }
    if (result.failedGroups > 0) {
        add("${getString(R.string.groups_load_failed_task)}: ${result.failedGroups}. ${result.message}".trim())
    }
}.joinToString("\n")
