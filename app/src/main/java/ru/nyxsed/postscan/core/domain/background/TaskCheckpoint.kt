package ru.nyxsed.postscan.core.domain.background

/**
 * Что уже сделано в задаче. По нему задача, остановленная системой, продолжает работу
 *
 * @param networkFailures сколько раз подряд задача прерывалась из-за сети
 * @param failedGroupIds группы с ошибкой: их отметки проверки лайков нужно сохранить
 * @param limitMessage ошибка лимита, из-за которой часть проверок отложена
 */
data class TaskCheckpoint(
    val doneGroupIds: Set<Long> = emptySet(),
    val failedGroups: Int = 0,
    val deleted: Int = 0,
    val unchecked: Int = 0,
    val networkFailures: Int = 0,
    val postponed: Int = 0,
    val limitMessage: String = "",
    val failedGroupIds: Set<Long> = emptySet(),
)
