package ru.nyxsed.postscan.features.groups.domain.usecase

import ru.nyxsed.postscan.core.domain.repository.DbRepository

class SetAllGroupsLastFetchDateUseCase(private val dbRepository: DbRepository) {
    suspend operator fun invoke(lastFetchDate: Long) = dbRepository.updateAllGroupsLastFetchDate(lastFetchDate)
}
