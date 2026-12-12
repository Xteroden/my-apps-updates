package com.example.screenshotcleaner.work

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.screenshotcleaner.MainActivity
import com.example.screenshotcleaner.R
import com.example.screenshotcleaner.data.Permissions
import com.example.screenshotcleaner.data.screenshotsWord

class Notifier(private val context: Context) {

    init {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Очистка скриншотов",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = "Уведомления до и после автоматического удаления" }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun beforeDeletion(count: Int, minutes: Long) {
        val cancelIntent = PendingIntent.getBroadcast(
            context,
            1,
            Intent(context, CancelDeleteReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        post(
            ID_WARNING,
            builder(
                "Скоро удаление",
                "Через $minutes мин будет удалено $count ${screenshotsWord(count)}. " +
                    "Откройте приложение, чтобы исключить нужные.",
            ).addAction(0, "Отменить", cancelIntent),
        )
    }

    fun afterDeletion(count: Int) {
        post(ID_RESULT, builder("Готово", "Удалено $count ${screenshotsWord(count)}."))
    }

    fun needsConfirmation(count: Int) {
        post(
            ID_CONFIRM,
            builder(
                "Нужно подтверждение",
                "Найдено $count ${screenshotsWord(count)} для удаления. Откройте приложение и " +
                    "разрешите доступ ко всем файлам, чтобы удалять автоматически.",
            ),
        )
    }

    fun cancelled() {
        dismissWarning()
        post(ID_RESULT, builder("Удаление отменено", "Сегодня скриншоты удалены не будут."))
    }

    fun dismissWarning() = NotificationManagerCompat.from(context).cancel(ID_WARNING)

    private fun builder(title: String, text: String) =
        NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openAppIntent())
            .setAutoCancel(true)

    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    @SuppressLint("MissingPermission")
    private fun post(id: Int, builder: NotificationCompat.Builder) {
        if (!Permissions.canNotify(context)) return
        NotificationManagerCompat.from(context).notify(id, builder.build())
    }

    private companion object {
        const val CHANNEL_ID = "cleanup"
        const val ID_WARNING = 1
        const val ID_RESULT = 2
        const val ID_CONFIRM = 3
    }
}
