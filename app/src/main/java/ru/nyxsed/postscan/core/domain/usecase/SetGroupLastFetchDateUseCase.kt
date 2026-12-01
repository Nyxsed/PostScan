package ru.nyxsed.postscan.core.domain.usecase

import ru.nyxsed.postscan.core.domain.repository.DbRepository

class SetGroupLastFetchDateUseCase(private val dbRepository: DbRepository) {
    suspend operator fun invoke(groupId: Long, lastFetchDate: Long) = dbRepository.setGroupLastFetchDate(groupId, lastFetchDate)
}
