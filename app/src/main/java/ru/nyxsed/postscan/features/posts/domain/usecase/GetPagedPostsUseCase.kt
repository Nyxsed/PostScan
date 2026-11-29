package ru.nyxsed.postscan.features.posts.domain.usecase

import ru.nyxsed.postscan.core.domain.repository.DbRepository

class GetPagedPostsUseCase(private val dbRepository: DbRepository) {
    operator fun invoke(groupId: Long, ascending: Boolean) = dbRepository.getPagedPosts(groupId, ascending)
}
