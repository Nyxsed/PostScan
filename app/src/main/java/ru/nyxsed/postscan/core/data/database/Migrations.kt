package ru.nyxsed.postscan.core.data.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Первичный ключ постов меняется с postId на пару ownerId + postId.
 * SQLite не умеет менять ключ, поэтому таблица пересоздаётся с переносом данных.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `posts_new` (`postId` INTEGER NOT NULL, `ownerId` INTEGER NOT NULL, " +
                "`ownerName` TEXT NOT NULL, `ownerImageUrl` TEXT NOT NULL, `publicationDate` INTEGER NOT NULL, " +
                "`contentText` TEXT NOT NULL, `content` TEXT NOT NULL, `isLiked` INTEGER NOT NULL, " +
                "`haveReposts` INTEGER NOT NULL, PRIMARY KEY(`ownerId`, `postId`))"
        )
        db.execSQL(
            "INSERT INTO `posts_new` (postId, ownerId, ownerName, ownerImageUrl, publicationDate, contentText, content, isLiked, haveReposts) " +
                "SELECT postId, ownerId, ownerName, ownerImageUrl, publicationDate, contentText, content, isLiked, haveReposts FROM `posts`"
        )
        db.execSQL("DROP TABLE `posts`")
        db.execSQL("ALTER TABLE `posts_new` RENAME TO `posts`")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_posts_publicationDate_ownerId_postId` " +
                "ON `posts` (`publicationDate`, `ownerId`, `postId`)"
        )
    }
}

/** У группы появляется настройка "не удалять посты при прокрутке" */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `groups` ADD COLUMN `keepViewedPosts` INTEGER NOT NULL DEFAULT 0")
    }
}
