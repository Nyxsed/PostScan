package ru.nyxsed.postscan.features.preferences.presentation

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vk.id.VKID
import com.vk.id.logout.VKIDLogoutCallback
import com.vk.id.logout.VKIDLogoutFail
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.core.domain.models.BackupResult
import ru.nyxsed.postscan.core.domain.models.SettingKey
import ru.nyxsed.postscan.core.domain.repository.PhotoTokenStore
import ru.nyxsed.postscan.core.domain.usecase.GetResourceUseCase
import ru.nyxsed.postscan.core.domain.usecase.GetSettingBooleanFlowUseCase
import ru.nyxsed.postscan.core.domain.usecase.GetVkAccountUseCase
import ru.nyxsed.postscan.core.domain.usecase.SetSettingBooleanUseCase
import ru.nyxsed.postscan.core.domain.util.ErrorLog
import ru.nyxsed.postscan.core.event.UiEvent
import ru.nyxsed.postscan.features.login.presentation.LoginScreen
import ru.nyxsed.postscan.features.preferences.domain.usecase.ExportDbUseCase
import ru.nyxsed.postscan.features.preferences.domain.usecase.ImportDbUseCase

class PreferencesViewModel(
    private val getSettingBooleanFlowUseCase: GetSettingBooleanFlowUseCase,
    private val setSettingBooleanUseCase: SetSettingBooleanUseCase,
    private val exportDbUseCase: ExportDbUseCase,
    private val importDbUseCase: ImportDbUseCase,
    private val getResourceUseCase: GetResourceUseCase,
    private val getVkAccountUseCase: GetVkAccountUseCase,
    private val errorLog: ErrorLog,
    private val photoTokenStore: PhotoTokenStore,
) : ViewModel() {

    private val _uiEventFlow = MutableSharedFlow<UiEvent>(replay = 0, extraBufferCapacity = 1)
    val uiEventFlow: SharedFlow<UiEvent> = _uiEventFlow.asSharedFlow()

    private val _state = MutableStateFlow(PreferencesState())
    val state: StateFlow<PreferencesState> = _state.asStateFlow()

    fun processIntent(intent: PreferencesIntent) {
        viewModelScope.launch {
            when (intent) {
                is PreferencesIntent.ExportDB -> exportDataBaseToFile(intent.uri)
                is PreferencesIntent.ImportDB -> importDataBaseFromFile(intent.uri)
                PreferencesIntent.Logout -> logOut()
                PreferencesIntent.Login -> _uiEventFlow.emit(UiEvent.NavigateTo(LoginScreen))
                PreferencesIntent.RefreshAccount -> refreshAccount()
                PreferencesIntent.NavigateBack -> _uiEventFlow.emit(UiEvent.NavigateBack())
                PreferencesIntent.ResetTutorial -> resetTutorials()
                PreferencesIntent.ShowErrorLog -> _state.update { it.copy(errorLog = errorLog.read()) }
                PreferencesIntent.HideErrorLog -> _state.update { it.copy(errorLog = null) }
                PreferencesIntent.ClearErrorLog -> {
                    errorLog.clear()
                    _state.update { it.copy(errorLog = emptyList()) }
                }
                is PreferencesIntent.ToggleSetting -> setSettingBooleanUseCase(intent.key, intent.value)
            }
        }
    }

    init {
        observeBooleanSettings()
    }

    private fun observeBooleanSettings() {
        observeBooleanSetting(SettingKey.USE_MIHON) { setting ->
            _state.update { it.copy(useMihon = setting) }
        }
        observeBooleanSetting(SettingKey.NOT_LOAD_LIKED_POSTS) { setting ->
            _state.update { it.copy(notLoadLikedPosts = setting) }
        }
    }

    private fun observeBooleanSetting(key: SettingKey, apply: (Boolean) -> Unit) {
        viewModelScope.launch {
            getSettingBooleanFlowUseCase(key)
                .distinctUntilChanged()
                .collect { setting ->
                    apply(setting)
                }
        }
    }

    private fun refreshAccount() {
        _state.update { it.copy(account = getVkAccountUseCase()) }
    }

    private fun logOut() {
        viewModelScope.launch {
            VKID.instance.logout(object : VKIDLogoutCallback {
                override fun onSuccess() {
                    photoTokenStore.clear()
                    viewModelScope.launch {
                        refreshAccount()
                        _uiEventFlow.emit(UiEvent.ShowToast(getResourceUseCase(R.string.log_out_message)))
                    }
                }

                override fun onFail(fail: VKIDLogoutFail) {
                    viewModelScope.launch {
                        _uiEventFlow.emit(UiEvent.ShowToast(fail.description))
                    }
                }
            })

        }
    }

    private fun exportDataBaseToFile(uri: Uri) {
        runBackupOperation {
            when (exportDbUseCase(uri)) {
                BackupResult.SUCCESS -> R.string.export_db_message
                BackupResult.INVALID_FILE, BackupResult.FAILURE -> R.string.export_db_fail
            }
        }
    }

    private fun importDataBaseFromFile(uri: Uri) {
        runBackupOperation {
            when (importDbUseCase(uri)) {
                BackupResult.SUCCESS -> R.string.import_db_message
                BackupResult.INVALID_FILE -> R.string.import_db_invalid_file
                BackupResult.FAILURE -> R.string.import_db_fail
            }
        }
    }

    // одновременно выполняется только одна операция с резервной копией
    private fun runBackupOperation(operation: suspend () -> Int) {
        if (_state.value.isBackupInProgress) return
        _state.update { it.copy(isBackupInProgress = true) }
        viewModelScope.launch {
            val messageId = operation()
            _state.update { it.copy(isBackupInProgress = false) }
            _uiEventFlow.emit(UiEvent.ShowToast(getResourceUseCase(messageId)))
        }
    }

    private fun resetTutorials() {
        viewModelScope.launch {
            setSettingBooleanUseCase(SettingKey.SHOWED_TUTORIAL_POSTS, false)
            setSettingBooleanUseCase(SettingKey.SHOWED_TUTORIAL_GROUPS, false)
            setSettingBooleanUseCase(SettingKey.SHOWED_TUTORIAL_IMAGE, false)
        }
    }
}