package com.memo.app.scheduling

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.memo.app.data.MemoRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/** Red de seguridad periódica (cada 6 h) para reconciliar días vencidos y alarmas. */
@HiltWorker
class ReconcileWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: MemoRepository,
    private val alarmScheduler: AlarmScheduler
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            repository.reconcileDays()
            alarmScheduler.rescheduleAll()
            alarmScheduler.updateWidgets()
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

object WorkReconciler {
    private const val WORK_NAME = "memo_periodic_reconcile"

    fun enqueuePeriodicWork(context: Context) {
        val request = PeriodicWorkRequestBuilder<ReconcileWorker>(6, TimeUnit.HOURS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
