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

    override suspend fun isTokenValid(): Boolean {
        if (hasActiveToken()) return true
        if (VKID.instance.accessToken?.token == null) return false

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

    private fun hasActiveToken(): Boolean {
        val currentToken = VKID.instance.accessToken
        return currentToken?.token != null && currentToken.expireTime > System.currentTimeMillis()
    }

    private companion object {
        const val REFRESH_TIMEOUT_MS = 15_000L
    }
}
