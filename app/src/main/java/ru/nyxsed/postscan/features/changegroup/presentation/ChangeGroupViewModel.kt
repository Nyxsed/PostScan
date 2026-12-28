package ru.nyxsed.postscan.features.changegroup.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.core.domain.background.BackgroundTask
import ru.nyxsed.postscan.core.domain.background.BackgroundTasks
import ru.nyxsed.postscan.core.domain.background.TaskType
import ru.nyxsed.postscan.core.domain.models.Group
import ru.nyxsed.postscan.core.domain.models.SettingKey
import ru.nyxsed.postscan.core.domain.usecase.DeleteGroupPostsUseCase
import ru.nyxsed.postscan.core.domain.usecase.GetResourceUseCase
import ru.nyxsed.postscan.core.domain.usecase.GetSettingBooleanFlowUseCase
import ru.nyxsed.postscan.core.domain.usecase.IsInternetAvailableUseCase
import ru.nyxsed.postscan.core.domain.usecase.IsTokenValidUseCase
import ru.nyxsed.postscan.core.domain.usecase.SetGroupKeepViewedPostsUseCase
import ru.nyxsed.postscan.core.domain.usecase.SetGroupLastFetchDateUseCase
import ru.nyxsed.postscan.core.domain.usecase.SetGroupNameUseCase
import ru.nyxsed.postscan.core.event.UiEvent
import ru.nyxsed.postscan.core.util.Constants.VK_URL
import ru.nyxsed.postscan.core.util.Constants.isValidDate
import ru.nyxsed.postscan.core.util.Constants.toDateEndLong
import ru.nyxsed.postscan.core.util.Constants.toDateLong
import ru.nyxsed.postscan.core.util.Constants.toStringDate
import ru.nyxsed.postscan.features.login.presentation.LoginScreen
import ru.nyxsed.postscan.features.posts.domain.usecase.GetPostCountsUseCase

class ChangeGroupViewModel(
    private val group: Group,
    private val getResourceUseCase: GetResourceUseCase,
    private val isInternetAvailableUseCase: IsInternetAvailableUseCase,
    private val deleteGroupPostsUseCase: DeleteGroupPostsUseCase,
    private val setGroupNameUseCase: SetGroupNameUseCase,
    private val setGroupLastFetchDateUseCase: SetGroupLastFetchDateUseCase,
    private val setGroupKeepViewedPostsUseCase: SetGroupKeepViewedPostsUseCase,
    private val backgroundTasks: BackgroundTasks,
    private val getSettingBooleanFlowUseCase: GetSettingBooleanFlowUseCase,
    private val isTokenValidUseCase: IsTokenValidUseCase,
    private val getPostCountsUseCase: GetPostCountsUseCase,
) : ViewModel() {

    private val _uiEventFlow = MutableSharedFlow<UiEvent>(replay = 0, extraBufferCapacity = 1)
    val uiEventFlow: SharedFlow<UiEvent> = _uiEventFlow.asSharedFlow()

    private val _state = MutableStateFlow(ChangeGroupState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            getPostCountsUseCase().collect { counts ->
                _state.update { it.copy(postCount = counts[group.groupId] ?: 0) }
            }
        }
        viewModelScope.launch {
            getSettingBooleanFlowUseCase(SettingKey.NOT_LOAD_LIKED_POSTS)
                .distinctUntilChanged()
                .collect { setting ->
                    _state.update { it.copy(canDeleteLiked = setting) }
                }
        }
        viewModelScope.launch {
            backgroundTasks.state.collect { tasks ->
                _state.update { it.copy(tasks = tasks) }
            }
        }
        viewModelScope.launch {
            _state.update {
                it.copy(
                    groupId = group.groupId,
                    groupName = group.name,
                    screenName = group.screenName,
                    avatarUrl = group.avatarUrl,
                    lastFetchDate = group.lastFetchDate.toStringDate().replace(".", ""),
                    keepViewedPosts = group.keepViewedPosts,
                )
            }
        }
    }

    fun processIntent(changeGroupIntent: ChangeGroupIntent) {
        viewModelScope.launch {
            when (changeGroupIntent) {
                ChangeGroupIntent.ToggleDeleteDialog -> _state.update { it.copy(showDeleteDialog = !it.showDeleteDialog) }
                ChangeGroupIntent.ToggleDownloadDialog -> _state.update { it.copy(showDownloadDialog = !it.showDownloadDialog) }
                is ChangeGroupIntent.ChangeGroupName -> changeGroupName(changeGroupIntent.value)
                is ChangeGroupIntent.ChangeLastFetchDate -> changeLastFetchDate(changeGroupIntent.value)
                is ChangeGroupIntent.ChangeKeepViewedPosts -> changeKeepViewedPosts(changeGroupIntent.value)
                ChangeGroupIntent.OpenGroupUri -> openGroupUri()
                is ChangeGroupIntent.LoadPosts -> loadPosts(changeGroupIntent.startDate, changeGroupIntent.endDate)
                ChangeGroupIntent.DeleteGroupPosts -> deleteGroupPosts()
                ChangeGroupIntent.ToggleLikedCleanupDialog -> toggleLikedCleanupDialog()
                ChangeGroupIntent.DeleteLikedPosts -> deleteLikedPosts()
                ChangeGroupIntent.CancelTasks -> backgroundTasks.cancel()
                ChangeGroupIntent.DismissTaskResult -> backgroundTasks.dismissResult()
                ChangeGroupIntent.NavigateBack -> _uiEventFlow.emit(UiEvent.NavigateBack())
            }
        }
    }

    private suspend fun changeGroupName(name: String) {
        _state.update { it.copy(groupName = name) }
        // пустое название не сохраняется: поле очищают, чтобы набрать новое
        if (name.isNotBlank()) setGroupNameUseCase(group.groupId, name)
    }

    private suspend fun changeLastFetchDate(date: String) {
        _state.update { it.copy(lastFetchDate = date) }
        // пока дата набрана не полностью, она не сохраняется
        if (date.isValidDate()) setGroupLastFetchDateUseCase(group.groupId, date.toDateLong())
    }

    // сохраняется сразу: потерянная галочка приводит к удалению постов
    private suspend fun changeKeepViewedPosts(keep: Boolean) {
        _state.update { it.copy(keepViewedPosts = keep) }
        setGroupKeepViewedPostsUseCase(group.groupId, keep)
    }

    private fun openGroupUri() {
        viewModelScope.launch {
            if (!isInternetAvailableUseCase()) {
                _uiEventFlow.emit(UiEvent.ShowToast(getResourceUseCase(R.string.no_internet_connection)))
                return@launch
            }

            _uiEventFlow.emit(UiEvent.OpenUrl(url = "${VK_URL}${group.screenName}"))
        }
    }

    private suspend fun loadPosts(startDate: String, endDate: String) {
        _state.update { it.copy(showDownloadDialog = !it.showDownloadDialog) }
        backgroundTasks.enqueue(
            BackgroundTask(
                type = TaskType.LOAD_PERIOD,
                groupId = group.groupId,
                startDate = startDate.toDateLong(),
                // конечная дата включается целиком
                endDate = endDate.toDateEndLong(),
            )
        )
    }

    private fun toggleLikedCleanupDialog() {
        _state.update { it.copy(showLikedCleanupDialog = !it.showLikedCleanupDialog) }
    }

    private suspend fun deleteLikedPosts() {
        toggleLikedCleanupDialog()
        if (!isInternetAvailableUseCase()) {
            _uiEventFlow.emit(UiEvent.ShowToast(getResourceUseCase(R.string.no_internet_connection)))
            return
        }
        if (!isTokenValidUseCase()) {
            _uiEventFlow.emit(UiEvent.NavigateTo(LoginScreen))
            return
        }
        backgroundTasks.enqueue(BackgroundTask(TaskType.CLEAN_LIKED, groupId = group.groupId))
    }

    private fun deleteGroupPosts() {
        viewModelScope.launch {
            deleteGroupPostsUseCase(group)
        }
        _state.update { it.copy(showDeleteDialog = !it.showDeleteDialog) }
    }
}