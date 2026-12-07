package ru.nyxsed.postscan.core.domain.usecase

import kotlinx.coroutines.delay
import ru.nyxsed.postscan.core.domain.models.LikeTarget
import ru.nyxsed.postscan.core.domain.models.LikesBatch
import ru.nyxsed.postscan.core.domain.models.Post
import ru.nyxsed.postscan.core.domain.models.VkApiException
import ru.nyxsed.postscan.core.domain.models.toLikeTarget
import ru.nyxsed.postscan.core.domain.repository.DbRepository
import ru.nyxsed.postscan.core.domain.repository.VkRepository
import ru.nyxsed.postscan.core.domain.util.ConnectionChecker
import ru.nyxsed.postscan.core.domain.util.ErrorLog
import ru.nyxsed.postscan.core.domain.util.LikeCheckMarks

/**
 * @param done сколько проверок сделано из [total]: посты плюс разные вложения
 * @param deleted сколько постов удалено
 * @param unchecked сколько вложений VK не дал проверить, их посты остаются
 * @param postponed сколько вложений отложено из-за исчерпанного лимита likes.isLiked, в [done] они не входят
 */
data class LikedCleanupProgress(
    val done: Int = 0,
    val total: Int = 0,
    val deleted: Int = 0,
    val unchecked: Int = 0,
    val postponed: Int = 0,
)

/**
 * Удаляет посты, на которых или хотя бы на одном вложении которых стоит лайк.
 * Пост удаляется, только если VK подтвердил лайк, и сразу, поэтому прерванный проход не пропадает.
 *
 * Сначала посты проверяются по 100 через wall.getById, затем фото оставшихся постов по 100
 * через photos.getById. Видео и фото, о которых этот метод не ответил, проверяются через likes.isLiked
 * по 25 в execute, а если execute недоступен - по одному. Так лимит likes.isLiked расходуется меньше.
 *
 * Когда лимит likes.isLiked исчерпан, эти проверки откладываются, а посты и фото проверяются дальше.
 *
 * Перед каждым запросом выдерживается пауза, чтобы VK не ограничил запросы. Проверенное без лайков
 * запоминается, поэтому после остановки проверяется только остаток
 */
class DeleteLikedPostsUseCase(
    private val vkRepository: VkRepository,
    private val dbRepository: DbRepository,
    private val checkMarks: LikeCheckMarks,
    private val errorLog: ErrorLog,
    private val connectionChecker: ConnectionChecker,
) {
    companion object {
        const val POSTS_PER_REQUEST = 100
        const val PHOTOS_PER_REQUEST = 100

        /** После стольких отказов photos.getById подряд считается, что метод нам недоступен */
        const val MAX_PHOTO_FAILURES = 10

        // неизвестный метод и отсутствие прав на него
        private val PHOTOS_UNAVAILABLE = setOf(3, 7, 23, 27, 28)
        const val CALLS_PER_EXECUTE = 25

        /** Пауза перед execute: в нём до [CALLS_PER_EXECUTE] вызовов likes.isLiked */
        const val EXECUTE_PAUSE_MS = 5_000L

        /** Пауза перед остальными запросами проверки */
        const val REQUEST_PAUSE_MS = 2_000L

        // ошибка вызова внутри пачки, а не самого execute
        private const val BATCH_METHOD = "execute/likes.isLiked"

        /** Паузы перед повторами после ошибки о слишком частых запросах */
        private val RETRY_DELAYS = listOf(1_000L, 3_000L, 10_000L)

        const val TOO_MANY_REQUESTS = 6

        private const val AUTH_ERROR = 5

        /** Исчерпано количество вызовов метода. На другие методы это не распространяется */
        const val RATE_LIMIT = 29

        /** Flood control, капча и суточный лимит метода: повторять нельзя, иначе ограничат надольше */
        val LIMIT_ERRORS = setOf(9, 14, 29)

        // неизвестный метод и отказ в доступе к самому execute
        private val EXECUTE_UNAVAILABLE = setOf(3, 7, 15, 23, 27, 28)

        // объект удалён или закрыт настройками приватности
        private val OBJECT_UNAVAILABLE = setOf(15, 18, 30, 100, 200, 204)
    }

    // на всю задачу, чтобы не повторять отказанные запросы в каждой группе
    private var usePhotosMethod = true

    // тоже на всю задачу: после этой ошибки likes.isLiked больше не вызывается
    private var likesLimit: VkApiException? = null

    /**
     * @param groupId id группы, 0 - все группы
     * @return ошибка лимита likes.isLiked, если из-за неё часть проверок отложена, иначе null
     */
    suspend operator fun invoke(groupId: Long, onProgress: (LikedCleanupProgress) -> Unit): VkApiException? {
        val pass = Pass(groupId, onProgress)
        pass.run(dbRepository.getPosts(groupId))
        return likesLimit.takeIf { pass.hasPostponed }
    }

    private fun Post.mark() = "wall:${ownerId}_$postId"

    private fun LikeTarget.mark() = "$type:${ownerId}_$itemId"

    private inner class Pass(
        private val groupId: Long,
        private val onProgress: (LikedCleanupProgress) -> Unit,
    ) {
        private var progress = LikedCleanupProgress()
        private val deletedPosts = mutableSetOf<Pair<Long, Long>>()
        private var useExecute = true

        val hasPostponed: Boolean get() = progress.postponed > 0

        suspend fun run(posts: List<Post>) {
            // одно вложение может быть в нескольких постах, например при репостах
            val owners = LinkedHashMap<LikeTarget, MutableList<Post>>()
            posts.forEach { post ->
                post.content.mapNotNull { it.toLikeTarget() }.distinct().forEach { target ->
                    owners.getOrPut(target) { mutableListOf() }.add(post)
                }
            }
            val checked = checkMarks.read(groupId)
            val uncheckedPosts = posts.filter { it.mark() !in checked }
            val uncheckedTargets = owners.keys.filter { it.mark() !in checked }
            val total = posts.size + owners.size
            report(progress.copy(total = total, done = total - uncheckedPosts.size - uncheckedTargets.size))

            checkPosts(uncheckedPosts)
            val answered = checkPhotos(uncheckedTargets.filter { it.type == "photo" }, owners)
            checkContents(uncheckedTargets.filter { it !in answered }, owners)
        }

        // если все посты с этим вложением уже удалены, проверять его незачем
        private fun isNeeded(target: LikeTarget, owners: Map<LikeTarget, List<Post>>): Boolean =
            owners.getValue(target).any { (it.ownerId to it.postId) !in deletedPosts }

        /** @return фото, проверенные через photos.getById */
        private suspend fun checkPhotos(
            photos: List<LikeTarget>,
            owners: Map<LikeTarget, List<Post>>,
        ): Set<LikeTarget> {
            val answered = mutableSetOf<LikeTarget>()
            val queue = ArrayDeque(photos.chunked(PHOTOS_PER_REQUEST))
            var failures = 0
            while (usePhotosMethod && queue.isNotEmpty()) {
                // ненужные фото пропустит и посчитает проверка через likes.isLiked
                val chunk = queue.removeFirst().filter { isNeeded(it, owners) }
                if (chunk.isEmpty()) continue

                val liked = try {
                    request("photos.getById", REQUEST_PAUSE_MS) {
                        vkRepository.getPhotoLikes(chunk, vkRepository.getAccessToken())
                    }
                } catch (e: VkApiException) {
                    if (e.code !in PHOTOS_UNAVAILABLE && e.code !in OBJECT_UNAVAILABLE) throw e
                    failures++
                    if (e.code in PHOTOS_UNAVAILABLE || failures == MAX_PHOTO_FAILURES) {
                        usePhotosMethod = false
                        errorLog.add(
                            "CLEAN_LIKED | photos.getById is unavailable, using likes.isLiked | " +
                                "VK ${e.code}: ${e.message}"
                        )
                    } else if (chunk.size > 1) {
                        // запрос могло отклонить одно закрытое фото: делим пачку, чтобы проверить остальные
                        val halves = chunk.chunked((chunk.size + 1) / 2)
                        halves.asReversed().forEach { queue.addFirst(it) }
                    }
                    continue
                }
                failures = 0

                val known = chunk.filter { it in liked }
                known.filter { liked.getValue(it) }.forEach { target ->
                    owners.getValue(target).forEach { delete(it) }
                }
                checkMarks.add(groupId, known.filter { !liked.getValue(it) }.map { it.mark() })
                answered.addAll(known)
                report(progress.copy(done = progress.done + known.size))
            }

            val missed = photos.count { it !in answered && isNeeded(it, owners) }
            if (usePhotosMethod && missed > 0) {
                errorLog.add(
                    "CLEAN_LIKED | photos.getById did not answer for $missed of ${photos.size} photos, " +
                        "using likes.isLiked for them"
                )
            }
            return answered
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
                val liked = request("wall.getById", REQUEST_PAUSE_MS) {
                    vkRepository.getPostLikes(
                        posts = chunk.joinToString(",") { "${it.ownerId}_${it.postId}" },
                        token = vkRepository.getAccessToken(),
                    )
                }
                val (likedPosts, otherPosts) = chunk.partition { liked[it.ownerId to it.postId] == true }
                likedPosts.forEach { delete(it) }
                checkMarks.add(groupId, otherPosts.map { it.mark() })
                report(progress.copy(done = progress.done + chunk.size))
            }
        }

        private suspend fun checkContents(targets: List<LikeTarget>, owners: Map<LikeTarget, List<Post>>) {
            val queue = ArrayDeque(targets)
            while (queue.isNotEmpty() && likesLimit == null) {
                val batch = mutableListOf<LikeTarget>()
                var skipped = 0
                val limit = if (useExecute) CALLS_PER_EXECUTE else 1
                while (batch.size < limit && queue.isNotEmpty()) {
                    val target = queue.removeFirst()
                    if (isNeeded(target, owners)) batch.add(target) else skipped++
                }
                if (skipped > 0) report(progress.copy(done = progress.done + skipped))
                if (batch.isEmpty()) continue

                val doneBefore = progress.done
                try {
                    if (useExecute) checkBatch(batch, owners) else checkSingle(batch.single(), owners)
                } catch (e: VkApiException) {
                    if (e.code != RATE_LIMIT) throw e
                    likesLimit = e
                    // на часть пачки VK мог успеть ответить
                    report(progress.copy(postponed = progress.postponed + batch.size - (progress.done - doneBefore)))
                }
            }
            // очередь не пуста, только если лимит исчерпан
            if (queue.isNotEmpty()) {
                val needed = queue.count { isNeeded(it, owners) }
                report(
                    progress.copy(
                        done = progress.done + queue.size - needed,
                        postponed = progress.postponed + needed,
                    )
                )
            }
        }

        private suspend fun checkBatch(batch: List<LikeTarget>, owners: Map<LikeTarget, List<Post>>) {
            var pending = batch
            var attempt = 0
            while (pending.isNotEmpty()) {
                val result: LikesBatch = try {
                    request("execute", EXECUTE_PAUSE_MS) {
                        vkRepository.areContentsLiked(pending, vkRepository.getAccessToken())
                    }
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
                checkMarks.add(groupId, answers.filter { it.second == false }.map { it.first.mark() })
                report(progress.copy(done = progress.done + answers.count { it.second != null }))

                result.errorCodes.firstOrNull { it in LIMIT_ERRORS }?.let {
                    throw VkApiException(it, result.errorMessages[it] ?: "VK request limit", BATCH_METHOD)
                }

                pending = answers.filter { it.second == null }.map { it.first }
                if (TOO_MANY_REQUESTS !in result.errorCodes) break
                if (attempt == RETRY_DELAYS.size) {
                    throw VkApiException(
                        TOO_MANY_REQUESTS,
                        result.errorMessages[TOO_MANY_REQUESTS] ?: "Too many requests per second",
                        BATCH_METHOD,
                    )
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
                val isLiked = request("likes.isLiked", REQUEST_PAUSE_MS) {
                    vkRepository.isContentLiked(
                        ownerId = target.ownerId,
                        itemId = target.itemId,
                        type = target.type,
                        token = vkRepository.getAccessToken(),
                    )
                }
                if (isLiked) {
                    owners.getValue(target).forEach { delete(it) }
                } else {
                    checkMarks.add(groupId, listOf(target.mark()))
                }
            } catch (e: VkApiException) {
                if (e.code !in OBJECT_UNAVAILABLE) throw e
                unchecked = 1
            }
            report(progress.copy(done = progress.done + 1, unchecked = progress.unchecked + unchecked))
        }

        /**
         * Запрос после паузы и с повторами, если VK всё же ответил, что запросы слишком частые.
         * Проверка одной группы может идти дольше жизни токена, поэтому он обновляется перед запросами
         */
        private suspend fun <T> request(method: String, pause: Long, block: suspend () -> T): T {
            var attempt = 0
            var isRenewed = false
            while (true) {
                delay(pause)
                // неудачу покажет сам запрос: без сети это не ошибка входа
                connectionChecker.isTokenValid()
                val token = vkRepository.getAccessToken()
                try {
                    return block()
                } catch (e: VkApiException) {
                    if (e.code == AUTH_ERROR && !isRenewed && connectionChecker.renewToken(token)) {
                        isRenewed = true
                        continue
                    }
                    if (e.code != TOO_MANY_REQUESTS || attempt == RETRY_DELAYS.size) {
                        throw VkApiException(e.code, e.message.orEmpty(), method)
                    }
                    delay(RETRY_DELAYS[attempt++])
                }
            }
        }
    }
}
