package ru.nyxsed.postscan.core.event

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import com.composegears.tiamat.compose.back
import com.composegears.tiamat.compose.navigate
import com.composegears.tiamat.navigation.NavController
import com.composegears.tiamat.navigation.NavDestination
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.core.util.Constants.MANGA_SEARCH_ACTION
import java.io.File

/**
 * Собирает UI-события из ViewModel
 *
 */
@Composable
fun CollectUiEvent(
    uiEventFlow: Flow<UiEvent>,
    navController: NavController? = null,
    onScrollToTop: (suspend () -> Unit)? = null,
    snackbarHostState: SnackbarHostState? = null,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val clipboardManager = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current

    val currentOnScrollToTop by rememberUpdatedState(onScrollToTop)

    LaunchedEffect(uiEventFlow) {
        uiEventFlow.collect { event ->
            when (event) {
                is UiEvent.ShowToast -> Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()

                is UiEvent.Scroll -> {
                    launch {
                        currentOnScrollToTop?.invoke()
                    }
                }

                is UiEvent.NavigateBack ->
                    navController?.back()

                is UiEvent.NavigateTo<*> -> {
                    val destination = event.destination as NavDestination<Any>
                    navController?.navigate(destination, event.navArgs)
                }

                is UiEvent.OpenUrl ->
                    uriHandler?.openUri(event.url)

                is UiEvent.OpenMihon -> {
                    val intent = Intent().apply {
                        action = MANGA_SEARCH_ACTION
                        val cleanedText = event.query
                            .replace(Regex("\\r?\\n"), " ")
                            .replace(Regex("[\\p{So}\\p{Cn}]|[\\uD800-\\uDBFF][\\uDC00-\\uDFFF]"), "")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        putExtra("query", cleanedText)
                    }
                    try {
                        context.startActivity(intent)
                    } catch (e: ActivityNotFoundException) {
                        Toast.makeText(context, R.string.mihon_not_found, Toast.LENGTH_SHORT).show()
                    }
                }

                is UiEvent.CopyToClipboard -> {
                    clipboardManager.setText(
                        annotatedString = AnnotatedString(event.text)
                    )
                }

                is UiEvent.ShareImage -> {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        File(event.path),
                    )
                    fun shareIntent() = Intent(Intent.ACTION_SEND).apply {
                        type = event.mimeType
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_TEXT, event.text)
                        clipData = ClipData.newRawUri("image", uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val targetPackage = event.packageName
                    if (targetPackage != null) {
                        try {
                            context.startActivity(shareIntent().setPackage(targetPackage))
                        } catch (e: ActivityNotFoundException) {
                            // приложение не установлено — показываем общий выбор
                            context.startActivity(
                                Intent.createChooser(
                                    shareIntent(),
                                    context.getString(R.string.image_search_chooser_title),
                                )
                            )
                        }
                    } else {
                        context.startActivity(
                            Intent.createChooser(
                                shareIntent(),
                                context.getString(R.string.image_search_chooser_title),
                            )
                        )
                    }
                }

                is UiEvent.ShowSnackbar -> {
                    // showSnackbar приостанавливается, пока snackbar на экране,
                    // поэтому запускаем отдельно, чтобы не задерживать следующие события
                    launch {
                        snackbarHostState?.currentSnackbarData?.dismiss()
                        val snackbarResult = snackbarHostState?.showSnackbar(
                            message = resources.getString(event.messageID),
                            actionLabel = resources.getString(event.actionLabelID),
                            duration = SnackbarDuration.Short
                        )
                        if (snackbarResult == SnackbarResult.ActionPerformed) {
                            event.onAction()
                        }
                    }
                }
            }
        }
    }
}