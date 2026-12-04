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
    }
)

fun Context.taskDetails(progress: TaskProgress): String =
    getString(R.string.task_group_counter, progress.groupNumber, progress.groupCount)

fun Context.taskResultTitle(result: TaskResult): String =
    when (result.outcome) {
        TaskOutcome.COMPLETED -> getString(R.string.loading_completed)
        TaskOutcome.CANCELLED -> getString(R.string.loading_cancelled)
        TaskOutcome.LIMIT -> getString(R.string.task_limit)
        TaskOutcome.AUTH -> getString(R.string.task_auth_required)
        TaskOutcome.FAILED -> getString(R.string.task_failed, result.message)
    }

fun Context.taskDetails(result: TaskResult): String = buildList {
    if (result.outcome == TaskOutcome.COMPLETED) {
        add(getString(R.string.task_groups_processed, result.groupCount))
    }
    if (result.outcome == TaskOutcome.LIMIT) {
        add(getString(R.string.task_vk_error, result.message))
    }
    if (result.failedGroups > 0) {
        add("${getString(R.string.groups_load_failed_task)}: ${result.failedGroups}. ${result.message}".trim())
    }
}.joinToString("\n")
