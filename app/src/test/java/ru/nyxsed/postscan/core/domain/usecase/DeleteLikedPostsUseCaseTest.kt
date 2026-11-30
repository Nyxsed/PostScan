package ru.nyxsed.postscan.core.domain.usecase

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.nyxsed.postscan.core.data.mapper.VkMapper
import ru.nyxsed.postscan.core.data.models.response.newsfeedget.WallGetResponse
import ru.nyxsed.postscan.core.domain.models.Content
import ru.nyxsed.postscan.core.domain.models.LikeTarget
import ru.nyxsed.postscan.core.domain.models.LikesBatch
import ru.nyxsed.postscan.core.domain.models.Post
import ru.nyxsed.postscan.core.domain.models.VkApiException
import ru.nyxsed.postscan.core.domain.repository.DbRepository
import ru.nyxsed.postscan.core.domain.repository.VkRepository
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DeleteLikedPostsUseCaseTest {

    private val vkRepository = mockk<VkRepository>()
    private val dbRepository = mockk<DbRepository>(relaxed = true)
    private val mapper = mockk<VkMapper>()
    private val useCase = DeleteLikedPostsUseCase(vkRepository, dbRepository, mapper)

    private var progress = LikedCleanupProgress()

    private fun photo(id: Long, type: String = "photo") = Content(id, -1, type, "", "", "", "")

    private fun post(id: Long, vararg content: Content) =
        Post(id, -1, "group", "", 0, "", content.toList(), isLiked = false, haveReposts = false)

    @BeforeEach
    fun setup() {
        every { vkRepository.getAccessToken() } returns "token"
        coEvery { vkRepository.wallGetPostsById(any(), any()) } returns WallGetResponse(null, null)
        every { mapper.mapWallGetResponseToLikes(any()) } returns emptyMap()
    }

    /** Отвечает на пачки: лайк стоит на объектах из [likedIds] */
    private fun answerBatches(vararg likedIds: Long) {
        coEvery { vkRepository.areContentsLiked(any(), any()) } answers {
            val targets = firstArg<List<LikeTarget>>()
            LikesBatch(targets.map { it.itemId in likedIds }, emptyList())
        }
    }

    private suspend fun run() = useCase(groupId = 0) { progress = it }

    @Test
    fun `should delete posts liked themselves or having a liked picture`() = runTest {
        val likedPost = post(1, photo(10))
        val withLikedPicture = post(2, photo(20), photo(21))
        val notLiked = post(3, photo(30))
        coEvery { dbRepository.getPosts(0) } returns listOf(likedPost, withLikedPicture, notLiked)
        every { mapper.mapWallGetResponseToLikes(any()) } returns mapOf((-1L to 1L) to true)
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
    fun `should stop at a limit error but keep what was found`() = runTest {
        val first = post(1, photo(10))
        val second = post(2, photo(20))
        coEvery { dbRepository.getPosts(0) } returns listOf(first, second)
        coEvery { vkRepository.areContentsLiked(any(), any()) } returns LikesBatch(listOf(true, null), listOf(29))

        assertFailsWith<VkApiException> { run() }

        coVerify(exactly = 1) { dbRepository.deletePost(first) }
        coVerify(exactly = 0) { dbRepository.deletePost(second) }
        coVerify(exactly = 1) { vkRepository.areContentsLiked(any(), any()) }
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
