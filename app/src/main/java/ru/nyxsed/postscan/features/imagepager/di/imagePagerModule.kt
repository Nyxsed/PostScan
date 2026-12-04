package ru.nyxsed.postscan.features.imagepager.di

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import ru.nyxsed.postscan.core.domain.models.Content
import ru.nyxsed.postscan.features.imagepager.presentation.ImagePagerViewModel

val imagePagerModule = module {
    viewModel {(contentList: List<Content>, pageIndex : Int) ->
        ImagePagerViewModel(
            getSettingBooleanFlowUseCase = get(),
            setSettingBooleanUseCase = get(),
            savePhotoUseCase = get(),
            getResourceUseCase = get(),
            contentList = contentList,
            pageIndex = pageIndex,
        )
    }
}