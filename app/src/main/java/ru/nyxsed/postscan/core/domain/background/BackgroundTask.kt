package ru.nyxsed.postscan.core.domain.background

enum class TaskType {
    /** Новые посты всех групп */
    UPDATE_ALL,

    /** Посты за период */
    LOAD_PERIOD,
}

/** null для типа, удалённого в новой версии: такая задача просто завершится без работы */
fun taskTypeOrNull(name: String): TaskType? = runCatching { TaskType.valueOf(name) }.getOrNull()

/**
 * Долгая операция, которая выполняется в фоне
 *
 * @param groupId id группы, 0 - все группы
 */
data class BackgroundTask(
    val type: TaskType,
    val groupId: Long = ALL_GROUPS,
    val startDate: Long = 0,
    val endDate: Long = 0,
) {
    /** Задачи с одинаковым ключом не ставятся в очередь повторно */
    val key: String get() = "${type.name}:$groupId:$startDate:$endDate"

    companion object {
        const val ALL_GROUPS = 0L
    }
}

data class TaskProgress(
    val type: TaskType,
    val groupName: String = "",
    /** Номер обрабатываемой группы, начиная с 1 */
    val groupNumber: Int = 0,
    val groupCount: Int = 0,
    /** Общий прогресс задачи */
    val percent: Int = 0,
)

enum class TaskOutcome {
    COMPLETED,
    CANCELLED,

    /** VK ограничил запросы */
    LIMIT,

    /** Нужно заново войти в VK */
    AUTH,
    FAILED,
}

/**
 * Итог последней завершённой задачи
 *
 * @param failedGroups сколько групп загрузить не удалось
 */
data class TaskResult(
    val type: TaskType,
    val outcome: TaskOutcome,
    val groupCount: Int = 0,
    val failedGroups: Int = 0,
    val message: String = "",
)
