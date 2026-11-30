package ru.nyxsed.postscan.core.domain.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet

/** Где ошибки переживают закрытие приложения */
interface GroupLoadErrorStorage {
    fun read(): Map<Long, String>
    fun write(errors: Map<Long, String>)
}

/**
 * Ошибки последней загрузки по группам: id группы - текст ошибки.
 * Снимаются после успешной загрузки группы. Сохраняются в [storage], потому что фоновая
 * загрузка может закончиться и процесс закрыться раньше, чем пользователь откроет приложение
 */
class GroupLoadErrors(private val storage: GroupLoadErrorStorage? = null) {
    private val _errors = MutableStateFlow(storage?.read().orEmpty())
    val errors: StateFlow<Map<Long, String>> = _errors.asStateFlow()

    fun set(groupId: Long, message: String) = change { it + (groupId to message) }

    fun clear(groupId: Long) = change { it - groupId }

    fun clearAll() = change { emptyMap() }

    @Synchronized
    private fun change(transform: (Map<Long, String>) -> Map<Long, String>) {
        val previous = _errors.value
        val updated = _errors.updateAndGet(transform)
        if (updated != previous) storage?.write(updated)
    }
}
