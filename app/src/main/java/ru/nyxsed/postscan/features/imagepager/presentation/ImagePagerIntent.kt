package ru.nyxsed.postscan.features.imagepager.presentation

import ru.nyxsed.postscan.core.domain.models.Content
import ru.nyxsed.postscan.features.imagepager.domain.model.ImageSearchSource
import ru.nyxsed.postscan.features.imagepager.domain.model.ShareTarget

sealed class ImagePagerIntent {
    object ToggleFullScreen : ImagePagerIntent()
    object ToggleMenu : ImagePagerIntent()
    object ImageTutorialCompleted : ImagePagerIntent()
    object NavigateBack : ImagePagerIntent()
    object DismissSearchResults : ImagePagerIntent()
    class SavePhoto(val pageIndex: Int) : ImagePagerIntent()
    class FindImage(val link: String, val source: ImageSearchSource) : ImagePagerIntent()
    class ShareImage(val link: String, val target: ShareTarget) : ImagePagerIntent()
    class SearchMihon(val query: String) : ImagePagerIntent()
    class OpenSearchSource(val url: String) : ImagePagerIntent()
    class OpenPostUri(val content: Content) : ImagePagerIntent()
}
