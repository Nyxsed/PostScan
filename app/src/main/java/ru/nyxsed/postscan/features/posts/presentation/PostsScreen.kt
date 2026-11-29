package ru.nyxsed.postscan.features.posts.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import coil3.imageLoader
import coil3.request.ImageRequest
import com.composegears.tiamat.compose.navController
import com.composegears.tiamat.compose.navDestination
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.core.domain.models.Post
import ru.nyxsed.postscan.core.event.CollectUiEvent
import ru.nyxsed.postscan.core.util.Constants.VK_URL
import ru.nyxsed.postscan.core.util.Constants.VK_WALL_URL
import ru.nyxsed.postscan.core.util.Constants.findOrFirst
import ru.nyxsed.postscan.features.groups.presentation.GroupsScreen
import ru.nyxsed.postscan.features.preferences.presentation.PreferencesScreen
import ru.nyxsed.postscan.uikit.components.MAX_VISIBLE_IMAGES
import kotlin.math.absoluteValue

private val PLACEHOLDER_HEIGHT = 300.dp

/** Идентификатор вкладки с постами всех групп */
private const val ALL_GROUPS = 0L

/** На сколько постов вперёд заранее загружаются превью */
private const val PREFETCH_POSTS = 3

/**
 * Экран постов, входная точка приложения
 *
 */
val PostsScreen by navDestination<Unit> {
    val postsViewModel = koinViewModel<PostsViewModel>()
    val navController = navController()
    val state by postsViewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    val tabs = remember(state.groups, state.postCounts) {
        listOf(ALL_GROUPS) + state.groups.map { it.groupId }.filter { (state.postCounts[it] ?: 0) > 0 }
    }
    val currentTabs by rememberUpdatedState(tabs)
    val pagerState = rememberPagerState { currentTabs.size }
    val listStates = remember { mutableMapOf<Long, LazyListState>() }

    CollectUiEvent(
        uiEventFlow = postsViewModel.uiEventFlow,
        navController = navController,
        onScrollToTop = {
            listStates[currentTabs.getOrNull(pagerState.currentPage)]?.scrollToItem(0)
        },
        snackbarHostState = snackbarHostState,
    )

    PostsScreenContent(
        state = state,
        tabs = tabs,
        pagerState = pagerState,
        listStates = listStates,
        postsFor = postsViewModel::postsFor,
        processIntent = {
            postsViewModel.processIntent(it)
        },
        snackbarHostState = snackbarHostState,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostsScreenContent(
    state: PostsState,
    tabs: List<Long>,
    pagerState: PagerState,
    listStates: MutableMap<Long, LazyListState>,
    postsFor: (Long, SortOption) -> Flow<PagingData<Post>>,
    processIntent: (PostsIntent) -> Unit,
    snackbarHostState: SnackbarHostState,
) {
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    // у новой вкладки верхняя панель должна быть видна
    LaunchedEffect(pagerState.settledPage) {
        scrollBehavior.state.heightOffset = 0f
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            Column {
                PostsScreenBar(
                    onRefreshClicked = {
                        processIntent(PostsIntent.RefreshPosts)
                    },
                    onNavToGroupsClicked = {
                        processIntent(PostsIntent.Navigate(GroupsScreen))
                    },
                    onNavToSettingsClicked = {
                        processIntent(PostsIntent.Navigate(PreferencesScreen))
                    },
                    scrollBehavior = scrollBehavior,
                    showShowcase = !state.showedTutorial,
                    onShowcaseShowed = {
                        processIntent(PostsIntent.ShowedTutorial)
                    },
                    onSortClicked = {
                        if (state.sortOption == SortOption.ASCENDING) {
                            processIntent(PostsIntent.ChangeSorting(SortOption.DESCENDING))
                        } else {
                            processIntent(PostsIntent.ChangeSorting(SortOption.ASCENDING))
                        }
                    }
                )
                if (tabs.size > 1) {
                    GroupTabs(
                        tabs = tabs,
                        groups = state.groups,
                        postCounts = state.postCounts,
                        selectedIndex = pagerState.currentPage.coerceIn(0, tabs.lastIndex),
                        onTabClicked = { index ->
                            scope.launch {
                                if (index == pagerState.currentPage) {
                                    // повторное нажатие на вкладку - наверх списка
                                    listStates[tabs[index]]?.animateScrollToItem(0)
                                } else {
                                    pagerState.animateScrollToPage(index)
                                }
                            }
                        }
                    )
                }
                if (state.isRefreshing) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        },
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 80.dp) // поднимает выше
            )
        }
    ) { paddings ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .padding(paddings)
                .fillMaxSize(),
            // с ключами открытая вкладка не меняется, когда появляются или исчезают соседние
            key = { tabs.getOrElse(it) { index -> -index.toLong() - 1 } },
        ) { page ->
            val groupId = tabs.getOrNull(page) ?: return@HorizontalPager
            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { processIntent(PostsIntent.RefreshPosts) },
                modifier = Modifier.fillMaxSize(),
            ) {
                if (state.postCounts.isEmpty()) {
                    EmptyPosts(
                        hasGroups = state.groups.isNotEmpty(),
                        isRefreshing = state.isRefreshing,
                        processIntent = processIntent,
                    )
                } else {
                    state.sortOption?.let { sortOption ->
                        // при смене сортировки список и его позиция создаются заново
                        key(sortOption) {
                            PostsList(
                                groupId = groupId,
                                sortOption = sortOption,
                                state = state,
                                postsFor = postsFor,
                                listStates = listStates,
                                processIntent = processIntent,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PostsList(
    groupId: Long,
    sortOption: SortOption,
    state: PostsState,
    postsFor: (Long, SortOption) -> Flow<PagingData<Post>>,
    listStates: MutableMap<Long, LazyListState>,
    processIntent: (PostsIntent) -> Unit,
) {
    val posts = remember(groupId, sortOption) { postsFor(groupId, sortOption) }.collectAsLazyPagingItems()
    val listState = rememberLazyListState()

    DisposableEffect(groupId, listState) {
        listStates[groupId] = listState
        onDispose { listStates.remove(groupId, listState) }
    }

    PrefetchImages(listState = listState, posts = posts)

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(
            count = posts.itemCount,
            key = posts.itemKey { "${it.ownerId}_${it.postId}" }
        ) { index ->
            val item = posts[index]
            Box(
                modifier = Modifier
                    .animateItem()
            ) {
                if (item == null) {
                    // пост ещё не подгружен из базы
                    Spacer(
                        modifier = Modifier
                            .height(PLACEHOLDER_HEIGHT),
                    )
                } else {
                    PostCard(
                        post = item,
                        settingUseMihon = state.settingUseMihon,
                        onPostDeleteClicked = {
                            processIntent(PostsIntent.DeletePost(item))
                        },
                        onToVkClicked = {
                            processIntent(PostsIntent.OpenUri("${VK_WALL_URL}${item.ownerId}_${item.postId}"))
                        },
                        onToMihonClicked = {
                            processIntent(PostsIntent.OpenMihon(it))
                        },
                        onTextLongClick = {
                            processIntent(PostsIntent.CopyToClipboard(item.contentText))
                        },
                        onImageClicked = { content, contentIndex ->
                            processIntent(PostsIntent.NavigateToImagePager(content, contentIndex))
                        },
                        onCommentsClicked = {
                            processIntent(PostsIntent.NavigateToComments(item))
                        },
                        onGroupClicked = { post ->
                            val group = state.groups.findOrFirst { it.groupId == post.ownerId.absoluteValue }
                            processIntent(PostsIntent.OpenUri("${VK_URL}${group.screenName}"))
                        }
                    )
                }
            }
        }
    }
}

/** Заранее загружает превью следующих постов, чтобы при прокрутке они уже были в кэше */
@Composable
private fun PrefetchImages(
    listState: LazyListState,
    posts: LazyPagingItems<Post>,
) {
    val context = LocalContext.current
    LaunchedEffect(listState, posts) {
        snapshotFlow {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible to posts.itemCount
        }
            .distinctUntilChanged()
            .collect { (lastVisible, count) ->
                if (lastVisible < 0) return@collect
                for (index in lastVisible + 1..minOf(lastVisible + PREFETCH_POSTS, count - 1)) {
                    // peek не запускает подгрузку следующих страниц
                    posts.peek(index)?.content?.take(MAX_VISIBLE_IMAGES)?.forEach { content ->
                        if (content.urlMedium.isNotEmpty()) {
                            context.imageLoader.enqueue(
                                ImageRequest.Builder(context).data(content.urlMedium).build()
                            )
                        }
                    }
                }
            }
    }
}

@Composable
private fun EmptyPosts(
    hasGroups: Boolean,
    isRefreshing: Boolean,
    processIntent: (PostsIntent) -> Unit,
) {
    Column(
        // прокрутка нужна для жеста обновления
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.no_data_found),
            fontSize = 24.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
            text = stringResource(if (hasGroups) R.string.no_posts_hint else R.string.no_groups_hint),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Button(
            enabled = !isRefreshing,
            onClick = {
                processIntent(
                    if (hasGroups) PostsIntent.RefreshPosts else PostsIntent.Navigate(GroupsScreen)
                )
            }
        ) {
            Text(stringResource(if (hasGroups) R.string.load_posts else R.string.choose_groups))
        }
    }
}
