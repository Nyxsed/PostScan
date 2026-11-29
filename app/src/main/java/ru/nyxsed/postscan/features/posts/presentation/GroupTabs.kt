package ru.nyxsed.postscan.features.posts.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.core.domain.models.Group

/** Вкладки групп с количеством постов; id = 0 - вкладка всех групп */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupTabs(
    tabs: List<Long>,
    groups: List<Group>,
    postCounts: Map<Long, Int>,
    selectedIndex: Int,
    onTabClicked: (Int) -> Unit,
) {
    PrimaryScrollableTabRow(
        selectedTabIndex = selectedIndex,
        edgePadding = 8.dp,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        indicator = {
            TabRowDefaults.PrimaryIndicator(
                modifier = Modifier.tabIndicatorOffset(selectedIndex, matchContentSize = false),
                width = 48.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        },
    ) {
        tabs.forEachIndexed { index, groupId ->
            val group = groups.find { it.groupId == groupId }
            val count = if (group == null) postCounts.values.sum() else postCounts[groupId] ?: 0
            Tab(
                selected = index == selectedIndex,
                onClick = { onTabClicked(index) },
                selectedContentColor = MaterialTheme.colorScheme.onPrimary,
                unselectedContentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (group != null) {
                        AsyncImage(
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(24.dp)
                                .clip(CircleShape),
                            model = group.avatarUrl,
                            contentScale = ContentScale.Crop,
                            contentDescription = null,
                        )
                    }
                    Text(
                        modifier = Modifier.widthIn(max = 160.dp),
                        text = group?.name ?: stringResource(R.string.tab_all),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = if (index == selectedIndex) FontWeight.Bold else FontWeight.Normal,
                    )
                    Text(
                        modifier = Modifier.padding(start = 6.dp),
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}
