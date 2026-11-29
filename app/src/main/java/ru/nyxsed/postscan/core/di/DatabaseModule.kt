package ru.nyxsed.postscan.core.di

import androidx.room.Room
import org.koin.dsl.module
import ru.nyxsed.postscan.core.data.database.AppDatabase
import ru.nyxsed.postscan.core.data.database.MIGRATION_1_2

val databaseModule = module {
    single {
        Room.databaseBuilder(get(), AppDatabase::class.java, "app_database")
            .addMigrations(MIGRATION_1_2)
            .build()
    }

    single {
        get<AppDatabase>().DbDao()
    }
}