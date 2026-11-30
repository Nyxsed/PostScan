package ru.nyxsed.postscan.core.data.background

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import ru.nyxsed.postscan.core.domain.background.BackgroundTasks

/** Кнопка "Стоп" в уведомлении */
class CancelTasksReceiver : BroadcastReceiver(), KoinComponent {

    private val backgroundTasks: BackgroundTasks by inject()

    override fun onReceive(context: Context, intent: Intent) {
        // отмена асинхронная, процесс нужно удержать до её завершения
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                backgroundTasks.cancel()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
