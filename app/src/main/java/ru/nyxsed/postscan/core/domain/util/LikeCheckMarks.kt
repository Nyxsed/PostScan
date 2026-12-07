package ru.nyxsed.postscan.core.domain.util

/**
 * Отметки о постах и вложениях без лайков, уже проверенных незавершённой проверкой.
 * По ним следующий запуск продолжает с места остановки
 */
interface LikeCheckMarks {
    fun read(groupId: Long): Set<String>

    fun add(groupId: Long, marks: Collection<String>)

    fun clear(groupId: Long)
}
