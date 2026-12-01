package ru.nyxsed.postscan.uikit.components

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.core.domain.models.Group
import ru.nyxsed.postscan.core.util.Constants.toStringDate
import ru.nyxsed.postscan.uikit.ui.theme.ExistingGroupDark
import ru.nyxsed.postscan.uikit.ui.theme.Green80
import ru.nyxsed.postscan.uikit.ui.theme.SoftGreen80

@Composable
fun GroupCard(
    group: Group,
    deleteEnabled: Boolean,
    existingGroup: Boolean = false,
    postCount: Int? = null,
    errorMessage: String? = null,
    onGroupDeleteClicked: (Group) -> Unit,
    onGroupClicked: (Group) -> Unit,
) {
    val dark = isSystemInDarkTheme()
    val background = when {
        errorMessage != null -> MaterialTheme.colorScheme.errorContainer
        existingGroup -> if (dark) ExistingGroupDark else SoftGreen80
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = when {
        errorMessage != null -> MaterialTheme.colorScheme.onErrorContainer
        existingGroup && dark -> MaterialTheme.colorScheme.onSurface
        existingGroup -> Color(0xFF0B2A12)
        else -> MaterialTheme.colorScheme.onSurface
    }

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    onGroupClicked(group)
                }
                .padding(12.dp)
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
                        .size(50.dp),
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(group.avatarUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                )
                Column(
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .weight(1f)
                ) {
                    Text(
                        text = group.name,
                        color = contentColor,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (deleteEnabled) {
                        Text(
                            text = group.lastFetchDate.toStringDate(),
                            color = contentColor,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    if (postCount != null) {
                        Text(
                            text = stringResource(R.string.group_post_count, postCount),
                            color = contentColor,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    if (errorMessage != null) {
                        Text(
                            text = stringResource(R.string.group_load_error, errorMessage),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (deleteEnabled) {
                    IconButton(
                        onClick = {
                            onGroupDeleteClicked(group)
                        }
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = null,
                            tint = contentColor
                        )
                    }
                } else if (existingGroup) {
                    Icon(
                        painter = painterResource(R.drawable.ic_checkmark),
                        contentDescription = null,
                        tint = Green80
                    )
                }
            }
        }
    }
}