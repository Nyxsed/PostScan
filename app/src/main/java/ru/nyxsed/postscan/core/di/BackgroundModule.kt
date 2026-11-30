package ru.nyxsed.postscan.core.di

import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import ru.nyxsed.postscan.core.data.background.TaskNotifications
import ru.nyxsed.postscan.core.data.background.TaskStore
import ru.nyxsed.postscan.core.data.background.WorkManagerBackgroundTasks
import ru.nyxsed.postscan.core.domain.background.BackgroundTaskRunner
import ru.nyxsed.postscan.core.domain.background.BackgroundTasks
import ru.nyxsed.postscan.core.domain.util.GroupLoadErrorStorage

val backgroundModule = module {
    single { TaskNotifications(context = androidContext()) }
    single { TaskStore(context = androidContext()) }
    single<GroupLoadErrorStorage> { get<TaskStore>() }
    single<BackgroundTasks> { WorkManagerBackgroundTasks(androidContext(), get(), get()) }
    factory {
        BackgroundTaskRunner(
            dbRepository = get(),
            getPostsForGroupUseCase = get(),
            getPostsForGroupDateIntervalUseCase = get(),
            addPostUseCase = get(),
            updateGroupUseCase = get(),
            deleteLikedPostsUseCase = get(),
            isTokenValidUseCase = get(),
            isInternetAvailableUseCase = get(),
            groupLoadErrors = get(),
        )
    }
}
