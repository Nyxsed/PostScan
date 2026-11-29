package ru.nyxsed.postscan.features.login.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.core.domain.usecase.GetResourceUseCase
import ru.nyxsed.postscan.core.event.UiEvent

class LoginViewModel(
    private val getResourceUseCase: GetResourceUseCase,
) : ViewModel() {
    private val _uiEventFlow = MutableSharedFlow<UiEvent>(replay = 0, extraBufferCapacity = 1)
    val uiEventFlow: SharedFlow<UiEvent> = _uiEventFlow.asSharedFlow()

    private val _state = MutableStateFlow(LoginState())
    val state = _state.asStateFlow()

    fun processIntent(intent: LoginIntent) {
        when (intent) {
            LoginIntent.NavigateBack -> navigateBack()
            LoginIntent.LoggedIn -> onLoggedIn()
            // ошибка остаётся на экране, пока пользователь не повторит вход
            is LoginIntent.ShowError -> _state.update { it.copy(errorMessage = intent.errorDesc) }
        }
    }

    private fun onLoggedIn() {
        viewModelScope.launch {
            _state.update { it.copy(errorMessage = null) }
            _uiEventFlow.emit(UiEvent.ShowToast(getResourceUseCase(R.string.login_success)))
            _uiEventFlow.emit(UiEvent.NavigateBack())
        }
    }

    private fun navigateBack() {
        viewModelScope.launch {
            _uiEventFlow.emit(UiEvent.NavigateBack())
        }
    }
}
