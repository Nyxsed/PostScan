package ru.nyxsed.postscan.features.imagepager.di

import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import ru.nyxsed.postscan.core.domain.models.Content
import ru.nyxsed.postscan.features.imagepager.data.ImageSearchRepositoryImpl
import ru.nyxsed.postscan.features.imagepager.domain.repository.ImageSearchRepository
import ru.nyxsed.postscan.features.imagepager.presentation.ImagePagerViewModel

val imagePagerModule = module {
    single<ImageSearchRepository> {
        ImageSearchRepositoryImpl(
            context = androidContext(),
            okHttpClient = get(),
        )
    }

    viewModel {(contentList: List<Content>, pageIndex : Int) ->
        ImagePagerViewModel(
            getSettingBooleanFlowUseCase = get(),
            setSettingBooleanUseCase = get(),
            savePhotoUseCase = get(),
            getResourceUseCase = get(),
            imageSearchRepository = get(),
            contentList = contentList,
            pageIndex = pageIndex,
        )
    }
}
