package ru.nyxsed.postscan.core.data.repository

import android.content.Context
import android.webkit.CookieManager
import ru.nyxsed.postscan.core.domain.repository.PhotoTokenStore

// файл исключён из резервных копий в res/xml
private const val FILE_NAME = "vk_photo_token"
private const val KEY_TOKEN = "token"

class PhotoTokenStoreImpl(context: Context) : PhotoTokenStore {
    private val preferences = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    override fun get(): String? = preferences.getString(KEY_TOKEN, null)

    override fun save(token: String) {
        preferences.edit().putString(KEY_TOKEN, token).apply()
    }

    override fun clear() {
        preferences.edit().remove(KEY_TOKEN).apply()
        // иначе WebView молча вошёл бы в тот же аккаунт
        CookieManager.getInstance().removeAllCookies(null)
    }
}
