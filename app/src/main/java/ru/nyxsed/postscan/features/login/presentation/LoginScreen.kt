package ru.nyxsed.postscan.features.login.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.composegears.tiamat.compose.navController
import com.composegears.tiamat.compose.navDestination
import com.vk.id.auth.VKIDAuthUiParams
import com.vk.id.onetap.compose.onetap.OneTap
import com.vk.id.onetap.compose.onetap.OneTapTitleScenario
import org.koin.androidx.compose.koinViewModel
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.core.event.CollectUiEvent
import ru.nyxsed.postscan.uikit.components.BackTopBar

/**
 * экран для авторизации в VK
 */
val LoginScreen by navDestination<Unit> {
    val navController = navController()
    val loginViewModel = koinViewModel<LoginViewModel>()
    val state by loginViewModel.state.collectAsState()

    CollectUiEvent(
        uiEventFlow = loginViewModel.uiEventFlow,
        navController = navController,
    )

    LoginScreenContent(
        state = state,
        processIntent = {
            loginViewModel.processIntent(it)
        }
    )
}

@Composable
fun LoginScreenContent(
    state: LoginState,
    processIntent: (LoginIntent) -> Unit,
) {
    Scaffold(
        topBar = {
            BackTopBar(
                title = stringResource(R.string.login_title),
                onBackClicked = { processIntent(LoginIntent.NavigateBack) }
            )
        }
    ) { paddings ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddings)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
        ) {
            Image(
                modifier = Modifier
                    .size(96.dp),
                painter = painterResource(id = R.drawable.vk_logo),
                contentDescription = null
            )
            Text(
                text = stringResource(R.string.login_description),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Text(
                modifier = Modifier.widthIn(max = 360.dp),
                text = stringResource(R.string.login_features),
            )

            OneTap(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth(),
                onAuth = { _, _ ->
                    processIntent(LoginIntent.LoggedIn)
                },
                onFail = { _, fail ->
                    processIntent(LoginIntent.ShowError(fail.description))
                },
                authParams = VKIDAuthUiParams {
                    scopes = setOf("wall", "offline", "groups")
                },
                scenario = OneTapTitleScenario.SignIn,
                fastAuthEnabled = true,
            )

            state.errorMessage?.let { error ->
                Text(
                    text = stringResource(R.string.login_error, error),
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }
            Text(
                text = stringResource(R.string.login_offline_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
