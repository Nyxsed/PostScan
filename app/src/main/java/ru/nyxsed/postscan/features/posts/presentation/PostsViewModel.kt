package ru.nyxsed.postscan.features.posts.presentation

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.core.domain.models.ImagePagerArgs
import ru.nyxsed.postscan.core.domain.models.Post
import ru.nyxsed.postscan.core.domain.models.SavePhotoResult
import ru.nyxsed.postscan.core.domain.models.SettingKey
import ru.nyxsed.postscan.core.domain.models.isSavablePhoto
import ru.nyxsed.postscan.core.domain.usecase.*
import ru.nyxsed.postscan.core.domain.background.BackgroundTask
import ru.nyxsed.postscan.core.domain.background.BackgroundTasks
import ru.nyxsed.postscan.core.domain.background.TaskType
import ru.nyxsed.postscan.core.event.UiEvent
import ru.nyxsed.postscan.core.event.UiEvent.*
import ru.nyxsed.postscan.features.comments.presentation.CommentsScreen
import ru.nyxsed.postscan.features.imagepager.presentation.ImagePagerScreen
import ru.nyxsed.postscan.features.login.presentation.LoginScreen
import ru.nyxsed.postscan.features.posts.domain.autodelete.ViewedPostsSession
import ru.nyxsed.postscan.features.posts.domain.usecase.*

class PostsViewModel(
    private val getResourceUseCase: GetResourceUseCase,
    private val isInternetAvailableUseCase: IsInternetAvailableUseCase,
    private val isTokenValidUseCase: IsTokenValidUseCase,
    private val getSettingStringUseCase: GetSettingStringUseCase,
    private val setSettingStringUseCase: SetSettingStringUseCase,
    private val setSettingBooleanUseCase: SetSettingBooleanUseCase,
    private val getPagedPostsUseCase: GetPagedPostsUseCase,
    private val getPostCountsUseCase: GetPostCountsUseCase,
    private val getAllGroupsUseCase: GetAllGroupsUseCase,
    private val addPostUseCase: AddPostUseCase,
    private val deletePostUseCase: DeletePostUseCase,
    private val getSettingBooleanFlowUseCase: GetSettingBooleanFlowUseCase,
    private val backgroundTasks: BackgroundTasks,
    private val refreshPostLikesUseCase: RefreshPostLikesUseCase,
    private val savePhotoUseCase: SavePhotoUseCase,
) : ViewModel() {

    private companion object {
        // больше, чем страниц одновременно держит HorizontalPager
        const val MAX_CACHED_FEEDS = 6

        val FAST_SCROLL_WARNING_INTERVAL = 4.seconds
    }

    private val _uiEventFlow = MutableSharedFlow<UiEvent>()
    val uiEventFlow: SharedFlow<UiEvent> = _uiEventFlow.asSharedFlow()

    private val _state = MutableStateFlow(PostsState())
    val state = _state.asStateFlow()

    private data class FeedKey(val groupId: Long, val sortOption: SortOption)

    private class Feed(val posts: Flow<PagingData<Post>>, val job: Job)

    // ленты недавно открытых вкладок, порядок - по времени последнего обращения
    private val feeds = LinkedHashMap<FeedKey, Feed>(16, 0.75f, true)

    /** Посты вкладки: [groupId] = 0 - посты всех групп */
    fun postsFor(groupId: Long, sortOption: SortOption): Flow<PagingData<Post>> {
        // у другой сортировки своя лента, чтобы список открывался с начала
        val feed = feeds.getOrPut(FeedKey(groupId, sortOption)) { createFeed(groupId, sortOption) }
        // у каждой ленты свой кэш страниц, поэтому давно не открывавшиеся освобождаем
        while (feeds.size > MAX_CACHED_FEEDS) {
            val eldest = feeds.keys.first()
            feeds.remove(eldest)?.job?.cancel()
        }
        return feed.posts
    }

    private fun createFeed(groupId: Long, sortOption: SortOption): Feed {
        val job = SupervisorJob(viewModelScope.coroutineContext[Job])
        val posts = getPagedPostsUseCase(groupId, ascending = sortOption == SortOption.ASCENDING)
            .cachedIn(CoroutineScope(viewModelScope.coroutineContext + job))
        return Feed(posts, job)
    }

    /**
     * Обновляет отметки лайков у постов. Ошибки не показываются: остаётся сохранённая отметка
     *
     * @return false, если проверить не удалось
     */
    suspend fun refreshLikes(posts: List<Post>): Boolean =
        try {
            refreshPostLikesUseCase(posts)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("PostLikes", "Не удалось проверить лайки", e)
            false
        }

    /** Пролистанные посты для их удаления при прокрутке */
    val viewedPosts = ViewedPostsSession()

    private var refreshJob: Job? = null

    init {
        viewModelScope.launch {
            val settingSortOption =
                if (getSettingStringUseCase(SettingKey.SORT_OPTION) == "DESCENDING") SortOption.DESCENDING else SortOption.ASCENDING
            _state.update { it.copy(sortOption = settingSortOption) }
        }
        observeBooleanSettings()

        viewModelScope.launch {
            backgroundTasks.state.collect { tasks ->
                _state.update { it.copy(tasks = tasks, isRefreshing = tasks.isPending(TaskType.UPDATE_ALL)) }
            }
        }

        viewModelScope.launch {
            getPostCountsUseCase()
                .collect { postCounts ->
                    _state.update { it.copy(postCounts = postCounts) }
                }
        }
        viewModelScope.launch {
            getAllGroupsUseCase()
                .collect { groups ->
                    _state.update { it.copy(groups = groups) }
                }
        }
    }

    private fun observeBooleanSettings() {
        observeBooleanSetting(SettingKey.USE_MIHON) { setting ->
            _state.update { it.copy(settingUseMihon = setting) }
        }
        observeBooleanSetting(SettingKey.AUTO_DELETE_VIEWED) { setting ->
            // после повторного включения счёт начинается заново
            if (!setting) viewedPosts.clear()
            _state.update { it.copy(settingAutoDeleteViewed = setting) }
        }
        observeBooleanSetting(SettingKey.SHOWED_TUTORIAL_POSTS) { setting ->
            _state.update { it.copy(showedTutorial = setting) }
        }
    }

    private fun observeBooleanSetting(key: SettingKey, apply: (Boolean) -> Unit) {
        viewModelScope.launch {
            getSettingBooleanFlowUseCase(key)
                .distinctUntilChanged()
                .collect { setting ->
                    apply(setting)
                }
        }
    }

    fun processIntent(intent: PostsIntent) {
        viewModelScope.launch {
            when (intent) {
                is PostsIntent.OpenUri -> _uiEventFlow.emit(OpenUrl(intent.query))
                is PostsIntent.OpenMihon -> _uiEventFlow.emit(OpenMihon(intent.query))
                is PostsIntent.CopyToClipboard -> _uiEventFlow.emit(CopyToClipboard(intent.text))
                is PostsIntent.NavigateToComments -> navigateToComments(intent.post)
                is PostsIntent.NavigateToImagePager -> {
                    val imagePagerArgs = ImagePagerArgs(intent.list, intent.index)
                    _uiEventFlow.emit(NavigateTo(ImagePagerScreen, imagePagerArgs))
                }

                is PostsIntent.ChangeSorting -> {
                    _state.update { it.copy(sortOption = intent.sortOption) }
                    setSettingStringUseCase(SettingKey.SORT_OPTION, intent.sortOption.toString())
                }

                is PostsIntent.Navigate -> {
                    // в группах и настройках посты могут удалить, и счёт стал бы неверным
                    viewedPosts.clear()
                    _uiEventFlow.emit(NavigateTo(intent.destination))
                }

                PostsIntent.RefreshPosts -> refreshPosts()
                PostsIntent.CancelTasks -> backgroundTasks.cancel()
                PostsIntent.DismissTaskResult -> backgroundTasks.dismissResult()
                PostsIntent.ShowedTutorial -> {
                    _state.update { it.copy(showedTutorial = true) }
                    setSettingBooleanUseCase(SettingKey.SHOWED_TUTORIAL_POSTS, true)
                }

                is PostsIntent.DeletePost -> deletePost(intent.post)
                is PostsIntent.SavePhotos -> savePhoto(intent.post)
                // без snackbar: при прокрутке он появлялся бы на каждом посте
                is PostsIntent.DeleteViewedPost -> deletePostUseCase(intent.post)
                PostsIntent.WarnFastScroll -> warnFastScroll()
                is PostsIntent.SetAutoDeleteViewed ->
                    setSettingBooleanUseCase(SettingKey.AUTO_DELETE_VIEWED, intent.enabled)
            }
        }
    }

    private fun addPost(post: Post) {
        viewModelScope.launch {
            addPostUseCase(post)
        }
    }

    private fun deletePost(post: Post) {
        viewModelScope.launch {
            deletePostUseCase(post)
            _uiEventFlow.emit(
                ShowSnackbar(
                    messageID = R.string.post_deleted,
                    actionLabelID = R.string.undo,
                    onAction = {
                        addPost(post)
                    }
                )
            )
        }
    }

    /**
     * Сохраняет картинку в локальную таблицу. Если картинок в посте несколько,
     * сначала открывает пейджер на первой из них, чтобы можно было выбрать нужную
     */
    private suspend fun savePhoto(post: Post) {
        val photos = post.content.filter { it.isSavablePhoto }
        when (photos.size) {
            0 -> return
            1 -> {
                val messageId = try {
                    when (savePhotoUseCase(photos.single())) {
                        SavePhotoResult.SAVED -> R.string.saved_photos_added
                        SavePhotoResult.ALREADY_SAVED -> R.string.saved_photos_already
                        SavePhotoResult.NOT_SAVABLE -> return
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    R.string.saved_photos_fail
                }
                _uiEventFlow.emit(ShowToast(getResourceUseCase(messageId)))
            }

            else -> {
                val firstPhotoIndex = post.content.indexOfFirst { it.isSavablePhoto }
                _uiEventFlow.emit(
                    NavigateTo(
                        ImagePagerScreen,
                        ImagePagerArgs(listContent = post.content, index = firstPhotoIndex)
                    )
                )
            }
        }
    }

    private var fastScrollWarningTime: TimeMark? = null

    // несколько быстрых взмахов подряд не должны копить очередь из сообщений
    private suspend fun warnFastScroll() {
        val lastWarning = fastScrollWarningTime
        if (lastWarning != null && lastWarning.elapsedNow() < FAST_SCROLL_WARNING_INTERVAL) return
        fastScrollWarningTime = TimeSource.Monotonic.markNow()
        _uiEventFlow.emit(ShowToast(getResourceUseCase(R.string.fast_scroll_warning)))
    }

    private fun refreshPosts() {
        if (refreshJob?.isActive == true) return
        // индикатор включается сразу, иначе жест обновления останется без ответа
        _state.update { it.copy(isRefreshing = true) }
        refreshJob = viewModelScope.launch {
            var isEnqueued = false
            try {
                if (!isInternetAvailableUseCase()) {
                    _uiEventFlow.emit(ShowToast(getResourceUseCase(R.string.no_internet_connection)))
                    return@launch
                }

                if (!isTokenValidUseCase()) {
                    _uiEventFlow.emit(NavigateTo(LoginScreen))
                    return@launch
                }

                if (_state.value.groups.isEmpty()) {
                    _uiEventFlow.emit(ShowToast(getResourceUseCase(R.string.groups_not_found)))
                    return@launch
                }

                _uiEventFlow.emit(Scroll())
                backgroundTasks.enqueue(BackgroundTask(TaskType.UPDATE_ALL))
                isEnqueued = true
            } finally {
                // дальше индикатор следует за состоянием задачи
                if (!isEnqueued) {
                    _state.update { it.copy(isRefreshing = it.tasks.isPending(TaskType.UPDATE_ALL)) }
                }
            }
        }
    }

    private fun navigateToComments(post: Post) {
        viewModelScope.launch {
            if (!isInternetAvailableUseCase()) {
                _uiEventFlow.emit(ShowToast(getResourceUseCase(R.string.no_internet_connection)))
                return@launch
            }

            if (!isTokenValidUseCase()) {
                _uiEventFlow.emit(NavigateTo(LoginScreen))
                return@launch
            }

            _uiEventFlow.emit(NavigateTo(CommentsScreen, post))
        }
    }
}
