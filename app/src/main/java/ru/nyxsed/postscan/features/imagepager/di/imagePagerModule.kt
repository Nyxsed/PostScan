package ru.nyxsed.postscan.features.imagepager.di

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import ru.nyxsed.postscan.core.domain.models.Content
import ru.nyxsed.postscan.features.imagepager.domain.usecase.CheckContentLikeStatusUseCase
import ru.nyxsed.postscan.features.imagepager.presentation.ImagePagerViewModel

val imagePagerModule = module {
    factory { CheckContentLikeStatusUseCase(get()) }

    viewModel {(contentList: List<Content>, pageIndex : Int) ->
        ImagePagerViewModel(
            getSettingBooleanFlowUseCase = get(),
            setSettingBooleanUseCase = get(),
            checkContentLikeStatusUseCase = get(),
            savePhotosUseCase = get(),
            isInternetAvailableUseCase = get(),
            photoTokenStore = get(),
            getResourceUseCase = get(),
            contentList = contentList,
            pageIndex = pageIndex,
        )
    }
}