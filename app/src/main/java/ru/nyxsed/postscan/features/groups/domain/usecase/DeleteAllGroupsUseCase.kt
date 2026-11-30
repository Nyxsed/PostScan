package ru.nyxsed.postscan.features.groups.domain.usecase

import ru.nyxsed.postscan.core.domain.repository.DbRepository

/** Удаляет все группы вместе с их постами, как и удаление одной группы */
class DeleteAllGroupsUseCase(private val dbRepository: DbRepository) {
    suspend operator fun invoke() {
        dbRepository.deleteAllGroups()
        dbRepository.deleteAllPosts()
    }
}
