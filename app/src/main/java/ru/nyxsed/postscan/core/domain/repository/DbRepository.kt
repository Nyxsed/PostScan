package ru.nyxsed.postscan.core.domain.repository

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import ru.nyxsed.postscan.core.domain.models.Group
import ru.nyxsed.postscan.core.domain.models.Post

interface DbRepository {
    fun getPagedPosts(groupId: Long, ascending: Boolean): Flow<PagingData<Post>>
    fun getPostCounts(): Flow<Map<Long, Int>>
    /** Все сохранённые посты группы, [groupId] = 0 - всех групп */
    suspend fun getPosts(groupId: Long): List<Post>
    suspend fun addPost(post: Post)
    suspend fun addPosts(posts: List<Post>)
    suspend fun deletePost(post: Post)
    suspend fun updatePostLike(ownerId: Long, postId: Long, isLiked: Boolean)
    suspend fun deleteAllPostsForGroup(group: Group)
    fun getAllGroups(): StateFlow<List<Group>>
    /** Группы прямо из базы: [getAllGroups] сразу после запуска процесса ещё пуст */
    suspend fun getGroups(): List<Group>
    suspend fun addGroup(group: Group)
    suspend fun deleteGroup(group: Group)
    suspend fun updateGroup(group: Group)
    suspend fun setGroupName(groupId: Long, name: String)
    suspend fun setGroupLastFetchDate(groupId: Long, lastFetchDate: Long)
    suspend fun setGroupKeepViewedPosts(groupId: Long, keep: Boolean)
    suspend fun deleteAllPosts()
    suspend fun deleteAllGroups()
    suspend fun updateAllGroupsLastFetchDate(lastFetchDate: Long)
}