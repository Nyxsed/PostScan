package ru.nyxsed.postscan.core.data.background

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.core.domain.background.TaskOutcome
import ru.nyxsed.postscan.core.domain.background.TaskProgress
import ru.nyxsed.postscan.core.domain.background.TaskResult
import ru.nyxsed.postscan.core.domain.background.TaskType
import ru.nyxsed.postscan.core.presentation.taskDetails
import ru.nyxsed.postscan.core.presentation.taskResultTitle
import ru.nyxsed.postscan.core.presentation.taskTitle

class TaskNotifications(private val context: Context) {

    companion object {
        private const val CHANNEL_ID = "progress_channel_id"
        private const val CHANNEL_NAME = "Progress Channel"

        const val PROGRESS_ID = 1

        // отдельный номер: уведомление о ходе задачи пропадает вместе с ней
        private const val RESULT_ID = 2
    }

    private val manager by lazy {
        val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_LOW).apply {
            enableVibration(false)
            setSound(null, null)
        }
        context.getSystemService(NotificationManager::class.java).also { it.createNotificationChannel(channel) }
    }

    /** @param progress null, пока задача ещё не дошла до первой группы */
    fun progressNotification(type: TaskType, progress: TaskProgress?): Notification {
        // заголовок - группа, которая обрабатывается сейчас
        val title = progress?.groupName ?: context.taskTitle(type)
        val builder = builder()
            .setSmallIcon(R.drawable.ic_download)
            .setContentTitle(title)
            .setProgress(100, progress?.percent ?: 0, progress == null)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(R.drawable.ic_close, context.getString(R.string.stop), cancelIntent())
        if (progress != null) {
            builder.setContentText(context.taskDetails(progress))
                .setSubText(context.taskTitle(type))
        }
        return builder.build()
    }

    fun showProgress(type: TaskType, progress: TaskProgress?) =
        notify(PROGRESS_ID, progressNotification(type, progress))

    fun hideProgress() = manager.cancel(PROGRESS_ID)

    fun showResult(result: TaskResult) {
        val details = context.taskDetails(result)
        val isSuccess = result.outcome == TaskOutcome.COMPLETED && result.failedGroups == 0
        notify(
            RESULT_ID,
            builder()
                .setSmallIcon(if (isSuccess) R.drawable.ic_checkmark else R.drawable.ic_close)
                .setContentTitle(context.taskResultTitle(result))
                .setContentText(details)
                .setStyle(NotificationCompat.BigTextStyle().bigText(details))
                .setAutoCancel(true)
                .build()
        )
    }

    fun hideResult() = manager.cancel(RESULT_ID)

    private fun builder(): NotificationCompat.Builder {
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setPriority(NotificationCompat.PRIORITY_LOW)
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
            builder.setContentIntent(PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE))
        }
        return builder
    }

    private fun cancelIntent(): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, CancelTasksReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE,
    )

    private fun notify(id: Int, notification: Notification) {
        val isAllowed = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        // до Android 13 такого разрешения нет, и проверка всегда отрицательная
        if (isAllowed || android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) {
            manager.notify(id, notification)
        }
    }
}
