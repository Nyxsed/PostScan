package ru.nyxsed.postscan.core.domain.background

import kotlinx.coroutines.flow.Flow

/**
 * @param isActive есть выполняющаяся или ждущая задача
 * @param progress ход выполняющейся задачи, null - задача ждёт сеть или повтора
 * @param waitingType тип ждущей задачи
 * @param pendingKeys ключи всех незавершённых задач
 * @param result итог, который пользователь ещё не закрыл
 */
data class BackgroundTasksState(
    val isActive: Boolean = false,
    val progress: TaskProgress? = null,
    val waitingType: TaskType? = null,
    val pendingKeys: Set<String> = emptySet(),
    val result: TaskResult? = null,
) {
    fun isPending(type: TaskType): Boolean = pendingKeys.any { it.startsWith("${type.name}:") }
}

/** Очередь долгих операций. Они выполняются по одной и не зависят от экранов и сворачивания приложения */
interface BackgroundTasks {
    val state: Flow<BackgroundTasksState>

    suspend fun enqueue(task: BackgroundTask)

    /** Останавливает выполняющуюся задачу и убирает все ждущие */
    suspend fun cancel()

    fun dismissResult()
}
