package ru.nyxsed.postscan.features.imagepager.presentation

import ru.nyxsed.postscan.core.domain.models.Content
import ru.nyxsed.postscan.features.imagepager.domain.model.ImageSearchMatch

data class ImagePagerState(
    val fullScreen : Boolean = false,
    val showTutorial : Boolean = false,
    val expendedMenu : Boolean = false,
    val contentList: List<Content> = emptyList(),
    val pageIndex : Int = 0,
    val isSearchingImage: Boolean = false,
    val searchResults: List<ImageSearchMatch> = emptyList(),
    val showSearchResults: Boolean = false,
)
