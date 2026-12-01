package ru.nyxsed.postscan.core.domain.usecase

import ru.nyxsed.postscan.core.domain.repository.DbRepository

class SetGroupNameUseCase(private val dbRepository: DbRepository) {
    suspend operator fun invoke(groupId: Long, name: String) = dbRepository.setGroupName(groupId, name)
}
