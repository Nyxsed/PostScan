package ru.nyxsed.postscan.features.groups.di

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import ru.nyxsed.postscan.features.groups.domain.usecase.DeleteAllGroupsUseCase
import ru.nyxsed.postscan.features.groups.domain.usecase.DeleteAllPostsUseCase
import ru.nyxsed.postscan.features.groups.domain.usecase.SetAllGroupsLastFetchDateUseCase
import ru.nyxsed.postscan.features.groups.presentation.GroupsViewModel

val groupsModule = module {
    factory { DeleteAllPostsUseCase(get()) }
    factory { DeleteAllGroupsUseCase(get()) }
    factory { SetAllGroupsLastFetchDateUseCase(get()) }

    viewModel {
        GroupsViewModel(
            getResourceUseCase = get(),
            isInternetAvailableUseCase = get(),
            isTokenValidUseCase = get(),
            getSettingBooleanFlowUseCase = get(),
            setSettingBooleanUseCase = get(),
            getAllGroupsUseCase = get(),
            deleteGroupUseCase = get(),
            deleteGroupPostsUseCase = get(),
            deleteAllPostsUseCase = get(),
            deleteAllGroupsUseCase = get(),
            setAllGroupsLastFetchDateUseCase = get(),
            groupLoadErrors = get(),
            backgroundTasks = get(),
            getPostCountsUseCase = get(),
        )
    }
}