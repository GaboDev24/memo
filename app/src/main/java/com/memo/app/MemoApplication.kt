package com.memo.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.memo.app.notifications.NotificationChannels
import com.memo.app.scheduling.WorkReconciler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/** Clase Application de Memo con soporte Hilt, WorkManager y canales de notificación. */
@HiltAndroidApp
class MemoApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.createAll(this)
        WorkReconciler.enqueuePeriodicWork(this)
        com.memo.app.updater.UpdateCheckWorker.enqueue(this)
    }
}
