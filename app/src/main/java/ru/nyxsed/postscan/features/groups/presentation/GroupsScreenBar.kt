package ru.nyxsed.postscan.features.groups.presentation

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.nyxsed.postscan.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupsScreenBar(
    onSettingsClicked: () -> Unit,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        title = {
            Text(
                text = stringResource(R.string.groups_title),
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        scrollBehavior = scrollBehavior,
        actions = {
            IconButton(
                onClick = onSettingsClicked
            ) {
                Icon(
                    modifier = Modifier.size(24.dp),
                    imageVector = Icons.Filled.Settings,
                    tint = MaterialTheme.colorScheme.onSurface,
                    contentDescription = stringResource(R.string.bulk_actions),
                )
            }
        }
    )
}
