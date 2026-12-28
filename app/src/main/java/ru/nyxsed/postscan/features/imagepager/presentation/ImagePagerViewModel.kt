package ru.nyxsed.postscan.features.imagepager.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.core.domain.models.Content
import ru.nyxsed.postscan.core.domain.models.SavePhotoResult
import ru.nyxsed.postscan.core.domain.models.SettingKey
import ru.nyxsed.postscan.core.domain.usecase.GetResourceUseCase
import ru.nyxsed.postscan.core.domain.usecase.GetSettingBooleanFlowUseCase
import ru.nyxsed.postscan.core.domain.usecase.SavePhotoUseCase
import ru.nyxsed.postscan.core.domain.usecase.SetSettingBooleanUseCase
import ru.nyxsed.postscan.core.event.UiEvent
import ru.nyxsed.postscan.core.event.UiEvent.*
import ru.nyxsed.postscan.core.util.Constants.VK_URL
import ru.nyxsed.postscan.features.imagepager.domain.ImageSearchUrls
import ru.nyxsed.postscan.features.imagepager.domain.model.ImageSearchSource
import ru.nyxsed.postscan.features.imagepager.domain.model.SearchImage
import ru.nyxsed.postscan.features.imagepager.domain.model.ShareTarget
import ru.nyxsed.postscan.features.imagepager.domain.repository.ImageSearchRepository

class ImagePagerViewModel(
    private val getSettingBooleanFlowUseCase: GetSettingBooleanFlowUseCase,
    private val setSettingBooleanUseCase: SetSettingBooleanUseCase,
    private val savePhotoUseCase: SavePhotoUseCase,
    private val getResourceUseCase: GetResourceUseCase,
    private val imageSearchRepository: ImageSearchRepository,
    private val contentList: List<Content>,
    private val pageIndex: Int,
) : ViewModel() {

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
                ImagePagerIntent.DismissSearchResults ->
                    _state.update { it.copy(showSearchResults = false, searchResults = emptyList()) }
                is ImagePagerIntent.FindImage -> findImage(intent.link, intent.source)
                is ImagePagerIntent.ShareImage -> shareImage(intent.link, intent.target)
                is ImagePagerIntent.SearchMihon -> _uiEventFlow.emit(OpenMihon(intent.query))
                is ImagePagerIntent.OpenSearchSource -> _uiEventFlow.emit(OpenUrl(intent.url))
                is ImagePagerIntent.OpenPostUri -> openPostUri(intent.content)
                is ImagePagerIntent.SavePhoto -> savePhoto(intent.pageIndex)
            }
        }
    }

    private suspend fun findImage(link: String, source: ImageSearchSource) {
        _state.update { it.copy(expendedMenu = false, isSearchingImage = true) }
        try {
            when (source) {
                // ascii2d закрыт Cloudflare для прямых запросов, поэтому открываем поиск по ссылке в браузере
                ImageSearchSource.ASCII2D ->
                    _uiEventFlow.emit(OpenUrl(ImageSearchUrls.ascii2d(link)))

                ImageSearchSource.GOOGLE_LENS -> {
                    val url = tryUpload(link) { imageSearchRepository.uploadToGoogleLens(it) }
                        ?: ImageSearchUrls.googleLens(link)
                    _uiEventFlow.emit(OpenUrl(url))
                }

                ImageSearchSource.YANDEX -> {
                    val url = tryUpload(link) { imageSearchRepository.uploadToYandex(it) }
                        ?: ImageSearchUrls.yandex(link)
                    _uiEventFlow.emit(OpenUrl(url))
                }

                ImageSearchSource.SAUCENAO -> {
                    val matches = tryUpload(link) { imageSearchRepository.uploadToSauceNao(it) }
                    when {
                        // загрузку мог не пропустить Cloudflare — тогда ищем по адресу картинки в браузере
                        matches == null -> _uiEventFlow.emit(OpenUrl(ImageSearchUrls.sauceNao(link)))
                        matches.isEmpty() -> _uiEventFlow.emit(
                            ShowToast(getResourceUseCase(R.string.image_search_no_results))
                        )
                        else -> _state.update { it.copy(searchResults = matches, showSearchResults = true) }
                    }
                }
            }
        } finally {
            _state.update { it.copy(isSearchingImage = false) }
        }
    }

    private suspend fun shareImage(link: String, target: ShareTarget) {
        _state.update { it.copy(expendedMenu = false, isSearchingImage = true) }
        try {
            val image = imageSearchRepository.download(link)
            _uiEventFlow.emit(
                ShareImage(
                    path = image.file.absolutePath,
                    mimeType = image.mimeType,
                    text = getResourceUseCase(R.string.image_search_share_prompt),
                    packageName = target.packageName,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _uiEventFlow.emit(ShowToast(getResourceUseCase(R.string.image_search_fail)))
        } finally {
            _state.update { it.copy(isSearchingImage = false) }
        }
    }

    /** @return null, если скачать или загрузить картинку не удалось */
    private suspend fun <T> tryUpload(link: String, upload: suspend (SearchImage) -> T): T? =
        try {
            val image = imageSearchRepository.download(link)
            upload(image)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }

    private suspend fun savePhoto(index: Int) {
        val content = _state.value.contentList.getOrNull(index) ?: return
        val messageId = try {
            when (savePhotoUseCase(content)) {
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

    private suspend fun openPostUri(content: Content) {
        // для альбома сохранены идентификаторы его обложки, поэтому открывается она
        val path = when (content.type) {
            "video" -> "video"
            "doc" -> "doc"
            else -> "photo"
        }
        _uiEventFlow.emit(UiEvent.OpenUrl("$VK_URL$path${content.ownerId}_${content.contentId}"))
    }
}
