package ru.nyxsed.postscan.core.domain.usecase

import ru.nyxsed.postscan.core.domain.repository.DbRepository

/** Меняет только эту настройку: остальные поля группы на экране могут быть ещё не сохранены или устареть */
class SetGroupKeepViewedPostsUseCase(private val dbRepository: DbRepository) {
    suspend operator fun invoke(groupId: Long, keep: Boolean) = dbRepository.setGroupKeepViewedPosts(groupId, keep)
}
