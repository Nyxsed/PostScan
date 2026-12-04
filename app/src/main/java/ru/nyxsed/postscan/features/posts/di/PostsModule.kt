package ru.nyxsed.postscan.features.posts.di


import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import ru.nyxsed.postscan.features.posts.domain.usecase.DeletePostUseCase
import ru.nyxsed.postscan.features.posts.domain.usecase.GetPagedPostsUseCase
import ru.nyxsed.postscan.features.posts.domain.usecase.GetPostCountsUseCase
import ru.nyxsed.postscan.features.posts.domain.usecase.GetPostsForGroupUseCase
import ru.nyxsed.postscan.features.posts.domain.usecase.RefreshPostLikesUseCase
import ru.nyxsed.postscan.features.posts.presentation.PostsViewModel

val postsModule = module {
    factory { GetPagedPostsUseCase(get()) }
    factory { GetPostCountsUseCase(get()) }
    factory { DeletePostUseCase(get()) }
    factory { GetPostsForGroupUseCase(get(), get(), get()) }
    factory { RefreshPostLikesUseCase(get(), get(), get()) }

    viewModel {
        PostsViewModel(
            getResourceUseCase = get(),
            isInternetAvailableUseCase = get(),
            isTokenValidUseCase = get(),
            getSettingStringUseCase = get(),
            setSettingStringUseCase = get(),
            getSettingBooleanFlowUseCase = get(),
            setSettingBooleanUseCase = get(),
            getPagedPostsUseCase = get(),
            getPostCountsUseCase = get(),
            getAllGroupsUseCase = get(),
            addPostUseCase = get(),
            deletePostUseCase = get(),
            backgroundTasks = get(),
            refreshPostLikesUseCase = get(),
            savePhotosUseCase = get(),
            photoTokenStore = get(),
        )
    }
}