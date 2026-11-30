package ru.nyxsed.postscan.uikit.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.uikit.ui.theme.LikedHeart

private const val UNKNOWN_ALPHA = 0.5f

/**
 * Сердце показывает, стоит ли лайк в VK: красное или пустое, а по нажатию открывает VK,
 * где лайк можно поставить или снять.
 *
 * [isLiked] равен null, пока состояние неизвестно: тогда сердце приглушено, но нажимается
 */
@Composable
fun LikeButton(
    isLiked: Boolean?,
    emptyTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = stringResource(
        when (isLiked) {
            true -> R.string.liked
            false -> R.string.not_liked
            null -> R.string.like_unknown
        }
    )
    IconButton(
        modifier = modifier,
        onClick = onClick,
    ) {
        Icon(
            imageVector = if (isLiked == true) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            tint = when (isLiked) {
                true -> LikedHeart
                false -> emptyTint
                null -> emptyTint.copy(alpha = UNKNOWN_ALPHA)
            },
            contentDescription = stringResource(R.string.like_open_in_vk, state),
        )
    }
}
