package ru.nyxsed.postscan.core.data.database

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import ru.nyxsed.postscan.core.data.models.entity.GroupEntity
import ru.nyxsed.postscan.core.data.models.entity.GroupPostCountEntity
import ru.nyxsed.postscan.core.data.models.entity.PostEntity
import ru.nyxsed.postscan.core.data.models.entity.SavedPhotoEntity

@Dao
interface DbDao {
    // posts
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPost(post: PostEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPosts(posts: List<PostEntity>)

    @Delete
    suspend fun deletePost(post: PostEntity)

    @Query("UPDATE posts SET isLiked = :isLiked WHERE ownerId = :ownerId AND postId = :postId")
    suspend fun updatePostLike(ownerId: Long, postId: Long, isLiked: Boolean)

    // groupId = 0 - посты всех групп
    @Query("SELECT * FROM posts WHERE :groupId = 0 OR ABS(ownerId) = :groupId ORDER BY publicationDate ASC, ownerId, postId")
    fun getPostsAscending(groupId: Long): PagingSource<Int, PostEntity>

    @Query("SELECT * FROM posts WHERE :groupId = 0 OR ABS(ownerId) = :groupId ORDER BY publicationDate DESC, ownerId DESC, postId DESC")
    fun getPostsDescending(groupId: Long): PagingSource<Int, PostEntity>

    // groupId = 0 - посты всех групп
    @Query("SELECT * FROM posts WHERE :groupId = 0 OR ABS(ownerId) = :groupId ORDER BY publicationDate DESC")
    suspend fun getPostsSnapshot(groupId: Long): List<PostEntity>

    @Query("SELECT ABS(ownerId) AS groupId, COUNT(*) AS postCount FROM posts GROUP BY ABS(ownerId)")
    fun getPostCounts(): Flow<List<GroupPostCountEntity>>

    @Query("DELETE FROM posts where ABS(ownerId) = :groupId")
    suspend fun deleteAllPostsForGroup(groupId : Long)

    @Query("DELETE FROM posts")
    suspend fun deleteAllPosts()

    // порция постов для резервного копирования
    @Query(
        "SELECT * FROM posts WHERE ownerId > :afterOwnerId OR (ownerId = :afterOwnerId AND postId > :afterPostId) " +
            "ORDER BY ownerId, postId LIMIT :limit"
    )
    suspend fun getPostsAfter(afterOwnerId: Long, afterPostId: Long, limit: Int): List<PostEntity>

    // groups
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroup(group: GroupEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroups(groups: List<GroupEntity>)

    @Query("SELECT * FROM groups")
    suspend fun getGroupsSnapshot(): List<GroupEntity>

    @Query("DELETE FROM groups")
    suspend fun deleteAllGroups()

    @Query("UPDATE groups SET keepViewedPosts = :keep WHERE groupId = :groupId")
    suspend fun updateGroupKeepViewedPosts(groupId: Long, keep: Boolean)

    @Query("UPDATE groups SET name = :name WHERE groupId = :groupId")
    suspend fun updateGroupName(groupId: Long, name: String)

    @Query("UPDATE groups SET lastFetchDate = :lastFetchDate WHERE groupId = :groupId")
    suspend fun updateGroupLastFetchDate(groupId: Long, lastFetchDate: Long)

    @Query("UPDATE groups SET lastFetchDate = :lastFetchDate")
    suspend fun updateAllGroupsLastFetchDate(lastFetchDate: Long)

    @Delete
    suspend fun deleteGroup(group: GroupEntity)

    @Update
    suspend fun updateGroup(group: GroupEntity)

    @Query("SELECT * FROM groups")
    fun getAllGroups(): Flow<List<GroupEntity>>

    @Query("SELECT * FROM groups where groupId = :groupId")
    suspend fun getGroupById(groupId : Long): GroupEntity?

    // saved photos
    // -1 означает, что картинка уже сохранена
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSavedPhoto(photo: SavedPhotoEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedPhotos(photos: List<SavedPhotoEntity>)

    @Query("SELECT * FROM saved_photos ORDER BY savedAt ASC, ownerId ASC, contentId ASC")
    suspend fun getSavedPhotosSnapshot(): List<SavedPhotoEntity>

    @Query("SELECT COUNT(*) FROM saved_photos")
    fun getSavedPhotosCount(): Flow<Int>

    @Query("DELETE FROM saved_photos")
    suspend fun deleteAllSavedPhotos(): Int
}