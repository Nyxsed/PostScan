package ru.nyxsed.postscan.features.groups.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.core.util.Constants.isValidDate
import ru.nyxsed.postscan.core.util.Constants.toStringDate
import ru.nyxsed.postscan.uikit.components.BasicButton
import ru.nyxsed.postscan.uikit.components.DatePickerTextField

/** Окно действий сразу над всеми группами */
@Composable
fun BulkActionsDialog(
    showDialog: Boolean,
    hasGroups: Boolean,
    isLoading: Boolean,
    showDeleteLiked: Boolean,
    isDeletingLiked: Boolean,
    onDeleteLikedClicked: () -> Unit,
    onDismiss: () -> Unit,
    onSetDateClicked: (String) -> Unit,
    onDownloadClicked: () -> Unit,
    onDeletePostsClicked: () -> Unit,
    onDeleteGroupsClicked: () -> Unit,
) {
    if (!showDialog) return

    var date by rememberSaveable { mutableStateOf(System.currentTimeMillis().toStringDate().replace(".", "")) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.bulk_actions),
                    style = MaterialTheme.typography.titleMedium
                )
                DatePickerTextField(
                    label = stringResource(R.string.last_fetch_date),
                    selectedDate = date,
                    onDateSelected = { date = it }
                )
                BasicButton(
                    label = stringResource(R.string.set_date_for_all_groups),
                    enabled = hasGroups && !isLoading && date.isValidDate(),
                    onClick = { onSetDateClicked(date) }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                BasicButton(
                    label = stringResource(R.string.download_all_groups),
                    enabled = hasGroups && !isLoading,
                    onClick = onDownloadClicked
                )
                if (showDeleteLiked) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    BasicButton(
                        label = stringResource(R.string.delete_liked_posts),
                        enabled = !isLoading && !isDeletingLiked,
                        onClick = onDeleteLikedClicked
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                BasicButton(
                    label = stringResource(R.string.delete_all_posts),
                    enabled = !isLoading,
                    onClick = onDeletePostsClicked
                )
                BasicButton(
                    label = stringResource(R.string.delete_all_groups),
                    enabled = hasGroups && !isLoading,
                    onClick = onDeleteGroupsClicked
                )
                TextButton(
                    modifier = Modifier.align(Alignment.End),
                    onClick = onDismiss
                ) {
                    Text(stringResource(R.string.close))
                }
            }
        }
    }
}
