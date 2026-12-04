package ru.nyxsed.postscan.core.domain.repository

/** Отдельный токен VK с правом photos: VK ID это право не выдаёт */
interface PhotoTokenStore {
    // null, если вход для фото не выполнен
    fun get(): String?
    fun save(token: String)
    fun clear()
}
