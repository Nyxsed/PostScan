package ru.nyxsed.postscan.core.di

import androidx.room.Room
import org.koin.dsl.module
import ru.nyxsed.postscan.core.data.database.AppDatabase
import ru.nyxsed.postscan.core.data.database.MIGRATION_1_2
import ru.nyxsed.postscan.core.data.database.MIGRATION_2_3
import ru.nyxsed.postscan.core.data.database.MIGRATION_3_4
import ru.nyxsed.postscan.core.data.database.MIGRATION_4_6
import ru.nyxsed.postscan.core.data.database.MIGRATION_5_6

val databaseModule = module {
    single {
        Room.databaseBuilder(get(), AppDatabase::class.java, "app_database")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_6, MIGRATION_5_6)
            .build()
    }

    single {
        get<AppDatabase>().DbDao()
    }
}