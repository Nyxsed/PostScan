package ru.nyxsed.postscan.features.imagepager.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.annotation.StringRes
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.canopas.lib.showcase.IntroShowcase
import com.canopas.lib.showcase.component.ShowcaseStyle
import com.composegears.tiamat.compose.navArgs
import com.composegears.tiamat.compose.navController
import com.composegears.tiamat.compose.navDestination
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.core.domain.models.ImagePagerArgs
import ru.nyxsed.postscan.core.domain.models.isSavablePhoto
import ru.nyxsed.postscan.core.event.CollectUiEvent
import ru.nyxsed.postscan.features.imagepager.domain.model.ImageSearchSource
import ru.nyxsed.postscan.features.imagepager.domain.model.ShareTarget
import ru.nyxsed.postscan.uikit.components.ImageSearchResultsDialog
import ru.nyxsed.postscan.uikit.components.SavePhotoButton
import ru.nyxsed.postscan.uikit.components.VkButton

/**
 * Экран просмотра контента поста
 *
 */
@OptIn(ExperimentalMaterial3Api::class)
val ImagePagerScreen by navDestination<ImagePagerArgs> {
    val imagePagerArgs = navArgs()
    val imagePagerViewModel: ImagePagerViewModel = koinViewModel(
        parameters = { parametersOf(imagePagerArgs.listContent, imagePagerArgs.index) },
        key = "${imagePagerArgs.hashCode()}"
    )
    val state by imagePagerViewModel.state.collectAsState()
    val navController = navController()

    val pagerState = rememberPagerState(
        initialPage = state.pageIndex,
        pageCount = { state.contentList.size }
    )

    CollectUiEvent(
        uiEventFlow = imagePagerViewModel.uiEventFlow,
        navController = navController,
    )

    ImagePagerContent(
        state = state,
        pagerState = pagerState,
        processIntent = {
            imagePagerViewModel.processIntent(it)
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImagePagerContent(
    state: ImagePagerState,
    pagerState: PagerState,
    processIntent: (ImagePagerIntent) -> Unit,
) {
    IntroShowcase(
        showIntroShowCase = !state.showTutorial,
        dismissOnClickOutside = true,
        onShowCaseCompleted = {
            processIntent(ImagePagerIntent.ImageTutorialCompleted)
        }
    ) {
        Scaffold(
            topBar = {
            }
        ) { paddings ->
            val scope = rememberCoroutineScope()
            val thumbnailsState = rememberLazyListState(initialFirstVisibleItemIndex = maxOf(state.pageIndex - 2, 0))

            // текущая миниатюра всегда на виду
            LaunchedEffect(pagerState.currentPage) {
                thumbnailsState.animateScrollToItem(maxOf(pagerState.currentPage - 2, 0))
            }

            Box(
                modifier = Modifier
                    .background(Color.Black)
                    .padding(paddings)
                    .fillMaxSize()
            ) {
                AnimatedVisibility(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(1f),
                    visible = !state.fullScreen,
                    enter = fadeIn() + slideInVertically(),
                    exit = fadeOut() + slideOutVertically(),
                ) {
                    TopAppBar(
                        // отступы системных панелей уже учтены в paddings
                        windowInsets = WindowInsets(0),
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Black.copy(alpha = 0.6f)
                        ),
                        title = {
                            Text(
                                text = stringResource(R.string.image_counter, pagerState.currentPage + 1, state.contentList.size),
                                color = Color.White
                            )
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = {
                                    processIntent(ImagePagerIntent.NavigateBack)
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = null,
                                    tint = Color.White
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                modifier = Modifier.introShowCaseTarget(
                                    index = 0,
                                    style = ShowcaseStyle.Default.copy(
                                        backgroundColor = Color(0xFF1C0A00),
                                        backgroundAlpha = 0.98f,
                                        targetCircleColor = Color.White
                                    ),
                                    content = {
                                        Column {
                                            Text(
                                                text = stringResource(R.string.tutorial_search_image),
                                                color = Color.White,
                                                fontSize = 24.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = stringResource(R.string.tutorial_search_image_desc),
                                                color = Color.White,
                                                fontSize = 16.sp
                                            )
                                        }
                                    }
                                ),
                                onClick = {
                                    processIntent(ImagePagerIntent.ToggleMenu)
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = Color.White
                                )
                            }
                            DropdownMenu(
                                expanded = state.expendedMenu,
                                onDismissRequest = {
                                    processIntent(ImagePagerIntent.ToggleMenu)
                                }
                            ) {
                                val imageUrl = state.contentList[pagerState.currentPage].urlBig
                                SearchMenuGroupHeader(R.string.image_search_group_ai)
                                SearchMenuItem(R.string.image_search_source_google_lens) {
                                    processIntent(ImagePagerIntent.FindImage(imageUrl, ImageSearchSource.GOOGLE_LENS))
                                }
                                SearchMenuItem(R.string.image_search_source_yandex) {
                                    processIntent(ImagePagerIntent.FindImage(imageUrl, ImageSearchSource.YANDEX))
                                }
                                SearchMenuItem(R.string.image_search_share) {
                                    processIntent(ImagePagerIntent.ShareImage(imageUrl, ShareTarget.ANY))
                                }
                                SearchMenuItem(R.string.image_search_source_chatgpt) {
                                    processIntent(ImagePagerIntent.ShareImage(imageUrl, ShareTarget.CHATGPT))
                                }
                                SearchMenuItem(R.string.image_search_source_gemini) {
                                    processIntent(ImagePagerIntent.ShareImage(imageUrl, ShareTarget.GEMINI))
                                }
                                HorizontalDivider()
                                SearchMenuGroupHeader(R.string.image_search_group_manga)
                                SearchMenuItem(R.string.image_search_source_saucenao) {
                                    processIntent(ImagePagerIntent.FindImage(imageUrl, ImageSearchSource.SAUCENAO))
                                }
                                SearchMenuItem(R.string.image_search_source_ascii2d) {
                                    processIntent(ImagePagerIntent.FindImage(imageUrl, ImageSearchSource.ASCII2D))
                                }
                            }
                        }
                    )
                }
                HorizontalPager(
                    modifier = Modifier
                        .fillMaxSize(),
                    state = pagerState,
                    // соседние картинки загружаются заранее
                    beyondViewportPageCount = 1,
                    pageSpacing = 16.dp,
                ) { index ->
                    val content = state.contentList[index]
                    ZoomableImage(
                        previewUrl = content.urlMedium,
                        imageUrl = content.urlBig,
                        isCurrentPage = pagerState.currentPage == index,
                        onTap = {
                            processIntent(ImagePagerIntent.ToggleFullScreen)
                        },
                        onDismiss = {
                            processIntent(ImagePagerIntent.NavigateBack)
                        }
                    )
                }
                AnimatedVisibility(
                    modifier = Modifier
                        .align(Alignment.BottomCenter),
                    visible = !state.fullScreen,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 }),
                ) {
                    Column {
                        if (state.contentList.size > 1) {
                            LazyRow(
                                state = thumbnailsState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.Black.copy(alpha = 0.6f))
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                itemsIndexed(items = state.contentList) { index, item ->
                                    val isSelected = index == pagerState.currentPage
                                    AsyncImage(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .border(
                                                width = 2.dp,
                                                color = if (isSelected) Color.White else Color.Transparent,
                                                shape = RoundedCornerShape(6.dp)
                                            )
                                            .alpha(if (isSelected) 1f else 0.5f)
                                            .clickable(onClick = {
                                                scope.launch {
                                                    pagerState.scrollToPage(page = index)
                                                }
                                            }),
                                        model = ImageRequest.Builder(LocalContext.current)
                                            .data(item.urlSmall)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.6f))
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            val content = state.contentList[pagerState.currentPage]
                            if (content.isSavablePhoto) {
                                SavePhotoButton(
                                    tint = Color.White,
                                    onClick = {
                                        processIntent(ImagePagerIntent.SavePhoto(pagerState.currentPage))
                                    }
                                )
                            }
                            VkButton(
                                onClick = {
                                    processIntent(ImagePagerIntent.OpenPostUri(content))
                                }
                            )
                        }
                    }
                }
                if (state.isSearchingImage) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = Color.White)
                    }
                }
                if (state.showSearchResults) {
                    ImageSearchResultsDialog(
                        matches = state.searchResults,
                        onDismiss = { processIntent(ImagePagerIntent.DismissSearchResults) },
                        onSearchMihon = { processIntent(ImagePagerIntent.SearchMihon(it)) },
                        onOpenSource = { processIntent(ImagePagerIntent.OpenSearchSource(it)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchMenuGroupHeader(@StringRes titleRes: Int) {
    Text(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        text = stringResource(titleRes),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SearchMenuItem(@StringRes titleRes: Int, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(stringResource(titleRes)) },
        onClick = onClick,
    )
}

