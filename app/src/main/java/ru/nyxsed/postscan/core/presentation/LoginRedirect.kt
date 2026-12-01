package ru.nyxsed.postscan.core.presentation

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.composegears.tiamat.compose.navigate
import com.composegears.tiamat.navigation.NavController
import org.koin.compose.koinInject
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.core.domain.background.BackgroundTasks
import ru.nyxsed.postscan.core.domain.background.TaskOutcome
import ru.nyxsed.postscan.features.login.presentation.LoginScreen

/**
 * Открывает экран входа, если фоновая задача остановилась из-за того, что нужно заново войти в VK.
 * Задача, остановившаяся в свёрнутом приложении, откроет его после возвращения в приложение
 */
@Composable
fun LoginRedirect(navController: NavController) {
    val backgroundTasks = koinInject<BackgroundTasks>()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(navController, lifecycleOwner) {
        // пока приложения не видно, итог остаётся в уведомлении
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            backgroundTasks.state.collect { state ->
                if (state.result?.outcome != TaskOutcome.AUTH) return@collect

                // убранный итог не откроет экран входа ещё раз, если пользователь с него уйдёт
                backgroundTasks.dismissResult()
                if (navController.getCurrentNavEntry()?.destination != LoginScreen) {
                    Toast.makeText(context, R.string.task_auth_required, Toast.LENGTH_SHORT).show()
                    navController.navigate(LoginScreen)
                }
            }
        }
    }
}
