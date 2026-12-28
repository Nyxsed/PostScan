package ru.nyxsed.postscan.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import ru.nyxsed.postscan.core.domain.models.SettingKey
import java.io.IOException
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DataStoreRepositoryImplTest {

    private class FakePreferencesDataStore(
        private val state: MutableStateFlow<Preferences> = MutableStateFlow(emptyPreferences()),
    ) : DataStore<Preferences> {
        override val data: Flow<Preferences> = state

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
            val updated = transform(state.value)
            state.value = updated
            return updated
        }
    }

    private class FailingDataStore : DataStore<Preferences> {
        override val data: Flow<Preferences> = flow { throw IOException("broken file") }

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
            throw IOException("broken file")
    }

    @Test
    fun `boolean flow emits default value when storage read fails`() = runTest {
        val logged = mutableListOf<Throwable>()
        val repository = DataStoreRepositoryImpl(FailingDataStore()) { _, error -> logged.add(error) }

        val values = repository.getBooleanFlow(SettingKey.AUTO_DELETE_VIEWED).toList()

        assertEquals(listOf(false), values)
        assertEquals(1, logged.size)
        assertTrue(logged.single() is IOException)
    }

    @Test
    fun `getBoolean and getString fall back when storage read fails`() = runTest {
        val repository = DataStoreRepositoryImpl(FailingDataStore()) { _, _ -> }

        assertFalse(repository.getBoolean(SettingKey.USE_MIHON))
        assertEquals("", repository.getString(SettingKey.SORT_OPTION))
    }

    @Test
    fun `writes and reads settings back`() = runTest {
        val repository = DataStoreRepositoryImpl(FakePreferencesDataStore()) { _, _ -> }

        repository.setBoolean(SettingKey.USE_MIHON, true)
        repository.setString(SettingKey.SORT_OPTION, "DESCENDING")

        assertTrue(repository.getBoolean(SettingKey.USE_MIHON))
        assertEquals("DESCENDING", repository.getString(SettingKey.SORT_OPTION))
        assertTrue(repository.getBooleanFlow(SettingKey.USE_MIHON).first())
    }
}
