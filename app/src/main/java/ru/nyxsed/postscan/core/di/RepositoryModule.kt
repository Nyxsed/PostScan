package ru.nyxsed.postscan.core.di

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import ru.nyxsed.postscan.core.data.repository.BackupRepositoryImpl
import ru.nyxsed.postscan.core.data.repository.DataStoreRepositoryImpl
import ru.nyxsed.postscan.core.data.repository.DbRepositoryImpl
import ru.nyxsed.postscan.core.data.repository.SavedPhotosRepositoryImpl
import ru.nyxsed.postscan.core.data.repository.VkRepositoryImpl
import ru.nyxsed.postscan.core.data.util.ConnectionCheckerImpl
import ru.nyxsed.postscan.core.data.util.CustomResourcesProviderImpl
import ru.nyxsed.postscan.core.domain.repository.BackupRepository
import ru.nyxsed.postscan.core.domain.repository.DataStoreRepository
import ru.nyxsed.postscan.core.domain.repository.DbRepository
import ru.nyxsed.postscan.core.domain.repository.SavedPhotosRepository
import ru.nyxsed.postscan.core.domain.repository.VkRepository
import ru.nyxsed.postscan.core.domain.util.ConnectionChecker
import ru.nyxsed.postscan.core.domain.util.CustomResourcesProvider

val repositoryModule = module {
    // живёт столько же, сколько процесс: нужен для общих Flow репозиториев
    single<CoroutineScope> {
        CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    single<DataStoreRepository> {
        DataStoreRepositoryImpl(
            dataStore = get(),
        )
    }

    single<VkRepository> {
        VkRepositoryImpl(
            apiService = get(),
            mapper = get(),
        )
    }

    single<SavedPhotosRepository> {
        SavedPhotosRepositoryImpl(
            context = androidContext(),
            dbDao = get(),
        )
    }

    single<DbRepository> {
        DbRepositoryImpl(
            dbDao = get(),
            scope = get(),
        )
    }

    single<BackupRepository> {
        BackupRepositoryImpl(
            context = androidContext(),
            database = get(),
        )
    }

    single<CustomResourcesProvider> {
        CustomResourcesProviderImpl(
            context = androidContext(),
        )
    }

    single<ConnectionChecker> {
        ConnectionCheckerImpl(
            context = androidContext(),
        )
    }
}