package com.example.screenshotcleaner.work

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.screenshotcleaner.data.NotifyMode
import com.example.screenshotcleaner.data.Permissions
import com.example.screenshotcleaner.data.ScreenshotRepository
import com.example.screenshotcleaner.data.SettingsStore
import kotlinx.coroutines.flow.first

/** Runs daily at the chosen time. Deletes right away or warns first, depending on settings. */
class CleanupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext
        val settings = SettingsStore(app).settings.first()
        if (!settings.autoDelete) return Result.success()

        val repo = ScreenshotRepository(app)
        val candidates = repo.candidates(repo.loadAll(), settings)
        if (candidates.isEmpty()) return Result.success()

        val notifier = Notifier(app)
        if (!Permissions.canDeleteSilently()) {
            notifier.needsConfirmation(candidates.size)
            return Result.success()
        }

        if (settings.notifyMode == NotifyMode.BEFORE || settings.notifyMode == NotifyMode.BOTH) {
            notifier.beforeDeletion(candidates.size, Scheduler.WARNING_MINUTES)
            Scheduler.scheduleDelayedDelete(app)
            return Result.success()
        }

        val deleted = repo.deleteDirect(candidates)
        if (settings.notifyMode == NotifyMode.AFTER && deleted > 0) notifier.afterDeletion(deleted)
        return Result.success()
    }
}

/** Runs after the warning period; re-reads settings so last-minute exclusions are respected. */
class DeleteWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext
        val settings = SettingsStore(app).settings.first()
        if (!settings.autoDelete || !Permissions.canDeleteSilently()) return Result.success()

        val repo = ScreenshotRepository(app)
        val deleted = repo.deleteDirect(repo.candidates(repo.loadAll(), settings))
        val notifier = Notifier(app)
        notifier.dismissWarning()
        if (settings.notifyMode == NotifyMode.BOTH && deleted > 0) notifier.afterDeletion(deleted)
        return Result.success()
    }
}

class CancelDeleteReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Scheduler.cancelDelayedDelete(context)
        Notifier(context).cancelled()
    }
}
