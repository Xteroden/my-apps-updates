package com.example.screenshotcleaner.work

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.screenshotcleaner.data.Settings
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

object Scheduler {
    const val DAILY_WORK = "daily_screenshot_check"
    const val DELAYED_DELETE_WORK = "delayed_screenshot_delete"
    const val WARNING_MINUTES = 30L

    fun apply(context: Context, settings: Settings) {
        val wm = WorkManager.getInstance(context)
        if (!settings.autoDelete) {
            wm.cancelUniqueWork(DAILY_WORK)
            wm.cancelUniqueWork(DELAYED_DELETE_WORK)
            return
        }
        val delay = Duration.between(ZonedDateTime.now(), nextRun(settings.hour, settings.minute))
        val request = PeriodicWorkRequestBuilder<CleanupWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS)
            .build()
        wm.enqueueUniquePeriodicWork(DAILY_WORK, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, request)
    }

    fun scheduleDelayedDelete(context: Context) {
        val request = OneTimeWorkRequestBuilder<DeleteWorker>()
            .setInitialDelay(WARNING_MINUTES, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(DELAYED_DELETE_WORK, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancelDelayedDelete(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(DELAYED_DELETE_WORK)
    }

    fun nextRun(hour: Int, minute: Int): ZonedDateTime {
        val now = ZonedDateTime.now()
        var run = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
        if (!run.isAfter(now)) run = run.plusDays(1)
        return run
    }
}
