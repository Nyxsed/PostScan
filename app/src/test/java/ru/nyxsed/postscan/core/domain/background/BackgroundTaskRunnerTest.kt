package ru.nyxsed.postscan.core.domain.background

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import ru.nyxsed.postscan.core.domain.models.Group
import ru.nyxsed.postscan.core.domain.models.VkApiException
import ru.nyxsed.postscan.core.domain.repository.DbRepository
import ru.nyxsed.postscan.core.domain.usecase.AddPostUseCase
import ru.nyxsed.postscan.core.domain.usecase.DeleteLikedPostsUseCase
import ru.nyxsed.postscan.core.domain.usecase.GetPostsForGroupDateIntervalUseCase
import ru.nyxsed.postscan.core.domain.usecase.IsInternetAvailableUseCase
import ru.nyxsed.postscan.core.domain.usecase.IsTokenValidUseCase
import ru.nyxsed.postscan.core.domain.usecase.LikedCleanupProgress
import ru.nyxsed.postscan.core.domain.usecase.UpdateGroupUseCase
import ru.nyxsed.postscan.core.domain.util.ErrorLog
import ru.nyxsed.postscan.core.domain.util.GroupLoadErrors
import ru.nyxsed.postscan.core.domain.util.LikeCheckMarks
import ru.nyxsed.postscan.features.posts.domain.usecase.GetPostsForGroupUseCase
import java.io.IOException
import kotlin.test.assertEquals

class BackgroundTaskRunnerTest {

    private val groups = listOf(group(1), group(2), group(3))

    private val dbRepository = mockk<DbRepository> {
        coEvery { getGroups() } returns groups
        every { getPostCounts() } returns flowOf(mapOf(1L to 5, 3L to 2))
    }
    private val getPostsForGroup = mockk<GetPostsForGroupUseCase> {
        coEvery { this@mockk.invoke(any()) } returns emptyList()
    }
    private val getPostsForInterval = mockk<GetPostsForGroupDateIntervalUseCase> {
        coEvery { this@mockk.invoke(any(), any(), any()) } returns emptyList()
    }
    private val addPost = mockk<AddPostUseCase>(relaxed = true)
    private val updateGroup = mockk<UpdateGroupUseCase>(relaxed = true)
    private val deleteLikedPosts = mockk<DeleteLikedPostsUseCase> {
        coEvery { this@mockk.invoke(any(), any()) } returns null
    }
    private val isTokenValid = mockk<IsTokenValidUseCase> {
        coEvery { this@mockk.invoke() } returns true
    }
    private val isInternetAvailable = mockk<IsInternetAvailableUseCase> {
        every { this@mockk.invoke() } returns true
    }
    private val errors = GroupLoadErrors()
    private val likeCheckMarks = mockk<LikeCheckMarks>(relaxed = true)
    private val errorLog = mockk<ErrorLog>(relaxed = true)

    private val runner = BackgroundTaskRunner(
        dbRepository = dbRepository,
        getPostsForGroupUseCase = getPostsForGroup,
        getPostsForGroupDateIntervalUseCase = getPostsForInterval,
        addPostUseCase = addPost,
        updateGroupUseCase = updateGroup,
        deleteLikedPostsUseCase = deleteLikedPosts,
        isTokenValidUseCase = isTokenValid,
        isInternetAvailableUseCase = isInternetAvailable,
        groupLoadErrors = errors,
        likeCheckMarks = likeCheckMarks,
        errorLog = errorLog,
        currentTime = { 1000L },
    )

    private var saved = TaskCheckpoint()
    private val progress = mutableListOf<TaskProgress>()

    private fun group(id: Long) = Group(id, "group$id", "screen$id", "", 0L)

    private suspend fun run(
        type: TaskType = TaskType.UPDATE_ALL,
        groupId: Long = 0,
        checkpoint: TaskCheckpoint = TaskCheckpoint(),
    ) = runner.run(BackgroundTask(type, groupId), checkpoint, { saved = it }, { progress.add(it) })

    private fun RunOutcome.result() = (this as RunOutcome.Finished).result

    @Test
    fun `reports the name and number of every group`() = runTest {
        val result = run().result()

        assertEquals(listOf("group1", "group2", "group3"), progress.map { it.groupName })
        assertEquals(listOf(1, 2, 3), progress.map { it.groupNumber })
        assertEquals(listOf(0, 33, 66), progress.map { it.percent })
        assertEquals(TaskOutcome.COMPLETED, result.outcome)
        assertEquals(3, result.groupCount)
        coVerify { updateGroup(group(2).copy(lastFetchDate = 1000L)) }
    }

    @Test
    fun `continues after a failed group and remembers its error`() = runTest {
        coEvery { getPostsForGroup(group(2)) } throws VkApiException(15, "Access denied")

        val result = run().result()

        assertEquals(1, result.failedGroups)
        assertEquals("Access denied", result.message)
        assertEquals(mapOf(2L to "Access denied"), errors.errors.value)
        assertEquals(setOf(1L, 2L, 3L), saved.doneGroupIds)
    }

    @Test
    fun `does not load groups that are already done`() = runTest {
        val result = run(checkpoint = TaskCheckpoint(doneGroupIds = setOf(1, 2), failedGroups = 1)).result()

        coVerify(exactly = 1) { getPostsForGroup(any()) }
        assertEquals(listOf(3), progress.map { it.groupNumber })
        assertEquals(1, result.failedGroups)
    }

    @Test
    fun `asks to retry after a network error and keeps what is done`() = runTest {
        coEvery { getPostsForGroup(group(2)) } throws IOException("timeout")

        assertEquals(RunOutcome.Retry, run())

        assertEquals(setOf(1L), saved.doneGroupIds)
        assertEquals(1, saved.networkFailures)
        assertEquals(emptyMap(), errors.errors.value)
    }

    @Test
    fun `gives up on a group after too many network errors`() = runTest {
        coEvery { getPostsForGroup(group(1)) } throws IOException("timeout")

        val result = run(
            checkpoint = TaskCheckpoint(networkFailures = BackgroundTaskRunner.MAX_NETWORK_RETRIES)
        ).result()

        assertEquals(1, result.failedGroups)
        assertEquals(0, saved.networkFailures)
    }

    @Test
    fun `stops the whole task when VK limits the requests`() = runTest {
        coEvery { getPostsForGroup(group(2)) } throws VkApiException(29, "Rate limit")

        val result = run().result()

        assertEquals(TaskOutcome.LIMIT, result.outcome)
        coVerify(exactly = 0) { getPostsForGroup(group(3)) }
    }

    @Test
    fun `stops the whole task when VK rejects the token`() = runTest {
        coEvery { getPostsForGroup(group(1)) } throws VkApiException(5, "User authorization failed")

        assertEquals(TaskOutcome.AUTH, run().result().outcome)
    }

    @Test
    fun `does not ask to sign in when the token cannot be refreshed offline`() = runTest {
        coEvery { isTokenValid() } returns false
        every { isInternetAvailable() } returns false

        assertEquals(RunOutcome.Retry, run())
    }

    @Test
    fun `does not swallow cancellation`() = runTest {
        coEvery { getPostsForGroup(any()) } throws CancellationException()

        assertThrows<CancellationException> { run() }
    }

    @Test
    fun `loads one group for a period without moving its last fetch date`() = runTest {
        run(type = TaskType.LOAD_PERIOD, groupId = 2)

        coVerify(exactly = 1) { getPostsForInterval(group(2), any(), any()) }
        coVerify(exactly = 0) { updateGroup(any()) }
    }

    @Test
    fun `checks likes group by group and only where there are posts`() = runTest {
        coEvery { deleteLikedPosts(any(), any()) } coAnswers {
            val onProgress = secondArg<(LikedCleanupProgress) -> Unit>()
            onProgress(LikedCleanupProgress(done = 1, total = 2, deleted = 1))
            onProgress(LikedCleanupProgress(done = 2, total = 2, deleted = 2, unchecked = 1))
            null
        }
        errors.set(1, "load error")

        val result = run(type = TaskType.CLEAN_LIKED, checkpoint = TaskCheckpoint(deleted = 3)).result()

        coVerify(exactly = 0) { deleteLikedPosts(2, any()) }
        assertEquals(7, result.deleted)
        assertEquals(2, result.unchecked)
        assertEquals(listOf("group1", "group3"), progress.map { it.groupName }.distinct())
        assertEquals(100, progress.last().percent)
        // проверка лайков не трогает отметки об ошибках загрузки
        assertEquals(mapOf(1L to "load error"), errors.errors.value)
        verify { likeCheckMarks.clear(1) }
        verify { likeCheckMarks.clear(3) }
    }

    @Test
    fun `keeps the check marks of a failed group`() = runTest {
        coEvery { deleteLikedPosts(1, any()) } throws VkApiException(15, "Access denied")

        run(type = TaskType.CLEAN_LIKED)

        verify(exactly = 0) { likeCheckMarks.clear(1) }
        verify { likeCheckMarks.clear(3) }
    }

    @Test
    fun `goes through every group when only likes isLiked is exhausted`() = runTest {
        coEvery { deleteLikedPosts(any(), any()) } coAnswers {
            secondArg<(LikedCleanupProgress) -> Unit>()(LikedCleanupProgress(done = 3, total = 5, postponed = 2))
            VkApiException(29, "Rate limit reached", "execute/likes.isLiked")
        }

        val result = run(type = TaskType.CLEAN_LIKED).result()

        coVerify(exactly = 1) { deleteLikedPosts(3, any()) }
        assertEquals(TaskOutcome.LIMIT, result.outcome)
        assertEquals("29: Rate limit reached", result.message)
        assertEquals(4, result.postponed)
        verify(exactly = 0) { likeCheckMarks.clear(any()) }
        verify(exactly = 1) { errorLog.add(any()) }
    }

    @Test
    fun `keeps the check marks and reports the VK error when likes are limited`() = runTest {
        coEvery { deleteLikedPosts(3, any()) } coAnswers {
            secondArg<(LikedCleanupProgress) -> Unit>()(LikedCleanupProgress(done = 4, total = 10))
            throw VkApiException(9, "Flood control", "execute")
        }

        val result = run(type = TaskType.CLEAN_LIKED).result()

        assertEquals(TaskOutcome.LIMIT, result.outcome)
        assertEquals("9: Flood control", result.message)
        verify(exactly = 0) { likeCheckMarks.clear(any()) }
        verify(exactly = 1) {
            errorLog.add("CLEAN_LIKED | group 2/2 \"group3\" | checked 4/10 | VK 9 execute: Flood control")
        }
    }
}
