package ru.nyxsed.postscan.features.changegroup.di

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import ru.nyxsed.postscan.core.domain.models.Group
import ru.nyxsed.postscan.features.changegroup.presentation.ChangeGroupViewModel

val changeGroupModule = module {
    viewModel {(group: Group) ->
        ChangeGroupViewModel(
            group = group,
            getResourceUseCase = get(),
            isInternetAvailableUseCase = get(),
            deleteGroupPostsUseCase = get(),
            setGroupNameUseCase = get(),
            setGroupLastFetchDateUseCase = get(),
            setGroupKeepViewedPostsUseCase = get(),
            backgroundTasks = get(),
            getSettingBooleanFlowUseCase = get(),
            isTokenValidUseCase = get(),
            getPostCountsUseCase = get(),
        )
    }
}