package ru.nyxsed.postscan.features.posts.presentation

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.core.domain.models.Content
import ru.nyxsed.postscan.core.domain.models.Post
import ru.nyxsed.postscan.core.util.Constants.toStringDate
import ru.nyxsed.postscan.uikit.components.MultipleImages
import ru.nyxsed.postscan.uikit.ui.theme.VkBlue

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PostCard(
    post: Post,
    settingUseMihon: Boolean,
    onPostDeleteClicked: (Post) -> Unit,
    onToVkClicked: (Post) -> Unit,
    onToMihonClicked: (String) -> Unit,
    onTextLongClick: (Post) -> Unit,
    onImageClicked: (List<Content>, Int) -> Unit,
    onCommentsClicked: (Post) -> Unit,
    onGroupClicked: (Post) -> Unit,
) {
    Card {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(color = MaterialTheme.colorScheme.secondary)
                .padding(8.dp)
        ) {
            PostHeader(
                post = post,
                onGroupClicked = onGroupClicked
            )
            Box(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .fillMaxWidth(),
            ) {
                MultipleImages(
                    listContent = post.content,
                    onImageClicked = {
                        onImageClicked(post.content, it)
                    }
                )
            }
            if (post.contentText.isNotEmpty()) {
                ExpandableText(
                    text = post.contentText,
                    onLongClick = {
                        onTextLongClick(post)
                    }
                )
            }
            if (post.content.filter { it.type == "album" }.isNotEmpty()) {
                Text(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .fillMaxWidth(),
                    text = stringResource(R.string.albums),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSecondary,
                )
                post.content
                    .filter { it.type == "album" }
                    .forEach {
                        Row(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(lerp(MaterialTheme.colorScheme.secondary, Color.Black, 0.1f)),
                            horizontalArrangement = Arrangement.Start,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(8.dp)
                                    .combinedClickable(
                                        onClick = { },
                                        onLongClick = {
                                            onTextLongClick(post)
                                        }
                                    ),
                                text = it.title,
                                color = MaterialTheme.colorScheme.onSecondary,
                            )
                            if (settingUseMihon) {
                                IconButton(
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .size(24.dp),
                                    onClick = {
                                        onToMihonClicked(it.title)
                                    }
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_mihon),
                                        tint = MaterialTheme.colorScheme.onSecondary,
                                        contentDescription = null
                                    )
                                }
                            }
                        }
                    }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                IconButton(
                    onClick = {
                        onToVkClicked(post)
                    }
                ) {
                    Image(
                        modifier = Modifier
                            .size(24.dp),
                        painter = painterResource(R.drawable.vk_logo),
                        contentDescription = null
                    )
                }
                if (settingUseMihon && post.contentText.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            onToMihonClicked(post.contentText)
                        }
                    ) {
                        Icon(
                            modifier = Modifier
                                .size(24.dp),
                            painter = painterResource(R.drawable.ic_mihon),
                            tint = MaterialTheme.colorScheme.onSecondary,
                            contentDescription = null
                        )
                    }
                }
                Spacer(
                    modifier = Modifier
                        .weight(1f)
                )
                IconButton(
                    onClick = {
                        onPostDeleteClicked(post)
                    }
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_delete),
                        tint = MaterialTheme.colorScheme.onSecondary,
                        contentDescription = null
                    )
                }
                IconButton(
                    onClick = {
                        onCommentsClicked(post)
                    }
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_comment),
                        tint = MaterialTheme.colorScheme.onSecondary,
                        contentDescription = null
                    )
                }
            }
        }
    }
}

private const val COLLAPSED_LINES = 6

/** Длинный текст свёрнут и раскрывается по нажатию, долгое нажатие копирует его */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExpandableText(
    text: String,
    onLongClick: () -> Unit,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    var isOverflowing by remember { mutableStateOf(false) }
    val canToggle = isOverflowing || isExpanded

    Column(
        modifier = Modifier
            .padding(top = 8.dp)
            .fillMaxWidth()
            .combinedClickable(
                onClick = { if (canToggle) isExpanded = !isExpanded },
                onLongClick = onLongClick
            )
    ) {
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSecondary,
            maxLines = if (isExpanded) Int.MAX_VALUE else COLLAPSED_LINES,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (!isExpanded) isOverflowing = it.hasVisualOverflow }
        )
        if (canToggle) {
            Text(
                modifier = Modifier.padding(top = 4.dp),
                text = stringResource(if (isExpanded) R.string.collapse else R.string.show_more),
                color = MaterialTheme.colorScheme.onSecondary,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun PostHeader(
    post: Post,
    onGroupClicked: (Post) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        AsyncImage(
            modifier = Modifier
                .clip(CircleShape)
                .size(50.dp)
                .clickable(
                    onClick = {
                        onGroupClicked(post)
                    }
                ),
            model = ImageRequest.Builder(LocalContext.current)
                .data(post.ownerImageUrl)
                .crossfade(true)
                .build(),
            contentDescription = null,
        )
        if (post.haveReposts) {
            Icon(
                modifier = Modifier
                    .padding(start = 8.dp)
                    .size(25.dp),
                painter = painterResource(R.drawable.ic_arrow_repost),
                contentDescription = null,
                tint = VkBlue
            )
        }
        Column(
            modifier = Modifier
                .padding(start = 8.dp)
                .weight(1f)
        ) {
            Text(
                text = post.ownerName,
                color = MaterialTheme.colorScheme.onSecondary,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = post.publicationDate.toStringDate(),
                color = MaterialTheme.colorScheme.onSecondary,
                style = MaterialTheme.typography.titleSmall
            )
        }
    }
}