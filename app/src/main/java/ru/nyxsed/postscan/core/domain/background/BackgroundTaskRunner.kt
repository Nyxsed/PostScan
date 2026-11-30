package ru.nyxsed.postscan.core.domain.background

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import ru.nyxsed.postscan.core.domain.models.Group
import ru.nyxsed.postscan.core.domain.models.VkApiException
import ru.nyxsed.postscan.core.domain.repository.DbRepository
import ru.nyxsed.postscan.core.domain.usecase.AddPostUseCase
import ru.nyxsed.postscan.core.domain.usecase.DeleteLikedPostsUseCase
import ru.nyxsed.postscan.core.domain.usecase.GetPostsForGroupDateIntervalUseCase
import ru.nyxsed.postscan.core.domain.usecase.IsInternetAvailableUseCase
import ru.nyxsed.postscan.core.domain.usecase.IsTokenValidUseCase
import ru.nyxsed.postscan.core.domain.usecase.UpdateGroupUseCase
import ru.nyxsed.postscan.core.domain.util.GroupLoadErrors
import ru.nyxsed.postscan.features.posts.domain.usecase.GetPostsForGroupUseCase
import java.io.IOException

sealed class RunOutcome {
    data class Finished(val result: TaskResult) : RunOutcome()

    /** Пропала сеть: задачу нужно повторить позже */
    object Retry : RunOutcome()
}

/**
 * Выполняет задачу по одной группе за раз. Ошибка одной группы не останавливает остальные,
 * а ошибки, из-за которых не загрузится ни одна группа, останавливают всю задачу
 */
class BackgroundTaskRunner(
    private val dbRepository: DbRepository,
    private val getPostsForGroupUseCase: GetPostsForGroupUseCase,
    private val getPostsForGroupDateIntervalUseCase: GetPostsForGroupDateIntervalUseCase,
    private val addPostUseCase: AddPostUseCase,
    private val updateGroupUseCase: UpdateGroupUseCase,
    private val deleteLikedPostsUseCase: DeleteLikedPostsUseCase,
    private val isTokenValidUseCase: IsTokenValidUseCase,
    private val isInternetAvailableUseCase: IsInternetAvailableUseCase,
    private val groupLoadErrors: GroupLoadErrors,
    private val currentTime: () -> Long = System::currentTimeMillis,
) {
    companion object {
        /** Сколько раз подряд ждать сеть, прежде чем считать группу незагруженной */
        const val MAX_NETWORK_RETRIES = 5

        private const val AUTH_ERROR = 5
    }

    private data class Target(val groupId: Long, val name: String)

    /**
     * @param checkpoint что сделано в прошлые запуски этой же задачи
     * @param saveCheckpoint вызывается после каждого изменения, которое нельзя потерять
     */
    suspend fun run(
        task: BackgroundTask,
        checkpoint: TaskCheckpoint,
        saveCheckpoint: (TaskCheckpoint) -> Unit,
        onProgress: (TaskProgress) -> Unit,
    ): RunOutcome {
        var current = checkpoint
        var lastError = ""

        fun save(value: TaskCheckpoint) {
            current = value
            saveCheckpoint(value)
        }

        val targets = getTargets(task)
        val remaining = targets.filter { it.groupId !in current.doneGroupIds }
        val doneBefore = targets.size - remaining.size

        fun finished(outcome: TaskOutcome, message: String = "") = RunOutcome.Finished(
            TaskResult(
                type = task.type,
                outcome = outcome,
                groupCount = targets.size,
                failedGroups = current.failedGroups,
                deleted = current.deleted,
                unchecked = current.unchecked,
                message = message.ifEmpty { lastError },
            )
        )

        fun fail(groupId: Long, error: Exception) {
            lastError = error.message ?: error.javaClass.simpleName
            // отметка на карточке группы говорит об ошибке загрузки, проверки лайков она не касается
            if (task.type != TaskType.CLEAN_LIKED) groupLoadErrors.set(groupId, lastError)
            save(current.copy(doneGroupIds = current.doneGroupIds + groupId, failedGroups = current.failedGroups + 1))
        }

        for ((index, target) in remaining.withIndex()) {
            val groupIndex = doneBefore + index
            val progress = TaskProgress(
                type = task.type,
                groupName = target.name,
                groupNumber = groupIndex + 1,
                groupCount = targets.size,
                percent = groupIndex * 100 / targets.size,
                deleted = current.deleted,
            )
            onProgress(progress)

            try {
                if (!isTokenValidUseCase()) {
                    // без сети токен не обновить, и это не значит, что нужно входить заново
                    if (!isInternetAvailableUseCase()) throw IOException("No internet connection")
                    return finished(TaskOutcome.AUTH)
                }

                var unchecked = 0
                if (task.type == TaskType.CLEAN_LIKED) {
                    // удалённые считаются сразу, чтобы не потеряться при остановке посреди группы
                    val deletedBefore = current.deleted
                    var lastPercent = progress.percent
                    var lastDeleted = 0
                    deleteLikedPostsUseCase(target.groupId) { value ->
                        unchecked = value.unchecked
                        val part = if (value.total == 0) 0 else value.done * 100 / value.total
                        val percent = (groupIndex * 100 + part) / targets.size
                        // частые обновления уведомления система отбрасывает
                        if (percent == lastPercent && value.deleted == lastDeleted) {
                            return@deleteLikedPostsUseCase
                        }
                        if (value.deleted != lastDeleted) {
                            lastDeleted = value.deleted
                            save(current.copy(deleted = deletedBefore + value.deleted))
                        }
                        lastPercent = percent
                        onProgress(progress.copy(percent = percent, deleted = current.deleted))
                    }
                } else {
                    loadGroup(task, target.groupId)
                }

                if (task.type != TaskType.CLEAN_LIKED) groupLoadErrors.clear(target.groupId)
                save(
                    current.copy(
                        doneGroupIds = current.doneGroupIds + target.groupId,
                        unchecked = current.unchecked + unchecked,
                        networkFailures = 0,
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: VkApiException) {
                if (e.code == AUTH_ERROR) return finished(TaskOutcome.AUTH, e.message.orEmpty())
                if (e.isLimit()) return finished(TaskOutcome.LIMIT, e.message.orEmpty())
                fail(target.groupId, e)
            } catch (e: IOException) {
                if (current.networkFailures < MAX_NETWORK_RETRIES) {
                    save(current.copy(networkFailures = current.networkFailures + 1))
                    return RunOutcome.Retry
                }
                fail(target.groupId, e)
            } catch (e: Exception) {
                fail(target.groupId, e)
            }
        }
        return finished(TaskOutcome.COMPLETED)
    }

    private fun VkApiException.isLimit(): Boolean =
        code in DeleteLikedPostsUseCase.LIMIT_ERRORS || code == DeleteLikedPostsUseCase.TOO_MANY_REQUESTS

    private suspend fun getTargets(task: BackgroundTask): List<Target> {
        val groups = dbRepository.getGroups()
        val selected = if (task.groupId == BackgroundTask.ALL_GROUPS) {
            groups
        } else {
            groups.filter { it.groupId == task.groupId }
        }
        if (task.type != TaskType.CLEAN_LIKED) return selected.map { Target(it.groupId, it.name) }

        // проверять есть что только у групп с сохранёнными постами, даже если самой группы уже нет
        val withPosts = dbRepository.getPostCounts().first().keys
        val ids = if (task.groupId == BackgroundTask.ALL_GROUPS) {
            val known = groups.map { it.groupId }
            known.filter { it in withPosts } + withPosts.filter { it !in known }.sorted()
        } else {
            listOf(task.groupId).filter { it in withPosts }
        }
        val names = groups.associate { it.groupId to it.name }
        return ids.map { Target(it, names[it] ?: it.toString()) }
    }

    private suspend fun loadGroup(task: BackgroundTask, groupId: Long) {
        // группу могли изменить или удалить, пока задача ждала своей очереди
        val group = findGroup(groupId) ?: return
        val posts = if (task.type == TaskType.UPDATE_ALL) {
            getPostsForGroupUseCase(group)
        } else {
            getPostsForGroupDateIntervalUseCase(group, task.startDate, task.endDate)
        }
        val actualGroup = findGroup(groupId) ?: return
        addPostUseCase(posts)
        if (task.type == TaskType.UPDATE_ALL) {
            updateGroupUseCase(actualGroup.copy(lastFetchDate = currentTime()))
        }
    }

    private suspend fun findGroup(groupId: Long): Group? =
        dbRepository.getGroups().firstOrNull { it.groupId == groupId }
}
