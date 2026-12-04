package ru.nyxsed.postscan.uikit.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.uikit.ui.theme.LikedHeart

private const val UNKNOWN_ALPHA = 0.5f

/**
 * Сердце показывает, стоит ли лайк в VK: красное или пустое. Не нажимается,
 * поставить или снять лайк можно в VK.
 *
 * [isLiked] равен null, пока состояние неизвестно: тогда сердце приглушено
 */
@Composable
fun LikeIndicator(
    isLiked: Boolean?,
    emptyTint: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        // размер как у соседних кнопок
        modifier = modifier.size(48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (isLiked == true) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            tint = when (isLiked) {
                true -> LikedHeart
                false -> emptyTint
                null -> emptyTint.copy(alpha = UNKNOWN_ALPHA)
            },
            contentDescription = stringResource(
                when (isLiked) {
                    true -> R.string.liked
                    false -> R.string.not_liked
                    null -> R.string.like_unknown
                }
            ),
        )
    }
}
