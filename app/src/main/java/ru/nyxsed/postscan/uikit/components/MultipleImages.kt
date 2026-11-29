package ru.nyxsed.postscan.uikit.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import ru.nyxsed.postscan.core.domain.models.Content

/** Сколько картинок видно в посте, остальные доступны в галерее */
const val MAX_VISIBLE_IMAGES = 9

private val SPACING = 2.dp

// слишком высокие и слишком широкие картинки обрезаются
private const val MIN_ASPECT_RATIO = 0.75f
private const val MAX_ASPECT_RATIO = 1.9f
private const val DEFAULT_ASPECT_RATIO = 4f / 3f

/** Индексы картинок по рядам */
private fun rowsFor(count: Int): List<List<Int>> {
    val rowSizes = when (count) {
        2 -> listOf(2)
        4 -> listOf(2, 2)
        5 -> listOf(2, 3)
        6 -> listOf(3, 3)
        7 -> listOf(2, 2, 3)
        8 -> listOf(2, 3, 3)
        else -> listOf(3, 3, 3)
    }
    var next = 0
    return rowSizes.map { size -> List(size) { next++ } }
}

@Composable
fun MultipleImages(
    listContent: List<Content>,
    onImageClicked: (Int) -> Unit,
) {
    if (listContent.isEmpty()) return

    val shape = RoundedCornerShape(8.dp)
    val hiddenCount = listContent.size - MAX_VISIBLE_IMAGES

    @Composable
    fun Tile(index: Int, modifier: Modifier) {
        ImageItem(
            modifier = modifier,
            content = listContent[index],
            hiddenCount = if (index == MAX_VISIBLE_IMAGES - 1) hiddenCount else 0,
            onImageClicked = { onImageClicked(index) }
        )
    }

    when (listContent.size) {
        1 -> {
            val content = listContent[0]
            val aspectRatio = if (content.width > 0 && content.height > 0) {
                (content.width.toFloat() / content.height).coerceIn(MIN_ASPECT_RATIO, MAX_ASPECT_RATIO)
            } else {
                DEFAULT_ASPECT_RATIO
            }
            Tile(
                index = 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(aspectRatio)
                    .clip(shape)
            )
        }

        // одна крупная картинка и две поменьше
        3 -> Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .clip(shape),
            horizontalArrangement = Arrangement.spacedBy(SPACING)
        ) {
            Tile(0, Modifier.weight(2f).fillMaxHeight())
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(SPACING)
            ) {
                Tile(1, Modifier.weight(1f).fillMaxWidth())
                Tile(2, Modifier.weight(1f).fillMaxWidth())
            }
        }

        else -> {
            val rows = rowsFor(listContent.size.coerceAtMost(MAX_VISIBLE_IMAGES))
            val rowHeight = when (rows.size) {
                1 -> 220.dp
                2 -> 160.dp
                else -> 120.dp
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape),
                verticalArrangement = Arrangement.spacedBy(SPACING)
            ) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(rowHeight),
                        horizontalArrangement = Arrangement.spacedBy(SPACING)
                    ) {
                        row.forEach { index ->
                            Tile(index, Modifier.weight(1f).fillMaxHeight())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImageItem(
    modifier: Modifier,
    content: Content,
    hiddenCount: Int,
    onImageClicked: () -> Unit,
) {
    Box(
        modifier = modifier
            // фон служит заглушкой, пока картинка загружается
            .background(Color.Black.copy(alpha = 0.15f))
            .clickable(onClick = onImageClicked),
        contentAlignment = Alignment.TopEnd
    ) {
        AsyncImage(
            modifier = Modifier
                .fillMaxSize(),
            model = ImageRequest.Builder(LocalContext.current)
                .data(content.urlMedium)
                .crossfade(true)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
        )
        if (content.type in listOf("video", "album", "doc")) {
            Box(
                modifier = Modifier
                    .padding(4.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
            ) {
                Icon(
                    modifier = Modifier
                        .padding(4.dp)
                        .fillMaxSize(),
                    imageVector = if (content.type == "album") Icons.Filled.DateRange else Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = Color.White
                )
            }
        }
        if (hiddenCount > 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "+$hiddenCount",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium
                )
            }
        }
    }
}
