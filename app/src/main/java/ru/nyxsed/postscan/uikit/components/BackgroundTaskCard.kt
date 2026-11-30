package ru.nyxsed.postscan.uikit.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.core.domain.background.BackgroundTasksState
import ru.nyxsed.postscan.core.presentation.taskDetails
import ru.nyxsed.postscan.core.presentation.taskResultTitle
import ru.nyxsed.postscan.core.presentation.taskTitle

/** Ход фоновой задачи, а после неё - итог */
@Composable
fun BackgroundTaskCard(
    state: BackgroundTasksState,
    onCancelClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!state.isActive && state.result == null) return
    val context = LocalContext.current

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 4.dp)
        ) {
            val result = state.result
            if (state.isActive) {
                val progress = state.progress
                val type = progress?.type ?: state.waitingType
                if (type != null) {
                    Text(text = context.taskTitle(type), style = MaterialTheme.typography.titleSmall)
                }
                val progressModifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                if (progress == null) {
                    LinearProgressIndicator(modifier = progressModifier)
                    Text(stringResource(R.string.task_waiting))
                } else {
                    LinearProgressIndicator(
                        modifier = progressModifier,
                        progress = { progress.percent / 100f }
                    )
                    Text(text = progress.groupName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(context.taskDetails(progress))
                }
                TextButton(
                    modifier = Modifier.align(Alignment.End),
                    onClick = onCancelClicked
                ) {
                    Text(stringResource(R.string.stop))
                }
            } else if (result != null) {
                Text(text = context.taskResultTitle(result), style = MaterialTheme.typography.titleSmall)
                Text(context.taskDetails(result))
                TextButton(
                    modifier = Modifier.align(Alignment.End),
                    onClick = onDismissClicked
                ) {
                    Text(stringResource(R.string.close))
                }
            }
        }
    }
}
