package ru.nyxsed.postscan.core.data.background

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import ru.nyxsed.postscan.core.domain.background.TaskCheckpoint
import ru.nyxsed.postscan.core.domain.background.TaskOutcome
import ru.nyxsed.postscan.core.domain.background.TaskResult
import ru.nyxsed.postscan.core.domain.background.taskTypeOrNull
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
        networkFailures = checkpoints.getInt("$workId/network", 0),
    )

    fun writeCheckpoint(workId: String, checkpoint: TaskCheckpoint) = checkpoints.edit {
        putStringSet("$workId/done", checkpoint.doneGroupIds.map { it.toString() }.toSet())
        putInt("$workId/failed", checkpoint.failedGroups)
        putInt("$workId/network", checkpoint.networkFailures)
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
            putString("message", result.message)
        }
        _result.value = result
    }

    fun clearResult() {
        results.edit { clear() }
        _result.value = null
    }

    private fun readResult(): TaskResult? {
        // сохранённый итог старой версии мог относиться к удалённому типу задачи
        val type = results.getString("type", null)?.let(::taskTypeOrNull) ?: return null
        val outcome = results.getString("outcome", null)
            ?.let { runCatching { TaskOutcome.valueOf(it) }.getOrNull() }
            ?: return null
        return TaskResult(
            type = type,
            outcome = outcome,
            groupCount = results.getInt("groups", 0),
            failedGroups = results.getInt("failed", 0),
            message = results.getString("message", null).orEmpty(),
        )
    }

    override fun read(): Map<Long, String> =
        errors.all.mapNotNull { (key, value) -> (value as? String)?.let { key.toLong() to it } }.toMap()

    override fun write(errors: Map<Long, String>) = this.errors.edit {
        clear()
        errors.forEach { (groupId, message) -> putString(groupId.toString(), message) }
    }
}
