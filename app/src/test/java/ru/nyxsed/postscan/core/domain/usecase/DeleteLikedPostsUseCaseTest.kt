package ru.nyxsed.postscan.core.domain.usecase

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.nyxsed.postscan.core.domain.models.Content
import ru.nyxsed.postscan.core.domain.models.LikeTarget
import ru.nyxsed.postscan.core.domain.models.LikesBatch
import ru.nyxsed.postscan.core.domain.models.Post
import ru.nyxsed.postscan.core.domain.models.VkApiException
import ru.nyxsed.postscan.core.domain.repository.DbRepository
import ru.nyxsed.postscan.core.domain.repository.VkRepository
import ru.nyxsed.postscan.core.domain.util.ConnectionChecker
import ru.nyxsed.postscan.core.domain.util.ErrorLog
import ru.nyxsed.postscan.core.domain.util.LikeCheckMarks
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DeleteLikedPostsUseCaseTest {

    private val vkRepository = mockk<VkRepository>()
    private val dbRepository = mockk<DbRepository>(relaxed = true)
    private val marks = InMemoryMarks()
    private val errorLog = mockk<ErrorLog>(relaxed = true)
    private val connectionChecker = mockk<ConnectionChecker> {
        coEvery { isTokenValid() } returns true
        coEvery { renewToken(any()) } returns true
    }
    private val useCase = DeleteLikedPostsUseCase(vkRepository, dbRepository, marks, errorLog, connectionChecker)

    private class InMemoryMarks : LikeCheckMarks {
        val values = mutableSetOf<String>()

        override fun read(groupId: Long): Set<String> = values.toSet()

        override fun add(groupId: Long, marks: Collection<String>) {
            values.addAll(marks)
        }

        override fun clear(groupId: Long) = values.clear()
    }

    private var progress = LikedCleanupProgress()

    private fun photo(id: Long, type: String = "photo") = Content(id, -1, type, "", "", "", "")

    private fun post(id: Long, vararg content: Content) =
        Post(id, -1, "group", "", 0, "", content.toList(), isLiked = false, haveReposts = false)

    @BeforeEach
    fun setup() {
        every { vkRepository.getAccessToken() } returns "token"
        coEvery { vkRepository.getPostLikes(any(), any()) } returns emptyMap()
        // по умолчанию photos.getById ни о чём не отвечает, и всё проверяется через likes.isLiked
        coEvery { vkRepository.getPhotoLikes(any(), any()) } returns emptyMap()
    }

    /** photos.getById отвечает обо всех фото, кроме [hidden]; пачку с фото из [forbidden] отклоняет */
    private fun answerPhotos(
        liked: Set<Long> = emptySet(),
        hidden: Set<Long> = emptySet(),
        forbidden: Set<Long> = emptySet(),
    ) {
        coEvery { vkRepository.getPhotoLikes(any(), any()) } answers {
            val photos = firstArg<List<LikeTarget>>()
            if (photos.any { it.itemId in forbidden }) throw VkApiException(200, "Access denied")
            photos.filter { it.itemId !in hidden }.associateWith { it.itemId in liked }
        }
    }

    @Test
    fun `should check photos in bulk and leave the rest to likes isLiked`() = runTest {
        val likedPost = post(1, photo(10))
        val pictures = (20L..170L).map { photo(it) }
        coEvery { dbRepository.getPosts(0) } returns
            listOf(likedPost, post(2, *pictures.toTypedArray(), photo(500, type = "video")))
        answerPhotos(liked = setOf(10), hidden = setOf(25))
        val requested = mutableListOf<Long>()
        coEvery { vkRepository.areContentsLiked(any(), any()) } answers {
            val targets = firstArg<List<LikeTarget>>()
            requested.addAll(targets.map { it.itemId })
            LikesBatch(targets.map { false }, emptyList())
        }

        run()

        assertEquals(listOf(25L, 500L), requested)
        coVerify(exactly = 2) { vkRepository.getPhotoLikes(any(), any()) }
        coVerify(exactly = 1) { dbRepository.deletePost(likedPost) }
        assertEquals(LikedCleanupProgress(done = 155, total = 155, deleted = 1), progress)
    }

    @Test
    fun `should split a rejected batch to find the closed photo`() = runTest {
        val pictures = (1L..100L).map { photo(it) }
        coEvery { dbRepository.getPosts(0) } returns listOf(post(1, *pictures.toTypedArray()))
        answerPhotos(forbidden = setOf(37))
        val requested = mutableListOf<Long>()
        coEvery { vkRepository.areContentsLiked(any(), any()) } answers {
            val targets = firstArg<List<LikeTarget>>()
            requested.addAll(targets.map { it.itemId })
            LikesBatch(targets.map { false }, emptyList())
        }

        run()

        assertEquals(listOf(37L), requested)
        assertEquals(LikedCleanupProgress(done = 101, total = 101), progress)
    }

    @Test
    fun `should give up on photos getById when it is not allowed`() = runTest {
        val pictures = (1L..300L).map { photo(it) }
        coEvery { dbRepository.getPosts(0) } returns listOf(post(1, *pictures.toTypedArray()))
        coEvery { vkRepository.getPhotoLikes(any(), any()) } throws VkApiException(15, "Access denied")
        answerBatches()

        run()
        marks.values.clear()
        run()

        coVerify(exactly = DeleteLikedPostsUseCase.MAX_PHOTO_FAILURES) {
            vkRepository.getPhotoLikes(any(), any())
        }
        coVerify(exactly = 24) { vkRepository.areContentsLiked(any(), any()) }
        verify(exactly = 1) { errorLog.add(any()) }
    }

    @Test
    fun `should not fall back to likes isLiked when photos getById is limited`() = runTest {
        coEvery { dbRepository.getPosts(0) } returns listOf(post(1, photo(10)))
        coEvery { vkRepository.getPhotoLikes(any(), any()) } throws VkApiException(29, "Rate limit reached")

        val error = assertFailsWith<VkApiException> { run() }

        assertEquals("photos.getById", error.method)
        coVerify(exactly = 0) { vkRepository.areContentsLiked(any(), any()) }
    }

    /** Отвечает на пачки: лайк стоит на объектах из [likedIds] */
    private fun answerBatches(vararg likedIds: Long) {
        coEvery { vkRepository.areContentsLiked(any(), any()) } answers {
            val targets = firstArg<List<LikeTarget>>()
            LikesBatch(targets.map { it.itemId in likedIds }, emptyList())
        }
    }

    private suspend fun run() {
        useCase(groupId = 0) { progress = it }
    }

    @Test
    fun `should delete posts liked themselves or having a liked picture`() = runTest {
        val likedPost = post(1, photo(10))
        val withLikedPicture = post(2, photo(20), photo(21))
        val notLiked = post(3, photo(30))
        coEvery { dbRepository.getPosts(0) } returns listOf(likedPost, withLikedPicture, notLiked)
        coEvery { vkRepository.getPostLikes(any(), any()) } returns mapOf((-1L to 1L) to true)
        answerBatches(21)

        run()

        coVerify(exactly = 1) { dbRepository.deletePost(likedPost) }
        coVerify(exactly = 1) { dbRepository.deletePost(withLikedPicture) }
        coVerify(exactly = 0) { dbRepository.deletePost(notLiked) }
        // вложения уже удалённого поста не запрашиваются
        coVerify { vkRepository.areContentsLiked(match { targets -> targets.none { it.itemId == 10L } }, any()) }
        assertEquals(LikedCleanupProgress(done = 7, total = 7, deleted = 2, unchecked = 0), progress)
    }

    @Test
    fun `should send no more than 25 checks in a request and skip documents`() = runTest {
        val pictures = (1L..60L).map { photo(it) } + photo(100, type = "doc")
        coEvery { dbRepository.getPosts(0) } returns listOf(post(1, *pictures.toTypedArray()))
        val sizes = mutableListOf<Int>()
        coEvery { vkRepository.areContentsLiked(any(), any()) } answers {
            val targets = firstArg<List<LikeTarget>>()
            sizes.add(targets.size)
            LikesBatch(targets.map { false }, emptyList())
        }

        run()

        assertEquals(listOf(25, 25, 10), sizes)
        coVerify(exactly = 0) { dbRepository.deletePost(any()) }
    }

    @Test
    fun `should repeat only the checks rejected as too frequent`() = runTest {
        val first = post(1, photo(10))
        val second = post(2, photo(20))
        coEvery { dbRepository.getPosts(0) } returns listOf(first, second)
        coEvery { vkRepository.areContentsLiked(any(), any()) } returnsMany listOf(
            LikesBatch(listOf(false, null), listOf(6)),
            LikesBatch(listOf(true), emptyList()),
        )

        run()

        coVerify { vkRepository.areContentsLiked(listOf(LikeTarget("photo", -1, 20)), any()) }
        coVerify(exactly = 1) { dbRepository.deletePost(second) }
        coVerify(exactly = 0) { dbRepository.deletePost(first) }
    }

    @Test
    fun `should stop at a flood control error but keep what was found`() = runTest {
        val first = post(1, photo(10))
        val second = post(2, photo(20))
        coEvery { dbRepository.getPosts(0) } returns listOf(first, second)
        coEvery { vkRepository.areContentsLiked(any(), any()) } returns LikesBatch(listOf(true, null), listOf(9))

        assertFailsWith<VkApiException> { run() }

        coVerify(exactly = 1) { dbRepository.deletePost(first) }
        coVerify(exactly = 0) { dbRepository.deletePost(second) }
        coVerify(exactly = 1) { vkRepository.areContentsLiked(any(), any()) }
    }

    @Test
    fun `should keep checking posts and photos when likes isLiked is exhausted`() = runTest {
        val video = photo(500, type = "video")
        coEvery { dbRepository.getPosts(1) } returns listOf(post(1, video))
        val likedPhotoPost = post(2, photo(20))
        coEvery { dbRepository.getPosts(2) } returns listOf(likedPhotoPost, post(3, photo(600, type = "video")))
        answerPhotos(liked = setOf(20))
        coEvery { vkRepository.areContentsLiked(any(), any()) } returns
            LikesBatch(listOf(null), listOf(29), mapOf(29 to "Rate limit reached"))

        val first = useCase(groupId = 1) { progress = it }
        assertEquals(LikedCleanupProgress(done = 1, total = 2, postponed = 1), progress)
        val second = useCase(groupId = 2) { progress = it }

        assertEquals("Rate limit reached", first?.message)
        assertEquals("Rate limit reached", second?.message)
        assertEquals(LikedCleanupProgress(done = 3, total = 4, deleted = 1, postponed = 1), progress)
        coVerify(exactly = 1) { dbRepository.deletePost(likedPhotoPost) }
        coVerify(exactly = 1) { vkRepository.areContentsLiked(any(), any()) }
        coVerify(exactly = 2) { vkRepository.getPostLikes(any(), any()) }
        // отложенное не отмечено проверенным
        assertEquals(false, "video:-1_500" in marks.values)
    }

    @Test
    fun `should continue after a limit error without repeating checks`() = runTest {
        val pictures = (1L..30L).map { photo(it) }
        coEvery { dbRepository.getPosts(0) } returns listOf(post(1, *pictures.toTypedArray()))
        coEvery { vkRepository.areContentsLiked(any(), any()) } answers {
            val targets = firstArg<List<LikeTarget>>()
            if (targets.size == 25) {
                LikesBatch(targets.map { false }, emptyList())
            } else {
                LikesBatch(targets.map { null }, listOf(9), mapOf(9 to "Flood control"))
            }
        }

        val error = assertFailsWith<VkApiException> { run() }
        assertEquals("Flood control", error.message)

        val requested = mutableListOf<Long>()
        coEvery { vkRepository.areContentsLiked(any(), any()) } answers {
            val targets = firstArg<List<LikeTarget>>()
            requested.addAll(targets.map { it.itemId })
            LikesBatch(targets.map { false }, emptyList())
        }
        run()

        assertEquals((26L..30L).toList(), requested)
        // пост уже проверен, и второй раз wall.getById не вызывается
        coVerify(exactly = 1) { vkRepository.getPostLikes(any(), any()) }
        assertEquals(LikedCleanupProgress(done = 31, total = 31), progress)
    }

    @Test
    fun `should renew a rejected token and repeat the request`() = runTest {
        val liked = post(1)
        coEvery { dbRepository.getPosts(0) } returns listOf(liked)
        coEvery { vkRepository.getPostLikes(any(), any()) } throws
            VkApiException(5, "access_token has expired") andThen mapOf((-1L to 1L) to true)

        run()

        coVerify(exactly = 1) { connectionChecker.renewToken("token") }
        coVerify(exactly = 1) { dbRepository.deletePost(liked) }
    }

    @Test
    fun `should give up when the renewed token is rejected too`() = runTest {
        coEvery { dbRepository.getPosts(0) } returns listOf(post(1))
        coEvery { vkRepository.getPostLikes(any(), any()) } throws VkApiException(5, "authorization failed")

        val error = assertFailsWith<VkApiException> { run() }

        assertEquals(5, error.code)
        coVerify(exactly = 2) { vkRepository.getPostLikes(any(), any()) }
    }

    @Test
    fun `should pause before every request`() = runTest {
        coEvery { dbRepository.getPosts(0) } returns listOf(post(1, photo(10)))
        answerBatches()

        run()

        // wall.getById и photos.getById, затем execute
        assertEquals(
            2 * DeleteLikedPostsUseCase.REQUEST_PAUSE_MS + DeleteLikedPostsUseCase.EXECUTE_PAUSE_MS,
            testScheduler.currentTime,
        )
    }

    @Test
    fun `should check one by one when execute is unavailable`() = runTest {
        val first = post(1, photo(10))
        val second = post(2, photo(20))
        coEvery { dbRepository.getPosts(0) } returns listOf(first, second)
        coEvery { vkRepository.areContentsLiked(any(), any()) } throws VkApiException(15, "Access denied")
        coEvery { vkRepository.isContentLiked(any(), 10, any(), any()) } throws VkApiException(15, "Private")
        coEvery { vkRepository.isContentLiked(any(), 20, any(), any()) } returns true

        run()

        coVerify(exactly = 1) { vkRepository.areContentsLiked(any(), any()) }
        coVerify(exactly = 1) { dbRepository.deletePost(second) }
        coVerify(exactly = 0) { dbRepository.deletePost(first) }
        assertEquals(1, progress.unchecked)
    }
}
