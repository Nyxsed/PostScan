package ru.nyxsed.postscan.core.data.background

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.CancellationException
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import ru.nyxsed.postscan.core.domain.background.BackgroundTask
import ru.nyxsed.postscan.core.domain.background.BackgroundTaskRunner
import ru.nyxsed.postscan.core.domain.background.RunOutcome
import ru.nyxsed.postscan.core.domain.background.TaskOutcome
import ru.nyxsed.postscan.core.domain.background.TaskProgress
import ru.nyxsed.postscan.core.domain.background.TaskResult
import ru.nyxsed.postscan.core.domain.background.TaskType
import ru.nyxsed.postscan.core.domain.background.taskTypeOrNull
import ru.nyxsed.postscan.core.domain.util.ErrorLog

/**
 * Выполняет фоновую задачу с уведомлением о ходе работы.
 *
 * Всегда завершается успехом или повтором: неудача отменила бы все задачи, ждущие после этой
 */
class TaskWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params), KoinComponent {

    private val runner: BackgroundTaskRunner by inject()
    private val store: TaskStore by inject()
    private val notifications: TaskNotifications by inject()
    private val errorLog: ErrorLog by inject()

    private var notifiedGroup = 0
    private var notifiedAt = 0L

    override suspend fun doWork(): Result {
        val task = inputData.toTask() ?: return Result.success()
        val workId = id.toString()
        val isForeground = startForeground(task)
        notifications.hideResult()

        return try {
            val outcome = runner.run(
                task = task,
                checkpoint = store.readCheckpoint(workId),
                saveCheckpoint = { store.writeCheckpoint(workId, it) },
                onProgress = { progress ->
                    setProgressAsync(progress.toData())
                    updateNotification(progress, isForeground)
                },
            )
            when (outcome) {
                RunOutcome.Retry -> Result.retry()
                is RunOutcome.Finished -> finish(outcome.result, workId)
            }
        } catch (e: CancellationException) {
            // отмену оформляет тот, кто отменил, а остановленная системой задача продолжится позже
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Фоновая задача остановлена", e)
            errorLog.add("${task.type} | ${e.javaClass.simpleName}: ${e.message}")
            finish(
                TaskResult(task.type, TaskOutcome.FAILED, message = e.message ?: e.javaClass.simpleName),
                workId,
            )
        } finally {
            // уведомление фонового сервиса система убирает сама
            if (!isForeground) notifications.hideProgress()
        }
    }

    private fun updateNotification(progress: TaskProgress, isForeground: Boolean) {
        val now = SystemClock.elapsedRealtime()
        val isNewGroup = progress.groupNumber != notifiedGroup
        // частые обновления система отбрасывает, но новая группа должна быть видна всегда
        if (!isNewGroup && now - notifiedAt < MIN_NOTIFICATION_INTERVAL_MS) return
        notifiedGroup = progress.groupNumber
        notifiedAt = now

        if (isForeground) {
            // только через WorkManager: он запускает сервис не сразу, и уведомление,
            // отправленное напрямую, затёрлось бы начальным
            setForegroundAsync(foregroundInfo(progress.type, progress))
        } else {
            notifications.showProgress(progress.type, progress)
        }
    }

    private fun finish(result: TaskResult, workId: String): Result {
        store.removeCheckpoint(workId)
        store.saveResult(result)
        notifications.showResult(result)
        return Result.success()
    }

    /**
     * Без этого система остановит долгую задачу примерно через 10 минут.
     *
     * @return false, если запустить фоновый сервис сейчас нельзя. Так бывает при продолжении задачи,
     * пока приложение свёрнуто: тогда задача работает сколько успеет и продолжит с отметки
     */
    private suspend fun startForeground(task: BackgroundTask): Boolean =
        try {
            setForeground(foregroundInfo(task.type, null))
            true
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Не удалось запустить фоновый сервис", e)
            notifications.showProgress(task.type, null)
            false
        }

    private fun foregroundInfo(type: TaskType, progress: TaskProgress?): ForegroundInfo {
        val notification = notifications.progressNotification(type, progress)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                TaskNotifications.PROGRESS_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            ForegroundInfo(TaskNotifications.PROGRESS_ID, notification)
        }
    }

    companion object {
        private const val TAG = "TaskWorker"
        private const val MIN_NOTIFICATION_INTERVAL_MS = 500L

        private const val KEY_TYPE = "type"
        private const val KEY_GROUP_ID = "groupId"
        private const val KEY_START_DATE = "startDate"
        private const val KEY_END_DATE = "endDate"
        private const val KEY_GROUP_NAME = "groupName"
        private const val KEY_GROUP_NUMBER = "groupNumber"
        private const val KEY_GROUP_COUNT = "groupCount"
        private const val KEY_PERCENT = "percent"

        fun BackgroundTask.toData(): Data = workDataOf(
            KEY_TYPE to type.name,
            KEY_GROUP_ID to groupId,
            KEY_START_DATE to startDate,
            KEY_END_DATE to endDate,
        )

        private fun Data.toTask(): BackgroundTask? {
            // задача удалённого типа (например, старой проверки лайков) просто завершится
            val type = getString(KEY_TYPE)?.let(::taskTypeOrNull) ?: return null
            return BackgroundTask(
                type = type,
                groupId = getLong(KEY_GROUP_ID, BackgroundTask.ALL_GROUPS),
                startDate = getLong(KEY_START_DATE, 0),
                endDate = getLong(KEY_END_DATE, 0),
            )
        }

        private fun TaskProgress.toData(): Data = workDataOf(
            KEY_TYPE to type.name,
            KEY_GROUP_NAME to groupName,
            KEY_GROUP_NUMBER to groupNumber,
            KEY_GROUP_COUNT to groupCount,
            KEY_PERCENT to percent,
        )

        /** @return null, если задача ещё не сообщала о ходе работы */
        fun Data.toProgress(): TaskProgress? {
            val type = getString(KEY_TYPE)?.let(::taskTypeOrNull) ?: return null
            return TaskProgress(
                type = type,
                groupName = getString(KEY_GROUP_NAME).orEmpty(),
                groupNumber = getInt(KEY_GROUP_NUMBER, 0),
                groupCount = getInt(KEY_GROUP_COUNT, 0),
                percent = getInt(KEY_PERCENT, 0),
            )
        }
    }
}
