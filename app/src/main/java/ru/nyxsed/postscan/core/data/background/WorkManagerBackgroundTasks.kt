package ru.nyxsed.postscan.core.data.background

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.await
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.nyxsed.postscan.core.data.background.TaskWorker.Companion.toData
import ru.nyxsed.postscan.core.data.background.TaskWorker.Companion.toProgress
import ru.nyxsed.postscan.core.domain.background.BackgroundTask
import ru.nyxsed.postscan.core.domain.background.BackgroundTasks
import ru.nyxsed.postscan.core.domain.background.BackgroundTasksState
import ru.nyxsed.postscan.core.domain.background.TaskOutcome
import ru.nyxsed.postscan.core.domain.background.TaskResult
import ru.nyxsed.postscan.core.domain.background.TaskType

/** Очередь задач - одна уникальная цепочка WorkManager, поэтому переживает закрытие приложения */
class WorkManagerBackgroundTasks(
    private val context: Context,
    private val store: TaskStore,
    private val notifications: TaskNotifications,
) : BackgroundTasks {

    private companion object {
        const val QUEUE = "background_tasks"

        // по тегам видно, что за задача: входные данные задачи прочитать нельзя
        const val KEY_TAG = "key:"
    }

    private val workManager get() = WorkManager.getInstance(context)

    private val mutex = Mutex()

    private val workInfos: Flow<List<WorkInfo>>
        get() = workManager.getWorkInfosForUniqueWorkFlow(QUEUE)

    override val state: Flow<BackgroundTasksState>
        get() = combine(workInfos, store.result) { infos, result ->
            val unfinished = infos.filter { !it.state.isFinished }
            val running = unfinished.firstOrNull { it.state == WorkInfo.State.RUNNING }
            // ENQUEUED - задача ждёт сеть или повтора, BLOCKED - своей очереди
            val waiting = unfinished.firstOrNull { it.state == WorkInfo.State.ENQUEUED }
            BackgroundTasksState(
                isActive = unfinished.isNotEmpty(),
                progress = running?.progress?.toProgress(),
                waitingType = (running ?: waiting ?: unfinished.firstOrNull())?.taskType(),
                pendingKeys = unfinished.mapNotNull { it.taskKey() }.toSet(),
                result = result,
            )
        }.distinctUntilChanged()

    override suspend fun enqueue(task: BackgroundTask) = mutex.withLock {
        val unfinished = workInfos.first().filter { !it.state.isFinished }
        if (unfinished.any { it.taskKey() == task.key }) return@withLock

        store.clearResult()
        notifications.hideResult()
        val request = OneTimeWorkRequestBuilder<TaskWorker>()
            .setInputData(task.toData())
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .addTag(KEY_TAG + task.key)
            .build()
        // пустая цепочка заменяется, чтобы в ней не копились завершённые задачи
        val policy = if (unfinished.isEmpty()) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.APPEND_OR_REPLACE
        workManager.enqueueUniqueWork(QUEUE, policy, request).await()
    }

    override suspend fun cancel() = mutex.withLock {
        val infos = workInfos.first()
        val unfinished = infos.filter { !it.state.isFinished }
        if (unfinished.isEmpty()) return@withLock

        val current = unfinished.firstOrNull { it.state != WorkInfo.State.BLOCKED } ?: unfinished.first()
        val checkpoint = store.readCheckpoint(current.id.toString())
        workManager.cancelUniqueWork(QUEUE).await()
        store.clearCheckpoints()

        val type = current.taskType() ?: return@withLock
        val result = TaskResult(
            type = type,
            outcome = TaskOutcome.CANCELLED,
            failedGroups = checkpoint.failedGroups,
            deleted = checkpoint.deleted,
            unchecked = checkpoint.unchecked,
        )
        store.saveResult(result)
        notifications.showResult(result)
    }

    override fun dismissResult() {
        store.clearResult()
        notifications.hideResult()
    }

    private fun WorkInfo.taskKey(): String? =
        tags.firstOrNull { it.startsWith(KEY_TAG) }?.removePrefix(KEY_TAG)

    private fun WorkInfo.taskType(): TaskType? =
        taskKey()?.substringBefore(':')?.let { TaskType.valueOf(it) }
}
