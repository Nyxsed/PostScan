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

/** Появляется таблица картинок, сохранённых пользователем */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `saved_photos` (" +
                "`ownerId` INTEGER NOT NULL, `contentId` INTEGER NOT NULL, `type` TEXT NOT NULL, " +
                "`urlSmall` TEXT NOT NULL, `urlMedium` TEXT NOT NULL, `urlBig` TEXT NOT NULL, " +
                "`title` TEXT NOT NULL, `width` INTEGER NOT NULL, `height` INTEGER NOT NULL, " +
                "`savedAt` INTEGER NOT NULL, PRIMARY KEY(`ownerId`, `contentId`, `type`))"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_saved_photos_savedAt` ON `saved_photos` (`savedAt`)"
        )
    }
}

/**
 * В версии 4 колонка `isLiked` уже есть, поэтому переход сразу на 6 ничего не меняет.
 * Отдельная миграция нужна, чтобы базы версии 4 обновились без потери постов.
 */
val MIGRATION_4_6 = object : Migration(4, 6) {
    override fun migrate(db: SupportSQLiteDatabase) = Unit
}

/**
 * В версии 5 лайки не анализировались и колонки `isLiked` не было.
 * Возвращаем её, отметки при этом сбрасываются и обновятся из VK.
 */
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `posts_new` (`postId` INTEGER NOT NULL, `ownerId` INTEGER NOT NULL, " +
                "`ownerName` TEXT NOT NULL, `ownerImageUrl` TEXT NOT NULL, `publicationDate` INTEGER NOT NULL, " +
                "`contentText` TEXT NOT NULL, `content` TEXT NOT NULL, `isLiked` INTEGER NOT NULL, " +
                "`haveReposts` INTEGER NOT NULL, PRIMARY KEY(`ownerId`, `postId`))"
        )
        db.execSQL(
            "INSERT INTO `posts_new` (postId, ownerId, ownerName, ownerImageUrl, publicationDate, contentText, content, isLiked, haveReposts) " +
                "SELECT postId, ownerId, ownerName, ownerImageUrl, publicationDate, contentText, content, 0, haveReposts FROM `posts`"
        )
        db.execSQL("DROP TABLE `posts`")
        db.execSQL("ALTER TABLE `posts_new` RENAME TO `posts`")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_posts_publicationDate_ownerId_postId` " +
                "ON `posts` (`publicationDate`, `ownerId`, `postId`)"
        )
    }
}
