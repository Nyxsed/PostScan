package ru.nyxsed.postscan.core.util

import ru.nyxsed.postscan.core.domain.models.Group

/** Поиск по названию или короткому имени группы без учёта регистра */
fun List<Group>.filterByQuery(query: String): List<Group> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return this
    return filter {
        it.name.contains(trimmed, ignoreCase = true) || it.screenName.contains(trimmed, ignoreCase = true)
    }
}
