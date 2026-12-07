package ru.nyxsed.postscan.features.changegroup.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.composegears.tiamat.compose.navArgs
import com.composegears.tiamat.compose.navController
import com.composegears.tiamat.compose.navDestination
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.core.domain.models.Group
import ru.nyxsed.postscan.core.event.CollectUiEvent
import ru.nyxsed.postscan.uikit.components.BackTopBar
import ru.nyxsed.postscan.uikit.components.BackgroundTaskCard
import ru.nyxsed.postscan.uikit.components.DatePickerTextField
import ru.nyxsed.postscan.uikit.components.DeleteModalDialog
import ru.nyxsed.postscan.uikit.components.DownloadModalDialog
import ru.nyxsed.postscan.uikit.components.SettingRow
import ru.nyxsed.postscan.uikit.components.SettingsActionRow
import ru.nyxsed.postscan.uikit.components.SettingsDivider
import ru.nyxsed.postscan.uikit.components.SettingsSection

/**
 * Экран редактирования группы
 */
val ChangeGroupScreen by navDestination<Group> {
    val group = navArgs()
    val changeGroupViewModel: ChangeGroupViewModel = koinViewModel(
        parameters = { parametersOf(group) },
        key = group.groupId.toString()
    )
    val navController = navController()
    val state by changeGroupViewModel.state.collectAsState()

    CollectUiEvent(
        uiEventFlow = changeGroupViewModel.uiEventFlow,
        navController = navController,
    )

    ChangeGroupScreenContent(
        state = state,
        processIntent = {
            changeGroupViewModel.processIntent(it)
        }
    )
}

@Composable
fun ChangeGroupScreenContent(
    state: ChangeGroupState,
    processIntent: (ChangeGroupIntent) -> Unit,
) {
    Scaffold(
        topBar = {
            BackTopBar(
                title = stringResource(R.string.group_settings_title),
                onBackClicked = { processIntent(ChangeGroupIntent.NavigateBack) }
            )
        },
        bottomBar = {
            BackgroundTaskCard(
                state = state.tasks,
                onCancelClicked = { processIntent(ChangeGroupIntent.CancelTasks) },
                onDismissClicked = { processIntent(ChangeGroupIntent.DismissTaskResult) },
                modifier = Modifier.navigationBarsPadding()
            )
        }
    ) { paddings ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddings)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 8.dp),
            ) {
                item {
                    SettingsSection(title = stringResource(R.string.group_section_main)) {
                        GroupHeader(
                            avatarUrl = state.avatarUrl,
                            groupName = state.groupName,
                            postCount = state.postCount,
                            onAvatarClicked = { processIntent(ChangeGroupIntent.OpenGroupUri) },
                        )
                        SettingsDivider()
                        OutlinedTextField(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            value = state.groupName,
                            onValueChange = { processIntent(ChangeGroupIntent.ChangeGroupName(it)) },
                            label = { Text(stringResource(R.string.group_name)) },
                            singleLine = true,
                        )
                    }
                }

                item {
                    SettingsSection(title = stringResource(R.string.group_section_loading)) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            DatePickerTextField(
                                label = stringResource(R.string.last_fetch_date),
                                selectedDate = state.lastFetchDate,
                                onDateSelected = { newDate -> processIntent(ChangeGroupIntent.ChangeLastFetchDate(newDate)) }
                            )
                        }
                        SettingsDivider()
                        SettingRow(
                            label = stringResource(R.string.keep_viewed_posts),
                            description = stringResource(R.string.keep_viewed_posts_desc),
                            checked = state.keepViewedPosts,
                            onCheckChange = { processIntent(ChangeGroupIntent.ChangeKeepViewedPosts(it)) }
                        )
                    }
                }

                item {
                    SettingsSection(title = stringResource(R.string.group_section_actions)) {
                        SettingsActionRow(
                            label = stringResource(R.string.download_posts),
                            onClick = { processIntent(ChangeGroupIntent.ToggleDownloadDialog) }
                        )
                        SettingsDivider()
                        SettingsActionRow(
                            label = stringResource(R.string.open_in_vk),
                            onClick = { processIntent(ChangeGroupIntent.OpenGroupUri) }
                        )
                        SettingsDivider()
                        SettingsActionRow(
                            label = stringResource(R.string.delete_posts),
                            destructive = true,
                            onClick = { processIntent(ChangeGroupIntent.ToggleDeleteDialog) }
                        )
                        if (state.canDeleteLiked) {
                            SettingsDivider()
                            SettingsActionRow(
                                label = stringResource(R.string.delete_liked_posts),
                                destructive = true,
                                enabled = !state.tasks.isActive,
                                onClick = { processIntent(ChangeGroupIntent.ToggleLikedCleanupDialog) }
                            )
                        }
                    }
                }
            }
        }

        DeleteModalDialog(
            title = stringResource(R.string.delete_liked_posts),
            description = stringResource(R.string.delete_liked_posts_group_question),
            showDialog = state.showLikedCleanupDialog,
            onDismiss = { processIntent(ChangeGroupIntent.ToggleLikedCleanupDialog) },
            onConfirmClicked = { processIntent(ChangeGroupIntent.DeleteLikedPosts) }
        )
        DownloadModalDialog(
            showDialog = state.showDownloadDialog,
            onDismiss = { processIntent(ChangeGroupIntent.ToggleDownloadDialog) },
            onDownloadClicked = { startDate, endDate -> processIntent(ChangeGroupIntent.LoadPosts(startDate, endDate)) }
        )
        DeleteModalDialog(
            title = stringResource(R.string.delete_posts),
            description = stringResource(R.string.do_you_want_to_delete_all_posts_for_this_group),
            showDialog = state.showDeleteDialog,
            onDismiss = { processIntent(ChangeGroupIntent.ToggleDeleteDialog) },
            onConfirmClicked = { processIntent(ChangeGroupIntent.DeleteGroupPosts) }
        )
    }
}

@Composable
private fun GroupHeader(
    avatarUrl: String,
    groupName: String,
    postCount: Int,
    onAvatarClicked: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            modifier = Modifier
                .clip(CircleShape)
                .size(56.dp)
                .clickable(onClick = onAvatarClicked),
            model = ImageRequest.Builder(LocalContext.current)
                .data(avatarUrl)
                .crossfade(true)
                .build(),
            contentDescription = stringResource(R.string.open_in_vk),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 16.dp)
        ) {
            Text(
                text = groupName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.group_post_count, postCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
