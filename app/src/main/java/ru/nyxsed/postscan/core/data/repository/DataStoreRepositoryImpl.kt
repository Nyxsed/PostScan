package ru.nyxsed.postscan.core.data.repository

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import ru.nyxsed.postscan.core.domain.models.SettingKey
import ru.nyxsed.postscan.core.domain.repository.DataStoreRepository
import java.io.IOException

class DataStoreRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
    private val logError: (String, Throwable) -> Unit = { message, error -> Log.w(TAG, message, error) },
) : DataStoreRepository {

    private companion object {
        const val TAG = "DataStore"
        const val DEFAULT_STRING = ""
    }

    override suspend fun getBoolean(key: SettingKey): Boolean {
        return try {
            val prefs = dataStore.data.first()
            prefs[booleanPreferencesKey(key.toString())] ?: false
        } catch (e: IOException) {
            logError("Could not read ${key.name}", e)
            false
        }
    }

    override suspend fun getString(key: SettingKey): String {
        return try {
            val preferences = dataStore.data.first()
            preferences[stringPreferencesKey(key.toString())] ?: DEFAULT_STRING
        } catch (e: IOException) {
            logError("Could not read ${key.name}", e)
            DEFAULT_STRING
        }
    }

    override suspend fun setBoolean(key: SettingKey, value: Boolean) {
        try {
            dataStore.edit { prefs ->
                prefs[booleanPreferencesKey(key.toString())] = value
            }
        } catch (e: IOException) {
            logError("Could not write ${key.name}", e)
        }
    }

    override suspend fun setString(key: SettingKey, value: String) {
        try {
            dataStore.edit { preferences ->
                preferences[stringPreferencesKey(key.toString())] = value
            }
        } catch (e: IOException) {
            logError("Could not write ${key.name}", e)
        }
    }

    override fun getBooleanFlow(key: SettingKey): Flow<Boolean> =
        dataStore.data
            .catch { error ->
                if (error is IOException) {
                    logError("Could not read ${key.name}", error)
                    // без emit поток завершился бы, и подписчики перестали бы получать настройку
                    emit(emptyPreferences())
                } else {
                    throw error
                }
            }
            .map { prefs ->
                prefs[booleanPreferencesKey(key.toString())] ?: false
            }
}
