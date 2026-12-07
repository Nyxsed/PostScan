package ru.nyxsed.postscan.core.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import ru.nyxsed.postscan.core.data.models.entity.GroupEntity
import ru.nyxsed.postscan.core.data.models.entity.PostEntity
import ru.nyxsed.postscan.core.data.models.entity.SavedPhotoEntity

@Database(entities = [PostEntity::class, GroupEntity::class, SavedPhotoEntity::class], version = 6)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun DbDao(): DbDao
}