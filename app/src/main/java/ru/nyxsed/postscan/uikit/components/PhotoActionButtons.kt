package ru.nyxsed.postscan.uikit.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.nyxsed.postscan.R

@Composable
fun VkButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        // Image, а не Icon: у логотипа свои цвета
        Image(
            modifier = Modifier.size(24.dp),
            painter = painterResource(R.drawable.vk_logo),
            contentDescription = stringResource(R.string.open_in_vk),
        )
    }
}

@Composable
fun SavePhotoButton(
    tint: Color,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(R.drawable.ic_save_photo),
            tint = tint,
            contentDescription = stringResource(R.string.save_to_saved_photos),
        )
    }
}
