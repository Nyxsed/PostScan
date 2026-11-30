package ru.nyxsed.postscan.core.di

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.koin.dsl.module
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import ru.nyxsed.postscan.core.data.network.ApiService
import ru.nyxsed.postscan.core.data.network.VkRateLimitInterceptor
import ru.nyxsed.postscan.core.util.Constants.VK_BASE_URL

/**
 * Пишет в лог только адреса запросов и коды ответов, без токена VK.
 * Заголовки и тела не пишутся: токен передаётся и в теле POST-запроса, где его не скрыть
 */
fun createLoggingInterceptor(
    logger: HttpLoggingInterceptor.Logger = HttpLoggingInterceptor.Logger.DEFAULT,
) = HttpLoggingInterceptor(logger).apply {
    level = HttpLoggingInterceptor.Level.BASIC
    redactQueryParams("access_token")
}

val networkModule = module {
    // Retrofit dependencies
    single<OkHttpClient> {
        OkHttpClient.Builder()
            // первым, чтобы ожидание очереди не входило в замеренное логом время запроса
            .addInterceptor(VkRateLimitInterceptor())
            .addInterceptor(createLoggingInterceptor())
            .build()
    }

    single<Retrofit> {
        Retrofit.Builder()
            .baseUrl(VK_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .client(get<OkHttpClient>())
            .build()
    }

    single<ApiService> {
        get<Retrofit>().create(ApiService::class.java)
    }
}