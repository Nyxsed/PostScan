package ru.nyxsed.postscan.uikit.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.features.imagepager.domain.model.ImageSearchMatch
import kotlin.math.roundToInt

/**
 * Результаты SauceNAO: похожие работы и варианты названия манги на разных языках.
 * Название можно сразу отправить в поиск Mihon
 */
@Composable
fun ImageSearchResultsDialog(
    matches: List<ImageSearchMatch>,
    onDismiss: () -> Unit,
    onSearchMihon: (String) -> Unit,
    onOpenSource: (String) -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.image_search_results_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Column(
                    modifier = Modifier
                        .padding(vertical = 8.dp)
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    matches.forEachIndexed { index, match ->
                        if (index > 0) HorizontalDivider()
                        ImageSearchMatchItem(
                            match = match,
                            onSearchMihon = onSearchMihon,
                            onOpenSource = onOpenSource,
                        )
                    }
                }
                TextButton(
                    modifier = Modifier.align(Alignment.End),
                    onClick = onDismiss,
                ) {
                    Text(stringResource(R.string.close))
                }
            }
        }
    }
}

@Composable
private fun ImageSearchMatchItem(
    match: ImageSearchMatch,
    onSearchMihon: (String) -> Unit,
    onOpenSource: (String) -> Unit,
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(
                    R.string.image_search_match_similarity,
                    match.similarity.roundToInt(),
                ),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            match.site?.let { site ->
                Text(
                    modifier = Modifier.padding(start = 8.dp),
                    text = site,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        match.titles.forEach { title ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    modifier = Modifier.weight(1f),
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                )
                TextButton(onClick = { onSearchMihon(title) }) {
                    Text(stringResource(R.string.image_search_search_mihon))
                }
            }
        }
        match.author?.let { author ->
            Text(
                text = author,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        match.sourceUrl?.let { url ->
            TextButton(onClick = { onOpenSource(url) }) {
                Text(stringResource(R.string.image_search_open_source))
            }
        }
    }
}
