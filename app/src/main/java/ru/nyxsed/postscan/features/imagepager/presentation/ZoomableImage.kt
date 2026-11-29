package ru.nyxsed.postscan.features.imagepager.presentation

import androidx.compose.animation.core.snap
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import coil3.request.ImageRequest
import coil3.request.crossfade
import me.saket.telephoto.ExperimentalTelephotoApi
import me.saket.telephoto.flick.FlickToDismiss
import me.saket.telephoto.flick.FlickToDismissState
import me.saket.telephoto.flick.rememberFlickToDismissState
import me.saket.telephoto.zoomable.ZoomSpec
import me.saket.telephoto.zoomable.coil3.ZoomableAsyncImage
import me.saket.telephoto.zoomable.rememberZoomableImageState
import me.saket.telephoto.zoomable.rememberZoomableState
import ru.nyxsed.postscan.R

private const val MAX_ZOOM = 5f
private const val MIN_ZOOM_FRACTION = 0.01f

// доля высоты картинки, после которой свайп вниз или вверх закрывает просмотр
private const val DISMISS_THRESHOLD = 0.2f

/** Сообщает, касаются ли экрана, не перехватывая жесты */
private fun Modifier.observeTouches(onChanged: (Boolean) -> Unit): Modifier =
    pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            onChanged(true)
            try {
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                } while (event.changes.any { it.pressed })
            } finally {
                onChanged(false)
            }
        }
    }

/**
 * Картинка с жестами как в обычной галерее: щипок и двойное нажатие увеличивают её,
 * увеличенная перемещается с инерцией и с её края листается галерея,
 * а свайп вниз или вверх по не увеличенной закрывает просмотр.
 *
 * Пока грузится [imageUrl], показывается [previewUrl], уже загруженная в ленте.
 */
@OptIn(ExperimentalTelephotoApi::class)
@Composable
fun ZoomableImage(
    previewUrl: String,
    imageUrl: String,
    isCurrentPage: Boolean,
    onTap: () -> Unit,
    onDismiss: () -> Unit,
) {
    val zoomableState = rememberZoomableState(zoomSpec = ZoomSpec(maxZoomFactor = MAX_ZOOM))
    val imageState = rememberZoomableImageState(zoomableState)
    val flickState = rememberFlickToDismissState(dismissThresholdRatio = DISMISS_THRESHOLD, rotateOnDrag = false)
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    // при возврате к картинке она снова показывается целиком
    LaunchedEffect(isCurrentPage) {
        if (!isCurrentPage) zoomableState.resetZoom(animationSpec = snap())
    }

    val gestureState = flickState.gestureState
    LaunchedEffect(gestureState) {
        if (gestureState is FlickToDismissState.GestureState.Dismissing) currentOnDismiss()
    }

    val context = LocalContext.current
    var attempt by remember(imageUrl) { mutableIntStateOf(0) }
    var isFailed by remember(imageUrl, attempt) { mutableStateOf(false) }

    // увеличенную картинку вертикальный свайп только перемещает. Переключать это можно лишь
    // когда пальцы убраны: смена enabled пересоздаёт обработку касаний и обрывает щипок
    var isTouched by remember { mutableStateOf(false) }
    var canDismiss by remember { mutableStateOf(true) }
    LaunchedEffect(zoomableState) {
        snapshotFlow { isTouched to ((zoomableState.zoomFraction ?: 0f) < MIN_ZOOM_FRACTION) }
            .collect { (touched, isNotZoomed) ->
                if (!touched) canDismiss = isNotZoomed
            }
    }

    FlickToDismiss(
        state = flickState,
        modifier = Modifier
            .fillMaxSize()
            .observeTouches { isTouched = it },
        enabled = canDismiss,
    ) {
        key(attempt) {
            ZoomableAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(imageUrl.ifEmpty { previewUrl })
                    .placeholderMemoryCacheKey(previewUrl)
                    .crossfade(true)
                    .listener(
                        onError = { _, _ -> isFailed = true },
                        onSuccess = { _, _ -> isFailed = false },
                    )
                    .build(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                state = imageState,
                contentScale = ContentScale.Fit,
                onClick = { onTap() },
            )
        }

        Box(
            modifier = Modifier.align(Alignment.Center),
            contentAlignment = Alignment.Center
        ) {
            if (isFailed) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = stringResource(R.string.image_load_error), color = Color.White)
                    Button(onClick = { attempt++ }) {
                        Text(stringResource(R.string.retry))
                    }
                }
            } else if (!imageState.isImageDisplayed) {
                CircularProgressIndicator(color = Color.White)
            }
        }
    }
}
