package ru.nyxsed.postscan.features.preferences.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil3.compose.AsyncImage
import com.composegears.tiamat.compose.navController
import com.composegears.tiamat.compose.navDestination
import org.koin.androidx.compose.koinViewModel
import ru.nyxsed.postscan.BuildConfig
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.core.domain.models.SettingKey
import ru.nyxsed.postscan.core.domain.models.VkAccount
import ru.nyxsed.postscan.core.event.CollectUiEvent
import ru.nyxsed.postscan.uikit.components.BackTopBar
import ru.nyxsed.postscan.uikit.components.CenteredLoadingIndicator
import ru.nyxsed.postscan.uikit.components.DeleteModalDialog
import ru.nyxsed.postscan.uikit.components.SettingRow
import ru.nyxsed.postscan.uikit.components.SettingsActionRow
import ru.nyxsed.postscan.uikit.components.SettingsDivider
import ru.nyxsed.postscan.uikit.components.SettingsInfoRow
import ru.nyxsed.postscan.uikit.components.SettingsSection
import java.time.LocalDate

/**
 * Экран настроек приложения
 *
 */
val PreferencesScreen by navDestination<Unit> {
    val preferencesViewModel = koinViewModel<PreferencesViewModel>()
    val state by preferencesViewModel.state.collectAsState()

    CollectUiEvent(
        uiEventFlow = preferencesViewModel.uiEventFlow,
        navController = navController(),
    )

    // после возврата с экрана входа аккаунт мог измениться
    LaunchedEffect(Unit) {
        preferencesViewModel.processIntent(PreferencesIntent.RefreshAccount)
    }

    PreferencesScreenContent(
        state = state,
        processIntent = {
            preferencesViewModel.processIntent(it)
        }
    )
}

@Composable
fun PreferencesScreenContent(
    state: PreferencesState,
    processIntent: (PreferencesIntent) -> Unit,
) {
    val context = LocalContext.current

    val launcherImport = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { selectedUri ->
            processIntent(PreferencesIntent.ImportDB(selectedUri))
        }
    }

    val launcherExport =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
            uri?.let { selectedUri ->
                processIntent(PreferencesIntent.ExportDB(selectedUri))
            }
        }

    // на Android 8-9 запись в общую папку Download требует разрешения
    val exportPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            processIntent(PreferencesIntent.ExportSavedPhotos)
        } else {
            processIntent(PreferencesIntent.ShowExportPermissionDenied)
        }
    }

    Scaffold(
        topBar = {
            BackTopBar(
                title = stringResource(R.string.tutorial_settings),
                onBackClicked = { processIntent(PreferencesIntent.NavigateBack) }
            )
        }
    ) { paddings ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddings)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 8.dp),
            ) {
                item {
                    SettingsSection(title = stringResource(R.string.settings_section_account)) {
                        AccountRow(
                            account = state.account,
                            onLoginClicked = { processIntent(PreferencesIntent.Login) },
                            onLogoutClicked = { processIntent(PreferencesIntent.Logout) },
                        )
                    }
                }

                item {
                    SettingsSection(title = stringResource(R.string.settings_section_loading)) {
                        SettingRow(
                            label = stringResource(R.string.not_load_liked_posts),
                            description = stringResource(R.string.settings_not_load_liked_posts_desc),
                            checked = state.notLoadLikedPosts,
                            onCheckChange = {
                                processIntent(PreferencesIntent.ToggleSetting(SettingKey.NOT_LOAD_LIKED_POSTS, it))
                            }
                        )
                    }
                }

                item {
                    SettingsSection(title = stringResource(R.string.settings_section_saved_photos)) {
                        SettingsInfoRow(
                            label = stringResource(R.string.settings_saved_photos_stored),
                            value = state.savedPhotosCount.toString(),
                        )
                        SettingsDivider()
                        SettingsActionRow(
                            label = stringResource(R.string.export_saved_photos),
                            enabled = state.savedPhotosCount > 0,
                            onClick = {
                                if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.WRITE_EXTERNAL_STORAGE,
                                    ) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    exportPermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                                } else {
                                    processIntent(PreferencesIntent.ExportSavedPhotos)
                                }
                            }
                        )
                        SettingsDivider()
                        SettingsActionRow(
                            label = stringResource(R.string.clear_saved_photos),
                            enabled = state.savedPhotosCount > 0,
                            destructive = true,
                            onClick = { processIntent(PreferencesIntent.ShowClearSavedPhotosDialog) }
                        )
                    }
                }

                item {
                    SettingsSection(title = stringResource(R.string.settings_section_backup)) {
                        SettingsActionRow(
                            label = stringResource(R.string.import_db),
                            description = stringResource(R.string.settings_import_db_desc),
                            onClick = {
                                // тип .db файла зависит от провайдера, поэтому содержимое проверяется при импорте
                                launcherImport.launch(arrayOf("*/*"))
                            }
                        )
                        SettingsDivider()
                        SettingsActionRow(
                            label = stringResource(R.string.export_db),
                            description = stringResource(R.string.settings_export_db_desc),
                            onClick = {
                                launcherExport.launch("postscan_backup_${LocalDate.now()}.db")
                            }
                        )
                    }
                }

                item {
                    SettingsSection(title = stringResource(R.string.settings_section_other)) {
                        SettingRow(
                            label = stringResource(R.string.use_mihon_for_manga_search),
                            description = stringResource(R.string.settings_use_mihon_desc),
                            checked = state.useMihon,
                            onCheckChange = {
                                processIntent(PreferencesIntent.ToggleSetting(SettingKey.USE_MIHON, it))
                            }
                        )
                        SettingsDivider()
                        SettingsActionRow(
                            label = stringResource(R.string.show_tutorial),
                            onClick = { processIntent(PreferencesIntent.ResetTutorial) }
                        )
                        SettingsDivider()
                        SettingsActionRow(
                            label = stringResource(R.string.error_log),
                            onClick = { processIntent(PreferencesIntent.ShowErrorLog) }
                        )
                    }
                }

                item {
                    SettingsSection(title = stringResource(R.string.settings_section_about)) {
                        SettingsInfoRow(
                            label = stringResource(R.string.settings_version),
                            value = BuildConfig.VERSION_NAME,
                        )
                    }
                }

                item {
                    CoffeeButton(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }

            DeleteModalDialog(
                title = stringResource(R.string.clear_saved_photos),
                description = stringResource(R.string.clear_saved_photos_question),
                showDialog = state.showClearSavedPhotosDialog,
                onDismiss = { processIntent(PreferencesIntent.DismissClearSavedPhotosDialog) },
                onConfirmClicked = { processIntent(PreferencesIntent.ClearSavedPhotos) },
            )
            state.errorLog?.let { entries ->
                ErrorLogDialog(
                    entries = entries,
                    onDismiss = { processIntent(PreferencesIntent.HideErrorLog) },
                    onClearClicked = { processIntent(PreferencesIntent.ClearErrorLog) },
                )
            }
            if (state.isFileOperationInProgress) {
                CenteredLoadingIndicator()
            }
        }
    }
}

@Composable
private fun AccountRow(
    account: VkAccount?,
    onLoginClicked: () -> Unit,
    onLogoutClicked: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape),
            model = account?.avatarUrl?.ifEmpty { null },
            placeholder = painterResource(R.drawable.vk_logo),
            fallback = painterResource(R.drawable.vk_logo),
            error = painterResource(R.drawable.vk_logo),
            contentDescription = null,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        ) {
            Text(
                text = account?.name ?: stringResource(R.string.account_not_signed_in),
                style = MaterialTheme.typography.titleMedium,
            )
            if (account != null) {
                Text(
                    text = stringResource(R.string.account_signed_in),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (account == null) {
            Button(onClick = onLoginClicked) {
                Text(stringResource(R.string.sign_in))
            }
        } else {
            OutlinedButton(onClick = onLogoutClicked) {
                Text(stringResource(R.string.sign_out))
            }
        }
    }
}
