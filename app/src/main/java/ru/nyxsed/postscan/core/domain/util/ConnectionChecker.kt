package ru.nyxsed.postscan.core.domain.util

interface ConnectionChecker {
    fun isInternetAvailable(): Boolean
    // true, если токен действует или его удалось обновить без участия пользователя
    suspend fun isTokenValid(): Boolean

    /**
     * VK отклонил токен [rejectedToken]: обновляет его, если это ещё не сделал кто-то другой
     *
     * @return true, если есть новый токен
     */
    suspend fun renewToken(rejectedToken: String): Boolean
}