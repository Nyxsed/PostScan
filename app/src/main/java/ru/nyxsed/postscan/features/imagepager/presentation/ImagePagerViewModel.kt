package ru.nyxsed.postscan.features.imagepager.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.nyxsed.postscan.core.domain.models.Content
import ru.nyxsed.postscan.core.domain.models.SettingKey
import ru.nyxsed.postscan.core.domain.repository.PhotoTokenStore
import ru.nyxsed.postscan.core.domain.usecase.GetResourceUseCase
import ru.nyxsed.postscan.core.domain.usecase.GetSettingBooleanFlowUseCase
import ru.nyxsed.postscan.core.domain.usecase.IsInternetAvailableUseCase
import ru.nyxsed.postscan.core.domain.usecase.SavePhotosUseCase
import ru.nyxsed.postscan.core.domain.usecase.SetSettingBooleanUseCase
import ru.nyxsed.postscan.core.event.UiEvent
import ru.nyxsed.postscan.core.event.UiEvent.*
import ru.nyxsed.postscan.core.presentation.savePhotosWithMessage
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.core.util.Constants.VK_URL
import ru.nyxsed.postscan.features.imagepager.domain.usecase.CheckContentLikeStatusUseCase
import java.net.URLEncoder

private const val LIKE_CHECK_DELAY = 300L

class ImagePagerViewModel(
    private val getSettingBooleanFlowUseCase: GetSettingBooleanFlowUseCase,
    private val setSettingBooleanUseCase: SetSettingBooleanUseCase,
    private val checkContentLikeStatusUseCase: CheckContentLikeStatusUseCase,
    private val savePhotosUseCase: SavePhotosUseCase,
    private val isInternetAvailableUseCase: IsInternetAvailableUseCase,
    private val photoTokenStore: PhotoTokenStore,
    private val getResourceUseCase: GetResourceUseCase,
    private val contentList: List<Content>,
    private val pageIndex: Int,
) : ViewModel() {
    private var likeJob: Job? = null

    private val _uiEventFlow = MutableSharedFlow<UiEvent>(replay = 0, extraBufferCapacity = 1)
    val uiEventFlow: SharedFlow<UiEvent> = _uiEventFlow.asSharedFlow()

    private val _state = MutableStateFlow(ImagePagerState(
        contentList = contentList,
        pageIndex = pageIndex
    ))
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            getSettingBooleanFlowUseCase(SettingKey.SHOWED_TUTORIAL_IMAGE)
                .distinctUntilChanged()
                .collect { setting ->
                    _state.update { it.copy(showTutorial = setting) }
                }
        }
    }

    fun processIntent(intent: ImagePagerIntent) {
        viewModelScope.launch {
            when (intent) {
                ImagePagerIntent.ToggleFullScreen -> _state.update { it.copy(fullScreen = !it.fullScreen) }
                ImagePagerIntent.ToggleMenu -> _state.update { it.copy(expendedMenu = !it.expendedMenu) }
                ImagePagerIntent.ImageTutorialCompleted -> setSettingBooleanUseCase(SettingKey.SHOWED_TUTORIAL_IMAGE, true)
                ImagePagerIntent.NavigateBack -> _uiEventFlow.emit(NavigateBack())
                is ImagePagerIntent.FindImage -> findImage(intent.link, intent.source)
                is ImagePagerIntent.OpenPostUri -> openPostUri(intent.content)
                is ImagePagerIntent.CheckLike -> checkLike(intent.pageIndex)
                is ImagePagerIntent.SavePhoto -> savePhoto(intent.pageIndex)
            }
        }
    }

    private fun checkLike(index: Int) {
        val content = _state.value.contentList.getOrNull(index) ?: return
        // при быстром листании запрос отправляется только для картинки, на которой остановились
        likeJob?.cancel()
        likeJob = viewModelScope.launch {
            delay(LIKE_CHECK_DELAY)
            try {
                val isLiked = checkContentLikeStatusUseCase(content) ?: return@launch
                _state.update { it.copy(likes = it.likes + (index to isLiked)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // без связи или входа индикатор просто не показывается
                _state.update { it.copy(likes = it.likes - index) }
            }
        }
    }

    private suspend fun savePhoto(index: Int) {
        val content = _state.value.contentList.getOrNull(index) ?: return
        // повторное нажатие создало бы вторую копию
        if (index in _state.value.savingPages) return
        _state.update { it.copy(savingPages = it.savingPages + index) }
        try {
            if (!isInternetAvailableUseCase()) {
                _uiEventFlow.emit(ShowToast(getResourceUseCase(R.string.no_internet_connection)))
            } else {
                val message = savePhotosWithMessage(listOf(content), savePhotosUseCase, photoTokenStore, getResourceUseCase)
                _uiEventFlow.emit(ShowToast(message))
            }
        } finally {
            _state.update { it.copy(savingPages = it.savingPages - index) }
        }
    }

    private suspend fun openPostUri(content: Content) {
        // для альбома сохранены идентификаторы его обложки, поэтому открывается она
        val path = when (content.type) {
            "video" -> "video"
            "doc" -> "doc"
            else -> "photo"
        }
        _uiEventFlow.emit(UiEvent.OpenUrl("$VK_URL$path${content.ownerId}_${content.contentId}"))
    }

    private suspend fun findImage(link: String, source: String) {
        val endLink = URLEncoder.encode(link, "utf-8")
        _uiEventFlow.emit(UiEvent.OpenUrl("$source$endLink"))
    }
}