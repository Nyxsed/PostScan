package ru.nyxsed.postscan.features.preferences.di

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import ru.nyxsed.postscan.features.preferences.domain.usecase.ClearSavedPhotosUseCase
import ru.nyxsed.postscan.features.preferences.domain.usecase.ExportDbUseCase
import ru.nyxsed.postscan.features.preferences.domain.usecase.ExportSavedPhotosUseCase
import ru.nyxsed.postscan.features.preferences.domain.usecase.GetSavedPhotosCountUseCase
import ru.nyxsed.postscan.features.preferences.domain.usecase.ImportDbUseCase
import ru.nyxsed.postscan.features.preferences.presentation.PreferencesViewModel

val preferencesModule = module {
    factory { ExportDbUseCase(get()) }
    factory { ImportDbUseCase(get()) }
    factory { ExportSavedPhotosUseCase(get()) }
    factory { ClearSavedPhotosUseCase(get()) }
    factory { GetSavedPhotosCountUseCase(get()) }

    viewModel {
        PreferencesViewModel(
            getSettingBooleanFlowUseCase = get(),
            setSettingBooleanUseCase = get(),
            exportDbUseCase = get(),
            importDbUseCase = get(),
            exportSavedPhotosUseCase = get(),
            clearSavedPhotosUseCase = get(),
            getSavedPhotosCountUseCase = get(),
            getResourceUseCase = get(),
            getVkAccountUseCase = get(),
            errorLog = get(),
        )
    }
}
