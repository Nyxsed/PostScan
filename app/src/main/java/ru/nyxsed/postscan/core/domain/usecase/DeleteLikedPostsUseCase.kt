package ru.nyxsed.postscan.core.domain.usecase

import kotlinx.coroutines.delay
import ru.nyxsed.postscan.core.data.mapper.VkMapper
import ru.nyxsed.postscan.core.domain.models.LikeTarget
import ru.nyxsed.postscan.core.domain.models.LikesBatch
import ru.nyxsed.postscan.core.domain.models.Post
import ru.nyxsed.postscan.core.domain.models.VkApiException
import ru.nyxsed.postscan.core.domain.models.toLikeTarget
import ru.nyxsed.postscan.core.domain.repository.DbRepository
import ru.nyxsed.postscan.core.domain.repository.VkRepository

/**
 * @param done сколько проверок сделано из [total]: посты плюс разные вложения
 * @param deleted сколько постов удалено
 * @param unchecked сколько вложений VK не дал проверить, их посты остаются
 */
data class LikedCleanupProgress(
    val done: Int = 0,
    val total: Int = 0,
    val deleted: Int = 0,
    val unchecked: Int = 0,
)

/**
 * Удаляет посты, на которых или хотя бы на одном вложении которых стоит лайк.
 * Пост удаляется, только если VK подтвердил лайк, и сразу, поэтому прерванный проход не пропадает.
 *
 * Сначала посты проверяются по 100 через wall.getById, затем вложения оставшихся постов
 * по 25 через execute. Если execute недоступен, вложения проверяются по одному
 */
class DeleteLikedPostsUseCase(
    private val vkRepository: VkRepository,
    private val dbRepository: DbRepository,
    private val mapper: VkMapper,
) {
    companion object {
        const val POSTS_PER_REQUEST = 100
        const val CALLS_PER_EXECUTE = 25

        /** Паузы перед повторами после ошибки о слишком частых запросах */
        private val RETRY_DELAYS = listOf(1_000L, 3_000L, 10_000L)

        const val TOO_MANY_REQUESTS = 6

        /** Flood control, капча и суточный лимит метода: повторять нельзя, иначе ограничат надольше */
        val LIMIT_ERRORS = setOf(9, 14, 29)

        // неизвестный метод и отказ в доступе к самому execute
        private val EXECUTE_UNAVAILABLE = setOf(3, 7, 15, 23, 27, 28)

        // объект удалён или закрыт настройками приватности
        private val OBJECT_UNAVAILABLE = setOf(15, 18, 30, 100, 200, 204)
    }

    /**
     * @param groupId id группы, 0 - все группы
     */
    suspend operator fun invoke(groupId: Long, onProgress: (LikedCleanupProgress) -> Unit) {
        Pass(onProgress).run(dbRepository.getPosts(groupId))
    }

    private inner class Pass(private val onProgress: (LikedCleanupProgress) -> Unit) {
        private var progress = LikedCleanupProgress()
        private val deletedPosts = mutableSetOf<Pair<Long, Long>>()
        private var useExecute = true

        suspend fun run(posts: List<Post>) {
            // одно вложение может быть в нескольких постах, например при репостах
            val owners = LinkedHashMap<LikeTarget, MutableList<Post>>()
            posts.forEach { post ->
                post.content.mapNotNull { it.toLikeTarget() }.distinct().forEach { target ->
                    owners.getOrPut(target) { mutableListOf() }.add(post)
                }
            }
            report(progress.copy(total = posts.size + owners.size))

            checkPosts(posts)
            checkContents(owners)
        }

        private fun report(value: LikedCleanupProgress) {
            progress = value
            onProgress(value)
        }

        private suspend fun delete(post: Post) {
            if (!deletedPosts.add(post.ownerId to post.postId)) return
            dbRepository.deletePost(post)
            report(progress.copy(deleted = progress.deleted + 1))
        }

        private suspend fun checkPosts(posts: List<Post>) {
            posts.chunked(POSTS_PER_REQUEST).forEach { chunk ->
                val response = request {
                    val result = vkRepository.wallGetPostsById(
                        posts = chunk.joinToString(",") { "${it.ownerId}_${it.postId}" },
                        token = vkRepository.getAccessToken(),
                    )
                    result.error?.let { throw VkApiException(it.errorCode, it.errorMsg) }
                    result
                }
                val liked = mapper.mapWallGetResponseToLikes(response)
                chunk.filter { liked[it.ownerId to it.postId] == true }.forEach { delete(it) }
                report(progress.copy(done = progress.done + chunk.size))
            }
        }

        private suspend fun checkContents(owners: Map<LikeTarget, List<Post>>) {
            val queue = ArrayDeque(owners.keys)
            while (queue.isNotEmpty()) {
                val batch = mutableListOf<LikeTarget>()
                var skipped = 0
                val limit = if (useExecute) CALLS_PER_EXECUTE else 1
                while (batch.size < limit && queue.isNotEmpty()) {
                    val target = queue.removeFirst()
                    // если все посты с этим вложением уже удалены, проверять его незачем
                    val isNeeded = owners.getValue(target).any { (it.ownerId to it.postId) !in deletedPosts }
                    if (isNeeded) batch.add(target) else skipped++
                }
                if (skipped > 0) report(progress.copy(done = progress.done + skipped))
                if (batch.isEmpty()) continue

                if (useExecute) checkBatch(batch, owners) else checkSingle(batch.single(), owners)
            }
        }

        private suspend fun checkBatch(batch: List<LikeTarget>, owners: Map<LikeTarget, List<Post>>) {
            var pending = batch
            var attempt = 0
            while (pending.isNotEmpty()) {
                val result: LikesBatch = try {
                    request { vkRepository.areContentsLiked(pending, vkRepository.getAccessToken()) }
                } catch (e: VkApiException) {
                    if (e.code !in EXECUTE_UNAVAILABLE) throw e
                    useExecute = false
                    pending.forEach { checkSingle(it, owners) }
                    return
                }

                val answers = pending.zip(result.liked)
                answers.filter { it.second == true }.forEach { (target, _) ->
                    owners.getValue(target).forEach { delete(it) }
                }
                report(progress.copy(done = progress.done + answers.count { it.second != null }))

                result.errorCodes.firstOrNull { it in LIMIT_ERRORS }?.let {
                    throw VkApiException(it, "VK request limit, error $it")
                }

                pending = answers.filter { it.second == null }.map { it.first }
                if (TOO_MANY_REQUESTS !in result.errorCodes) break
                if (attempt == RETRY_DELAYS.size) {
                    throw VkApiException(TOO_MANY_REQUESTS, "Too many requests per second")
                }
                delay(RETRY_DELAYS[attempt++])
            }
            // остальные ошибки относятся к самим вложениям
            if (pending.isNotEmpty()) {
                report(
                    progress.copy(
                        done = progress.done + pending.size,
                        unchecked = progress.unchecked + pending.size,
                    )
                )
            }
        }

        private suspend fun checkSingle(target: LikeTarget, owners: Map<LikeTarget, List<Post>>) {
            var unchecked = 0
            try {
                val isLiked = request {
                    vkRepository.isContentLiked(
                        ownerId = target.ownerId,
                        itemId = target.itemId,
                        type = target.type,
                        token = vkRepository.getAccessToken(),
                    )
                }
                if (isLiked) owners.getValue(target).forEach { delete(it) }
            } catch (e: VkApiException) {
                if (e.code !in OBJECT_UNAVAILABLE) throw e
                unchecked = 1
            }
            report(progress.copy(done = progress.done + 1, unchecked = progress.unchecked + unchecked))
        }

        /** Запрос с повторами, если VK всё же ответил, что запросы слишком частые */
        private suspend fun <T> request(block: suspend () -> T): T {
            var attempt = 0
            while (true) {
                try {
                    return block()
                } catch (e: VkApiException) {
                    if (e.code != TOO_MANY_REQUESTS || attempt == RETRY_DELAYS.size) throw e
                    delay(RETRY_DELAYS[attempt++])
                }
            }
        }
    }
}
