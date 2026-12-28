package ru.nyxsed.postscan.features.groups.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.core.domain.background.BackgroundTask
import ru.nyxsed.postscan.core.domain.background.BackgroundTasks
import ru.nyxsed.postscan.core.domain.background.TaskType
import ru.nyxsed.postscan.core.domain.models.Group
import ru.nyxsed.postscan.core.domain.models.PickGroupMode
import ru.nyxsed.postscan.core.domain.models.SettingKey
import ru.nyxsed.postscan.core.domain.usecase.DeleteGroupPostsUseCase
import ru.nyxsed.postscan.core.domain.usecase.DeleteGroupUseCase
import ru.nyxsed.postscan.core.domain.usecase.GetAllGroupsUseCase
import ru.nyxsed.postscan.core.domain.usecase.GetResourceUseCase
import ru.nyxsed.postscan.core.domain.usecase.GetSettingBooleanFlowUseCase
import ru.nyxsed.postscan.core.domain.usecase.IsInternetAvailableUseCase
import ru.nyxsed.postscan.core.domain.usecase.IsTokenValidUseCase
import ru.nyxsed.postscan.core.domain.usecase.SetSettingBooleanUseCase
import ru.nyxsed.postscan.core.domain.util.GroupLoadErrors
import ru.nyxsed.postscan.core.event.UiEvent
import ru.nyxsed.postscan.core.util.Constants.toDateEndLong
import ru.nyxsed.postscan.core.util.Constants.toDateLong
import ru.nyxsed.postscan.features.changegroup.presentation.ChangeGroupScreen
import ru.nyxsed.postscan.features.groups.domain.usecase.DeleteAllGroupsUseCase
import ru.nyxsed.postscan.features.groups.domain.usecase.DeleteAllPostsUseCase
import ru.nyxsed.postscan.features.groups.domain.usecase.SetAllGroupsLastFetchDateUseCase
import ru.nyxsed.postscan.features.login.presentation.LoginScreen
import ru.nyxsed.postscan.features.pickgroup.presentation.PickGroupScreen
import ru.nyxsed.postscan.features.posts.domain.usecase.GetPostCountsUseCase

class GroupsViewModel(
    private val getResourceUseCase: GetResourceUseCase,
    private val isInternetAvailableUseCase: IsInternetAvailableUseCase,
    private val isTokenValidUseCase: IsTokenValidUseCase,
    private val getSettingBooleanFlowUseCase: GetSettingBooleanFlowUseCase,
    private val setSettingBooleanUseCase: SetSettingBooleanUseCase,
    private val getAllGroupsUseCase: GetAllGroupsUseCase,
    private val deleteGroupUseCase: DeleteGroupUseCase,
    private val deleteGroupPostsUseCase: DeleteGroupPostsUseCase,
    private val deleteAllPostsUseCase: DeleteAllPostsUseCase,
    private val deleteAllGroupsUseCase: DeleteAllGroupsUseCase,
    private val setAllGroupsLastFetchDateUseCase: SetAllGroupsLastFetchDateUseCase,
    private val groupLoadErrors: GroupLoadErrors,
    private val backgroundTasks: BackgroundTasks,
    private val getPostCountsUseCase: GetPostCountsUseCase,
) : ViewModel() {

    private val _uiEventFlow = MutableSharedFlow<UiEvent>(replay = 0, extraBufferCapacity = 1)
    val uiEventFlow: SharedFlow<UiEvent> = _uiEventFlow.asSharedFlow()

    private val _state = MutableStateFlow(GroupsState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            getPostCountsUseCase().collect { counts ->
                _state.update { it.copy(postCounts = counts) }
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
            groupLoadErrors.errors.collect { errors ->
                _state.update { it.copy(loadErrors = errors) }
            }
        }
        viewModelScope.launch {
            getSettingBooleanFlowUseCase(SettingKey.SHOWED_TUTORIAL_GROUPS)
                .distinctUntilChanged()
                .collect { setting ->
                    _state.update { it.copy(showTutorial = setting) }
                }
        }
        viewModelScope.launch {
            getAllGroupsUseCase().collectLatest { groups ->
                _state.update { it.copy(groups = groups) }
            }
        }
    }

    fun processIntent(intent: GroupsIntent) {
        // текст поиска меняется сразу, иначе курсор в поле может прыгать
        if (intent is GroupsIntent.ChangeFilterQuery) {
            _state.update { it.copy(filterQuery = intent.query) }
            return
        }
        viewModelScope.launch {
            when (intent) {
                GroupsIntent.DeleteGroupWithPosts -> deleteGroupWithPosts()
                GroupsIntent.GroupsTutorialCompleted -> setSettingBooleanUseCase(SettingKey.SHOWED_TUTORIAL_GROUPS, true)
                GroupsIntent.ToggleAddDialog -> toggleAddDialog()
                GroupsIntent.ToggleDownloadDialog -> toggleDownloadDialog()
                GroupsIntent.ToggleDeleteAllDialog -> toggleDeleteAllDialog()
                is GroupsIntent.ToggleDeleteDialog -> toggleDeleteDialog(intent.group)
                is GroupsIntent.NavigateToChangeGroupScreen -> navigateToChangeGroupScreen(intent.group)
                is GroupsIntent.NavigateToPickScreen -> navigateToPickScreen(intent.dest)
                GroupsIntent.DeleteAllPosts -> deleteAllPosts()
                is GroupsIntent.LoadPosts -> loadPosts(intent.startDate, intent.endDate)
                GroupsIntent.ToggleBulkDialog -> _state.update { it.copy(showBulkDialog = !it.showBulkDialog) }
                GroupsIntent.ToggleDeleteAllGroupsDialog -> toggleDeleteAllGroupsDialog()
                GroupsIntent.DeleteAllGroups -> deleteAllGroups()
                is GroupsIntent.SetAllLastFetchDate -> setAllLastFetchDate(intent.date)
                GroupsIntent.ToggleLikedCleanupDialog -> toggleLikedCleanupDialog()
                GroupsIntent.DeleteLikedPosts -> deleteLikedPosts()
                GroupsIntent.CancelTasks -> backgroundTasks.cancel()
                GroupsIntent.DismissTaskResult -> backgroundTasks.dismissResult()
                is GroupsIntent.ChangeFilterQuery -> Unit
            }
        }
    }

    private suspend fun deleteGroupWithPosts() {
        // окно закрывается до удаления: повторное нажатие не найдёт группу и ничего не сделает
        val group = _state.value.groupToDelete ?: return
        toggleDeleteDialog()
        deleteGroupUseCase(group)
        deleteGroupPostsUseCase(group)
        groupLoadErrors.clear(group.groupId)
    }

    private fun navigateToPickScreen(param: PickGroupMode) {
        viewModelScope.launch {
            if (!isInternetAvailableUseCase()) {
                _uiEventFlow.emit(UiEvent.ShowToast(getResourceUseCase(R.string.no_internet_connection)))
                return@launch
            }

            if (!isTokenValidUseCase()) {
                _uiEventFlow.emit(UiEvent.NavigateTo(LoginScreen))
                return@launch
            }

            _uiEventFlow.emit(UiEvent.NavigateTo(PickGroupScreen, param))
            toggleAddDialog()
        }
    }

    private fun navigateToChangeGroupScreen(param: Group) {
        viewModelScope.launch {
            _uiEventFlow.emit(UiEvent.NavigateTo(ChangeGroupScreen, param))
        }
    }

    private fun toggleAddDialog() {
        _state.update { it.copy(showAddDialog = !it.showAddDialog) }
    }

    private fun toggleDeleteDialog(group: Group? = null) {
        _state.update {
            it.copy(
                showDeleteDialog = !it.showDeleteDialog,
                groupToDelete = group,
            )
        }
    }

    private fun toggleDownloadDialog() {
        _state.update { it.copy(showDownloadDialog = !it.showDownloadDialog) }
    }

    private fun toggleDeleteAllDialog() {
        _state.update { it.copy(showDeleteAllDialog = !it.showDeleteAllDialog) }
    }

    private suspend fun deleteAllPosts() {
        if (!_state.value.showDeleteAllDialog) return
        toggleDeleteAllDialog()
        deleteAllPostsUseCase()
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
        backgroundTasks.enqueue(BackgroundTask(TaskType.CLEAN_LIKED))
    }

    private fun toggleDeleteAllGroupsDialog() {
        _state.update { it.copy(showDeleteAllGroupsDialog = !it.showDeleteAllGroupsDialog) }
    }

    private suspend fun deleteAllGroups() {
        if (!_state.value.showDeleteAllGroupsDialog) return
        toggleDeleteAllGroupsDialog()
        deleteAllGroupsUseCase()
        groupLoadErrors.clearAll()
    }

    private suspend fun setAllLastFetchDate(date: String) {
        setAllGroupsLastFetchDateUseCase(date.toDateLong())
        _uiEventFlow.emit(UiEvent.ShowToast(getResourceUseCase(R.string.date_set_for_all_groups)))
    }

    private suspend fun loadPosts(startDate: String, endDate: String) {
        toggleDownloadDialog()
        backgroundTasks.enqueue(
            BackgroundTask(
                type = TaskType.LOAD_PERIOD,
                startDate = startDate.toDateLong(),
                // конечная дата включается целиком
                endDate = endDate.toDateEndLong(),
            )
        )
    }
}
