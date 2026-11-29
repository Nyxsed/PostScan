package ru.nyxsed.postscan.core.domain.usecase

import ru.nyxsed.postscan.core.domain.util.ConnectionChecker

class IsTokenValidUseCase(private val connectionChecker: ConnectionChecker) {
    suspend operator fun invoke() = connectionChecker.isTokenValid()
}