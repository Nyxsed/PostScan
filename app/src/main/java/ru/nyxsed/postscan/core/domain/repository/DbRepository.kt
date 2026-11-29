package ru.nyxsed.postscan.core.domain.repository

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import ru.nyxsed.postscan.core.domain.models.Group
import ru.nyxsed.postscan.core.domain.models.Post

interface DbRepository {
    fun getPagedPosts(groupId: Long, ascending: Boolean): Flow<PagingData<Post>>
    fun getPostCounts(): Flow<Map<Long, Int>>
    suspend fun addPost(post: Post)
    suspend fun addPosts(posts: List<Post>)
    suspend fun deletePost(post: Post)
    suspend fun deleteAllPostsForGroup(group: Group)
    fun getAllGroups(): StateFlow<List<Group>>
    suspend fun addGroup(group: Group)
    suspend fun deleteGroup(group: Group)
    suspend fun updateGroup(group: Group)
    suspend fun deleteAllPosts()
}