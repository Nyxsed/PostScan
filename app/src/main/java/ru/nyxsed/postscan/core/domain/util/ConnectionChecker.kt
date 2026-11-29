package ru.nyxsed.postscan.core.domain.util

interface ConnectionChecker {
    fun isInternetAvailable(): Boolean
    // true, если токен действует или его удалось обновить без участия пользователя
    suspend fun isTokenValid(): Boolean
}