package ru.nyxsed.postscan.core.presentation

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.core.app.NotificationManagerCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.composegears.tiamat.compose.Navigation
import com.composegears.tiamat.compose.rememberNavController
import com.vk.id.AccessToken
import com.vk.id.VKID
import com.vk.id.refresh.VKIDRefreshTokenCallback
import com.vk.id.refresh.VKIDRefreshTokenFail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.core.domain.models.SettingKey
import ru.nyxsed.postscan.core.domain.repository.DataStoreRepository
import ru.nyxsed.postscan.features.changegroup.presentation.ChangeGroupScreen
import ru.nyxsed.postscan.features.comments.presentation.CommentsScreen
import ru.nyxsed.postscan.features.groups.presentation.GroupsScreen
import ru.nyxsed.postscan.features.imagepager.presentation.ImagePagerScreen
import ru.nyxsed.postscan.features.login.presentation.LoginScreen
import ru.nyxsed.postscan.features.pickgroup.presentation.PickGroupScreen
import ru.nyxsed.postscan.features.posts.presentation.PostsScreen
import ru.nyxsed.postscan.features.preferences.presentation.PreferencesScreen
import ru.nyxsed.postscan.uikit.ui.theme.PostScanTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Включаем Edge-to-Edge режим и устанавливаем SplashScreen
        enableEdgeToEdge()
        installSplashScreen()
        super.onCreate(savedInstanceState)

        // Проверяем разрешение на уведомления и показываем диалог, если нужно
        val datastore: DataStoreRepository by inject()
        lifecycleScope.launch {
            val isNotificationPermissionRequested =
                datastore.getBoolean(SettingKey.NOTIFICATION_PERMISSION_REQUESTED)

            if (!isNotificationPermissionRequested && !NotificationManagerCompat.from(this@MainActivity)
                    .areNotificationsEnabled()
            ) {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle(getString(R.string.notification_permission))
                    .setMessage(getString(R.string.notification_permission_desc))
                    .setPositiveButton(getString(R.string.notification_permission_desc_settings)) { _, _ ->
                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                        startActivity(intent)

                        lifecycleScope.launch(Dispatchers.IO) {
                            datastore.setBoolean(SettingKey.NOTIFICATION_PERMISSION_REQUESTED, true)
                        }
                    }
                    .setNegativeButton(getString(R.string.notification_permission_desc_cancel)) { _, _ ->
                        lifecycleScope.launch(Dispatchers.IO) {
                            datastore.setBoolean(SettingKey.NOTIFICATION_PERMISSION_REQUESTED, true)
                        }
                    }
                    .show()
            }
        }

        // Инициализация Compose UI и навигации
        setContent {
            val navController = rememberNavController(
                startDestination = PostsScreen
            )
            PostScanTheme {
                Navigation(
                    navController = navController,
                    destinations = arrayOf(
                        PostsScreen,
                        LoginScreen,
                        GroupsScreen,
                        ChangeGroupScreen,
                        PickGroupScreen,
                        ImagePagerScreen,
                        CommentsScreen,
                        PreferencesScreen,
                    ),
                    modifier = Modifier.fillMaxSize()
                )
                LoginRedirect(navController)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Проверка и обновление токена VK при необходимости
        lifecycleScope.launch {
            val currentToken = VKID.Companion.instance.accessToken
            if (currentToken?.token == null) return@launch

            if (currentToken.expireTime <= System.currentTimeMillis()) {
                VKID.instance.refreshToken(
                    callback = object : VKIDRefreshTokenCallback {
                        override fun onSuccess(token: AccessToken) {
                            // токен обновлен, действий никаких не нужно
                        }

                        override fun onFail(fail: VKIDRefreshTokenFail) {
                            Toast.makeText(this@MainActivity, R.string.refresh_token_fail, Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }
        }
    }
}