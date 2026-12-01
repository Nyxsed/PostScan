package ru.nyxsed.postscan.features.posts.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.canopas.lib.showcase.IntroShowcase
import com.canopas.lib.showcase.component.ShowcaseStyle
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.uikit.components.DeleteModalDialog
import ru.nyxsed.postscan.uikit.ui.theme.AutoDeleteRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostsScreenBar(
    onRefreshClicked: () -> Unit,
    onNavToGroupsClicked: () -> Unit,
    onNavToSettingsClicked: () -> Unit,
    scrollBehavior: TopAppBarScrollBehavior,
    showShowcase: Boolean,
    onShowcaseShowed: () -> Unit,
    onSortClicked: () -> Unit,
    autoDeleteViewed: Boolean,
    onAutoDeleteViewedChanged: (Boolean) -> Unit,
) {
    var showAutoDeleteWarning by rememberSaveable { mutableStateOf(false) }
    DeleteModalDialog(
        title = stringResource(R.string.auto_delete_viewed_posts),
        description = stringResource(R.string.auto_delete_viewed_posts_warning),
        showDialog = showAutoDeleteWarning,
        onDismiss = { showAutoDeleteWarning = false },
        onConfirmClicked = {
            showAutoDeleteWarning = false
            onAutoDeleteViewedChanged(true)
        }
    )

    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        title = {
            Text(
                text = "Post Scan",
                color = MaterialTheme.colorScheme.onSurface,
                // на узком экране пять кнопок оставляют названию мало места
                fontSize = 20.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        scrollBehavior = scrollBehavior,
        actions = {
            // включённое удаление выделено красным кругом
            FilledIconToggleButton(
                checked = autoDeleteViewed,
                onCheckedChange = { isChecked ->
                    // включение только после предупреждения, выключение - сразу
                    if (isChecked) {
                        showAutoDeleteWarning = true
                    } else {
                        onAutoDeleteViewedChanged(false)
                    }
                },
                colors = IconButtonDefaults.filledIconToggleButtonColors(
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    checkedContainerColor = AutoDeleteRed,
                    checkedContentColor = Color.White,
                ),
            ) {
                Icon(
                    modifier = Modifier.size(24.dp),
                    painter = painterResource(R.drawable.ic_delete),
                    contentDescription = stringResource(R.string.auto_delete_viewed_posts),
                )
            }
            IntroShowcase(
                showIntroShowCase = showShowcase,
                dismissOnClickOutside = true,
                onShowCaseCompleted = onShowcaseShowed
            ) {
                IconButton(
                    onClick = onRefreshClicked,
                    modifier = Modifier.introShowCaseTarget(
                        index = 1,
                        style = ShowcaseStyle.Default.copy(
                            backgroundColor = Color(0xFF1C0A00),
                            backgroundAlpha = 0.98f,
                            targetCircleColor = Color.White
                        ),
                        content = {
                            Column {
                                Text(
                                    text = stringResource(R.string.tutorial_download),
                                    color = Color.White,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.tutorial_download_desc),
                                    color = Color.White,
                                    fontSize = 16.sp
                                )
                            }
                        }
                    ),
                ) {
                    Icon(
                        modifier = Modifier.size(24.dp),
                        painter = painterResource(R.drawable.ic_reload),
                        tint = MaterialTheme.colorScheme.onSurface,
                        contentDescription = null,
                    )
                }
                IconButton(
                    onClick = onNavToGroupsClicked,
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
                                    text = stringResource(R.string.tutorial_groups),
                                    color = Color.White,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.tutorial_groups_desc),
                                    color = Color.White,
                                    fontSize = 16.sp
                                )
                            }
                        }
                    ),
                ) {
                    Icon(
                        modifier = Modifier.size(24.dp),
                        painter = painterResource(R.drawable.ic_groups),
                        tint = MaterialTheme.colorScheme.onSurface,
                        contentDescription = null,
                    )
                }

                IconButton(
                    onClick = onSortClicked,
                    modifier = Modifier.introShowCaseTarget(
                        index = 3,
                        style = ShowcaseStyle.Default.copy(
                            backgroundColor = Color(0xFF1C0A00),
                            backgroundAlpha = 0.98f,
                            targetCircleColor = Color.White
                        ),
                        content = {
                            Column {
                                Text(
                                    text = stringResource(R.string.tutorial_sort),
                                    color = Color.White,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.tutorial_sort_desc),
                                    color = Color.White,
                                    fontSize = 16.sp
                                )
                            }
                        }
                    ),
                ) {
                    Icon(
                        modifier = Modifier.size(24.dp),
                        painter = painterResource(R.drawable.ic_sort),
                        tint = MaterialTheme.colorScheme.onSurface,
                        contentDescription = null,
                    )
                }
                IconButton(
                    onClick = onNavToSettingsClicked,
                    modifier = Modifier.introShowCaseTarget(
                        index = 2,
                        style = ShowcaseStyle.Default.copy(
                            backgroundColor = Color(0xFF1C0A00),
                            backgroundAlpha = 0.98f,
                            targetCircleColor = Color.White
                        ),
                        content = {
                            Column {
                                Text(
                                    text = stringResource(R.string.tutorial_settings),
                                    color = Color.White,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.tutorial_settings_desc),
                                    color = Color.White,
                                    fontSize = 16.sp
                                )
                            }
                        }
                    ),
                ) {
                    Icon(
                        modifier = Modifier.size(24.dp),
                        painter = painterResource(R.drawable.ic_settings),
                        tint = MaterialTheme.colorScheme.onSurface,
                        contentDescription = null,
                    )
                }
            }
        }
    )
}