package com.memo.app.updater

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.memo.app.data.local.SettingsRepository
import com.memo.app.notifications.MemoNotifier
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/** Chequeo periódico cada 12 horas de nuevas versiones en GitHub Releases. */
@HiltWorker
class UpdateCheckWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val settingsRepository: SettingsRepository,
    private val updater: GitHubUpdater
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val settings = settingsRepository.getSettings()
        if (!settings.autoCheckUpdatesEnabled) return Result.success()

        val result = updater.checkLatestRelease().getOrNull() ?: return Result.retry()
        if (result.hasUpdate && settings.notificationsMasterEnabled) {
            MemoNotifier.showUpdateAvailableNotification(
                context = applicationContext,
                version = result.latestVersion,
                notes = result.releaseNotes
            )
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "memo_update_check"

        fun enqueue(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = PeriodicWorkRequestBuilder<UpdateCheckWorker>(12, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                req
            )
        }
    }
}
