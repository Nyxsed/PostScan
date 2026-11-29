package ru.nyxsed.postscan.features.posts.domain.usecase

import ru.nyxsed.postscan.core.domain.repository.DbRepository

class GetPostCountsUseCase(private val dbRepository: DbRepository) {
    operator fun invoke() = dbRepository.getPostCounts()
}
