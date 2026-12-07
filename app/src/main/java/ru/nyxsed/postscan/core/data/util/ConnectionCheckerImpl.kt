package ru.nyxsed.postscan.core.data.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.vk.id.AccessToken
import com.vk.id.VKID
import com.vk.id.refresh.VKIDRefreshTokenCallback
import com.vk.id.refresh.VKIDRefreshTokenFail
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import ru.nyxsed.postscan.core.domain.util.ConnectionChecker

class ConnectionCheckerImpl(
    private val context: Context,
): ConnectionChecker {
    override fun isInternetAvailable(): Boolean {
        val connectivityManager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val activeNetwork = connectivityManager.getNetworkCapabilities(network) ?: return false
        return when {
            activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> true
            activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> true
            activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> true
            else -> false
        }
    }

    // токен обновления одноразовый: два одновременных обновления завершают сессию VK
    private val refreshMutex = Mutex()

    override suspend fun isTokenValid(): Boolean = refreshMutex.withLock {
        val token = VKID.instance.accessToken ?: return@withLock false
        // -1 - токен бессрочный. Запас нужен, чтобы токен не истёк по дороге к VK
        val expiresAt = token.expireTime
        if (expiresAt <= 0 || expiresAt - System.currentTimeMillis() > EXPIRY_MARGIN_MS) return@withLock true
        // если обновить заранее не вышло, ещё не истёкший токен годится
        refresh() || expiresAt > System.currentTimeMillis()
    }

    override suspend fun renewToken(rejectedToken: String): Boolean = refreshMutex.withLock {
        val current = VKID.instance.accessToken?.token ?: return@withLock false
        current != rejectedToken || refresh()
    }

    private suspend fun refresh(): Boolean {
        var isRefreshed = false
        try {
            withTimeoutOrNull(REFRESH_TIMEOUT_MS) {
                VKID.instance.refreshToken(
                    callback = object : VKIDRefreshTokenCallback {
                        override fun onSuccess(token: AccessToken) {
                            isRefreshed = true
                        }

                        override fun onFail(fail: VKIDRefreshTokenFail) {
                            Log.w("Auth", "Token refresh failed: ${fail.description}")
                        }
                    }
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("Auth", "Token refresh failed", e)
        }
        return isRefreshed
    }

    private companion object {
        const val REFRESH_TIMEOUT_MS = 15_000L
        const val EXPIRY_MARGIN_MS = 5 * 60 * 1000L
    }
}
