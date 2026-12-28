package ru.nyxsed.postscan.core.event

import com.composegears.tiamat.navigation.NavDestination

/**
 * UI-события, отправляемые из ViewModel
 *
 * Используются для однократных действий: тост, навигация, скролл,
 * буфер обмена, открытие ссылок
 */
sealed class UiEvent {
    class ShowToast(val message: String) : UiEvent()
    class OpenUrl(val url: String) : UiEvent()
    class NavigateBack() : UiEvent()
    class NavigateTo<T : Any>(val destination: NavDestination<T>, val navArgs: T? = null) : UiEvent()
    class Scroll() : UiEvent()
    class OpenMihon(val query: String) : UiEvent()
    class CopyToClipboard(val text: String) : UiEvent()
    class ShareImage(val path: String, val mimeType: String, val text: String, val packageName: String? = null) : UiEvent()
    class ShowSnackbar(val messageID: Int, val actionLabelID: Int, val onAction:() -> Unit) : UiEvent()
}