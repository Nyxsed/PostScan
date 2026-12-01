package ru.nyxsed.postscan.core.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import ru.nyxsed.postscan.core.data.database.DbDao
import ru.nyxsed.postscan.core.data.mapper.ContentMapper.toDomain
import ru.nyxsed.postscan.core.data.mapper.ContentMapper.toEntity
import ru.nyxsed.postscan.core.data.mapper.GroupMapper.toDomain
import ru.nyxsed.postscan.core.data.mapper.GroupMapper.toEntity
import ru.nyxsed.postscan.core.data.mapper.PostMapper.toDomain
import ru.nyxsed.postscan.core.data.mapper.PostMapper.toEntity
import ru.nyxsed.postscan.core.data.models.entity.ContentEntity
import ru.nyxsed.postscan.core.data.models.entity.PostEntity
import ru.nyxsed.postscan.core.domain.models.Content
import ru.nyxsed.postscan.core.domain.models.Group
import ru.nyxsed.postscan.core.domain.models.Post
import ru.nyxsed.postscan.core.domain.repository.DbRepository
import kotlin.collections.map

class DbRepositoryImpl(
    private val dbDao: DbDao,
) : DbRepository {

    private companion object {
        const val PAGE_SIZE = 20

        // максимум постов, одновременно удерживаемых в памяти
        const val MAX_SIZE = 200
    }

    val scope = CoroutineScope(Dispatchers.Default)

    // posts
    override fun getPagedPosts(groupId: Long, ascending: Boolean): Flow<PagingData<Post>> =
        Pager(
            config = PagingConfig(
                pageSize = PAGE_SIZE,
                prefetchDistance = PAGE_SIZE,
                initialLoadSize = PAGE_SIZE * 2,
                maxSize = MAX_SIZE,
                // с плейсхолдерами индексы постов не сдвигаются при выгрузке страниц и обновлении
                enablePlaceholders = true,
            ),
            pagingSourceFactory = {
                if (ascending) dbDao.getPostsAscending(groupId) else dbDao.getPostsDescending(groupId)
            }
        ).flow
            .map { pagingData ->
                pagingData.map { it.toDomainWithContent() }
            }

    override fun getPostCounts(): Flow<Map<Long, Int>> =
        dbDao.getPostCounts()
            .map { counts ->
                counts.associate { it.groupId to it.postCount }
            }

    override suspend fun getPosts(groupId: Long): List<Post> =
        dbDao.getPostsSnapshot(groupId).map { it.toDomainWithContent() }

    override suspend fun addPost(post: Post) {
        dbDao.insertPost(post.toEntityWithContent())
    }

    override suspend fun addPosts(posts: List<Post>) {
        dbDao.insertPosts(posts.map { it.toEntityWithContent() })
    }

    override suspend fun deletePost(post: Post) {
        dbDao.deletePost(post.toEntityWithContent())
    }

    override suspend fun updatePostLike(ownerId: Long, postId: Long, isLiked: Boolean) {
        dbDao.updatePostLike(ownerId, postId, isLiked)
    }

    override suspend fun deleteAllPostsForGroup(group: Group) {
        dbDao.deleteAllPostsForGroup(group.groupId)
    }

    // groups
    override fun getAllGroups(): StateFlow<List<Group>> =
        dbDao.getAllGroups()
            .map { entityList ->
                entityList.map {
                    it.toDomain()
                }
            }
            .stateIn(
                scope = scope,
                started = SharingStarted.Eagerly,
                initialValue = listOf()
            )

    override suspend fun getGroups(): List<Group> =
        dbDao.getGroupsSnapshot().map { it.toDomain() }

    override suspend fun addGroup(group: Group) {

        dbDao.insertGroup(group.toEntity())
    }

    override suspend fun deleteGroup(group: Group) {
        dbDao.deleteGroup(group.toEntity())
    }

    override suspend fun updateGroup(group: Group) {
        dbDao.updateGroup(group.toEntity())
    }

    override suspend fun setGroupName(groupId: Long, name: String) {
        dbDao.updateGroupName(groupId, name)
    }

    override suspend fun setGroupLastFetchDate(groupId: Long, lastFetchDate: Long) {
        dbDao.updateGroupLastFetchDate(groupId, lastFetchDate)
    }

    override suspend fun setGroupKeepViewedPosts(groupId: Long, keep: Boolean) {
        dbDao.updateGroupKeepViewedPosts(groupId, keep)
    }

    override suspend fun deleteAllPosts() {
        dbDao.deleteAllPosts()
    }

    override suspend fun deleteAllGroups() {
        dbDao.deleteAllGroups()
    }

    override suspend fun updateAllGroupsLastFetchDate(lastFetchDate: Long) {
        dbDao.updateAllGroupsLastFetchDate(lastFetchDate)
    }

    private fun PostEntity.toDomainWithContent(): Post {
        val contentList: List<Content> = content.map { it.toDomain() }
        return toDomain(contentList)
    }

    private fun Post.toEntityWithContent(): PostEntity {
        val contentList: List<ContentEntity> = content.map { it.toEntity() }
        return toEntity(contentList)
    }


}
