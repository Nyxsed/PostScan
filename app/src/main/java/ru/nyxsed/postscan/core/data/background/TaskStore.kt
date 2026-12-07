package ru.nyxsed.postscan.core.data.background

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import ru.nyxsed.postscan.core.domain.background.TaskCheckpoint
import ru.nyxsed.postscan.core.domain.background.TaskOutcome
import ru.nyxsed.postscan.core.domain.background.TaskResult
import ru.nyxsed.postscan.core.domain.background.TaskType
import ru.nyxsed.postscan.core.domain.util.GroupLoadErrorStorage

/**
 * Состояние фоновых задач на диске: отметки о сделанном, итог последней задачи и ошибки групп.
 * Это служебные данные, поэтому они не входят в базу и её резервные копии
 */
class TaskStore(context: Context) : GroupLoadErrorStorage {

    private val checkpoints = context.getSharedPreferences("task_checkpoints", Context.MODE_PRIVATE)
    private val results = context.getSharedPreferences("task_result", Context.MODE_PRIVATE)
    private val errors = context.getSharedPreferences("group_load_errors", Context.MODE_PRIVATE)

    private val _result = MutableStateFlow(readResult())
    val result: StateFlow<TaskResult?> = _result.asStateFlow()

    fun readCheckpoint(workId: String) = TaskCheckpoint(
        doneGroupIds = checkpoints.getStringSet("$workId/done", null).orEmpty().map { it.toLong() }.toSet(),
        failedGroups = checkpoints.getInt("$workId/failed", 0),
        deleted = checkpoints.getInt("$workId/deleted", 0),
        unchecked = checkpoints.getInt("$workId/unchecked", 0),
        networkFailures = checkpoints.getInt("$workId/network", 0),
        postponed = checkpoints.getInt("$workId/postponed", 0),
        limitMessage = checkpoints.getString("$workId/limit", null).orEmpty(),
        failedGroupIds = checkpoints.getStringSet("$workId/failedIds", null).orEmpty().map { it.toLong() }.toSet(),
    )

    fun writeCheckpoint(workId: String, checkpoint: TaskCheckpoint) = checkpoints.edit {
        putStringSet("$workId/done", checkpoint.doneGroupIds.map { it.toString() }.toSet())
        putInt("$workId/failed", checkpoint.failedGroups)
        putInt("$workId/deleted", checkpoint.deleted)
        putInt("$workId/unchecked", checkpoint.unchecked)
        putInt("$workId/network", checkpoint.networkFailures)
        putInt("$workId/postponed", checkpoint.postponed)
        putString("$workId/limit", checkpoint.limitMessage)
        putStringSet("$workId/failedIds", checkpoint.failedGroupIds.map { it.toString() }.toSet())
    }

    fun removeCheckpoint(workId: String) = checkpoints.edit {
        checkpoints.all.keys.filter { it.startsWith("$workId/") }.forEach { remove(it) }
    }

    fun clearCheckpoints() = checkpoints.edit { clear() }

    fun saveResult(result: TaskResult) {
        results.edit {
            putString("type", result.type.name)
            putString("outcome", result.outcome.name)
            putInt("groups", result.groupCount)
            putInt("failed", result.failedGroups)
            putInt("deleted", result.deleted)
            putInt("unchecked", result.unchecked)
            putString("message", result.message)
            putInt("postponed", result.postponed)
        }
        _result.value = result
    }

    fun clearResult() {
        results.edit { clear() }
        _result.value = null
    }

    private fun readResult(): TaskResult? {
        val type = results.getString("type", null) ?: return null
        val outcome = results.getString("outcome", null) ?: return null
        return TaskResult(
            type = TaskType.valueOf(type),
            outcome = TaskOutcome.valueOf(outcome),
            groupCount = results.getInt("groups", 0),
            failedGroups = results.getInt("failed", 0),
            deleted = results.getInt("deleted", 0),
            unchecked = results.getInt("unchecked", 0),
            message = results.getString("message", null).orEmpty(),
            postponed = results.getInt("postponed", 0),
        )
    }

    override fun read(): Map<Long, String> =
        errors.all.mapNotNull { (key, value) -> (value as? String)?.let { key.toLong() to it } }.toMap()

    override fun write(errors: Map<Long, String>) = this.errors.edit {
        clear()
        errors.forEach { (groupId, message) -> putString(groupId.toString(), message) }
    }
}
