package ru.nyxsed.postscan.core.data.network

import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
import ru.nyxsed.postscan.core.data.models.response.groupsget.GroupsGetResponse
import ru.nyxsed.postscan.core.data.models.response.likes.ExecuteResponse
import ru.nyxsed.postscan.core.data.models.response.likes.IsLikedResponse
import ru.nyxsed.postscan.core.data.models.response.likes.PhotosGetByIdResponse
import ru.nyxsed.postscan.core.data.models.response.photoscopy.PhotosCopyResponse
import ru.nyxsed.postscan.core.data.models.response.newsfeedget.WallGetResponse
import ru.nyxsed.postscan.core.data.models.response.wallgetcomments.WallGetCommentsResponse
import ru.nyxsed.postscan.core.util.Constants.VK_API_VERSION

interface ApiService {
    @GET("wall.get?v=$VK_API_VERSION&count=100&extended=1")
    suspend fun wallGet(
        @Query("access_token") token: String,
        @Query("owner_id") ownerId: String,
        @Query("offset") offset: Int,
    ): WallGetResponse

    // не больше 100 постов за запрос, идентификаторы вида ownerId_postId через запятую
    @GET("wall.getById?v=$VK_API_VERSION&extended=1")
    suspend fun wallGetById(
        @Query("access_token") token: String,
        @Query("posts") posts: String,
    ): WallGetResponse

    @GET("likes.isLiked?v=$VK_API_VERSION")
    suspend fun isLiked(
        @Query("access_token") token: String,
        @Query("owner_id") ownerId: Long,
        @Query("item_id") itemId: Long,
        @Query("type") type: String,
    ): IsLikedResponse

    // идентификаторы вида ownerId_photoId через запятую, POST - чтобы пачка не упиралась в длину адреса
    @FormUrlEncoded
    @POST("photos.getById?v=$VK_API_VERSION&extended=1")
    suspend fun photosGetById(
        @Field("access_token") token: String,
        @Field("photos") photos: String,
    ): PhotosGetByIdResponse

    // копия фото попадает в альбом "Сохранённые фотографии", нужно право photos
    @FormUrlEncoded
    @POST("photos.copy?v=$VK_API_VERSION")
    suspend fun photosCopy(
        @Field("access_token") token: String,
        @Field("owner_id") ownerId: Long,
        @Field("photo_id") photoId: Long,
    ): PhotosCopyResponse

    // POST, потому что код пачки не помещается в адрес запроса
    @FormUrlEncoded
    @POST("execute?v=$VK_API_VERSION")
    suspend fun execute(
        @Field("access_token") token: String,
        @Field("code") code: String,
    ): ExecuteResponse

    @GET("groups.get?v=$VK_API_VERSION&extended=1&count=1000")
    suspend fun groupsGet(
        @Query("access_token") token: String,
    ): GroupsGetResponse

    @GET("groups.getById?v=$VK_API_VERSION")
    suspend fun groupsGetById(
        @Query("access_token") token: String,
        @Query("group_id") groupId: String,
    ): GroupsGetResponse

    @GET("groups.search?v=$VK_API_VERSION&count=1000")
    suspend fun groupsSearch(
        @Query("access_token") token: String,
        @Query("q") searchQuery: String,
    ): GroupsGetResponse

    @GET("wall.getComments?v=$VK_API_VERSION&count=100&thread_items_count=10&extended=1&fields=photo_50")
    suspend fun wallGetComments(
        @Query("access_token") token: String,
        @Query("owner_id") ownerId: Long,
        @Query("post_id") postId: Long,
    ): WallGetCommentsResponse
}