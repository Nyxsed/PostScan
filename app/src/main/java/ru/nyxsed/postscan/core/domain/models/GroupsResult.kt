package ru.nyxsed.postscan.core.domain.models

/** @param error текст ошибки VK, null - запрос выполнен */
data class GroupsResult(
    val groups: List<Group>,
    val error: String? = null,
)
