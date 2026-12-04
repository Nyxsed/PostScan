package ru.nyxsed.postscan.core.domain.background

import kotlinx.coroutines.CancellationException
import ru.nyxsed.postscan.core.domain.models.Group
import ru.nyxsed.postscan.core.domain.models.VkApiException
import ru.nyxsed.postscan.core.domain.repository.DbRepository
import ru.nyxsed.postscan.core.domain.usecase.AddPostUseCase
import ru.nyxsed.postscan.core.domain.usecase.GetPostsForGroupDateIntervalUseCase
import ru.nyxsed.postscan.core.domain.usecase.IsInternetAvailableUseCase
import ru.nyxsed.postscan.core.domain.usecase.IsTokenValidUseCase
import ru.nyxsed.postscan.core.domain.usecase.UpdateGroupUseCase
import ru.nyxsed.postscan.core.domain.util.ErrorLog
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
    private val isTokenValidUseCase: IsTokenValidUseCase,
    private val isInternetAvailableUseCase: IsInternetAvailableUseCase,
    private val groupLoadErrors: GroupLoadErrors,
    private val errorLog: ErrorLog,
    private val currentTime: () -> Long = System::currentTimeMillis,
) {
    companion object {
        /** Сколько раз подряд ждать сеть, прежде чем считать группу незагруженной */
        const val MAX_NETWORK_RETRIES = 5

        private const val AUTH_ERROR = 5

        /** Слишком частые запросы, флуд-контроль и исчерпанный лимит метода */
        private val LIMIT_ERRORS = setOf(6, 9, 14, 29)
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
                message = message.ifEmpty { lastError },
            )
        )

        fun fail(groupId: Long, error: Exception) {
            lastError = error.message ?: error.javaClass.simpleName
            groupLoadErrors.set(groupId, lastError)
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
            )
            onProgress(progress)

            fun log(error: Exception) {
                val description = if (error is VkApiException) {
                    "VK ${error.code} ${error.method.orEmpty()}: ${error.message}"
                } else {
                    "${error.javaClass.simpleName}: ${error.message}"
                }
                errorLog.add(
                    "${task.type} | group ${groupIndex + 1}/${targets.size} \"${target.name}\" | $description"
                )
            }

            try {
                if (!isTokenValidUseCase()) {
                    // без сети токен не обновить, и это не значит, что нужно входить заново
                    if (!isInternetAvailableUseCase()) throw IOException("No internet connection")
                    return finished(TaskOutcome.AUTH)
                }

                loadGroup(task, target.groupId)
                groupLoadErrors.clear(target.groupId)
                save(
                    current.copy(
                        doneGroupIds = current.doneGroupIds + target.groupId,
                        networkFailures = 0,
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: VkApiException) {
                log(e)
                if (e.code == AUTH_ERROR) return finished(TaskOutcome.AUTH, e.message.orEmpty())
                if (e.code in LIMIT_ERRORS) return finished(TaskOutcome.LIMIT, e.describe())
                fail(target.groupId, e)
            } catch (e: IOException) {
                if (current.networkFailures < MAX_NETWORK_RETRIES) {
                    save(current.copy(networkFailures = current.networkFailures + 1))
                    return RunOutcome.Retry
                }
                log(e)
                fail(target.groupId, e)
            } catch (e: Exception) {
                log(e)
                fail(target.groupId, e)
            }
        }
        return finished(TaskOutcome.COMPLETED)
    }

    private fun VkApiException.describe(): String = "$code: ${message.orEmpty()}"

    private suspend fun getTargets(task: BackgroundTask): List<Target> {
        val groups = dbRepository.getGroups()
        val selected = if (task.groupId == BackgroundTask.ALL_GROUPS) {
            groups
        } else {
            groups.filter { it.groupId == task.groupId }
        }
        return selected.map { Target(it.groupId, it.name) }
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
