package ru.nyxsed.postscan.core.data.repository

import android.content.Context
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import ru.nyxsed.postscan.core.data.database.DbDao
import ru.nyxsed.postscan.core.domain.models.SavedPhotosExportResult
import ru.nyxsed.postscan.core.domain.models.SavePhotoResult
import ru.nyxsed.postscan.stubContent

class SavedPhotosRepositoryImplTest {
    private val context = mockk<Context>()
    private val dbDao = mockk<DbDao>()
    private val repository = SavedPhotosRepositoryImpl(context = context, dbDao = dbDao)

    @Test
    fun `a new photo is reported as saved`() = runTest {
        coEvery { dbDao.insertSavedPhoto(any()) } returns 1L

        assertEquals(SavePhotoResult.SAVED, repository.save(stubContent()))
    }

    @Test
    fun `a photo that is already in the table is not duplicated`() = runTest {
        // Room возвращает -1, когда INSERT IGNORE наткнулся на существующий ключ
        coEvery { dbDao.insertSavedPhoto(any()) } returns -1L

        assertEquals(SavePhotoResult.ALREADY_SAVED, repository.save(stubContent()))
    }

    @Test
    fun `video and documents are not saved`() = runTest {
        assertEquals(SavePhotoResult.NOT_SAVABLE, repository.save(stubContent(type = "video")))
        assertEquals(SavePhotoResult.NOT_SAVABLE, repository.save(stubContent(type = "doc")))
        coVerify(exactly = 0) { dbDao.insertSavedPhoto(any()) }
    }

    @Test
    fun `an empty table is neither exported nor cleared`() = runTest {
        coEvery { dbDao.getSavedPhotosSnapshot() } returns emptyList()

        val result = repository.exportAndClear("postscan_data.json")

        assertEquals(SavedPhotosExportResult(count = 0, fileName = ""), result)
        coVerify(exactly = 0) { dbDao.deleteAllSavedPhotos() }
    }
}
