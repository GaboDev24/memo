package com.memo.app.notifications

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.memo.app.MainActivity
import com.memo.app.R
import com.memo.app.scheduling.NotificationActionReceiver

/** Constructor centralizado de notificaciones locales de Memo (sin emojis, tono rioplatense). */
object MemoNotifier {

    const val ACTION_HABIT_DONE = "com.memo.app.ACTION_HABIT_DONE"
    const val ACTION_HABIT_SKIP = "com.memo.app.ACTION_HABIT_SKIP"
    const val ACTION_HABIT_SNOOZE = "com.memo.app.ACTION_HABIT_SNOOZE"
    const val ACTION_NOTE_DONE = "com.memo.app.ACTION_NOTE_DONE"
    const val ACTION_NOTE_SNOOZE = "com.memo.app.ACTION_NOTE_SNOOZE"

    const val EXTRA_HABIT_ID = "extra_habit_id"
    const val EXTRA_NOTE_ID = "extra_note_id"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    private const val FLAME_NOTIF_ID = 9001
    private const val MONTHLY_NOTIF_ID = 9002
    private const val UPDATE_NOTIF_ID = 9003

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showHabitReminder(
        context: Context,
        habitId: Long,
        habitName: String,
        hourOfDay: Int
    ) {
        if (!hasNotificationPermission(context)) return
        val notifId = (1000 + habitId).toInt()
        val message = pickToadReminderText(habitName, hourOfDay, habitId)

        val openIntent = PendingIntent.getActivity(
            context,
            notifId,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val donePending = actionPendingIntent(context, ACTION_HABIT_DONE, notifId, habitId = habitId)
        val skipPending = actionPendingIntent(context, ACTION_HABIT_SKIP, notifId + 10000, habitId = habitId)
        val snoozePending = actionPendingIntent(context, ACTION_HABIT_SNOOZE, notifId + 20000, habitId = habitId)

        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_HABITS)
            .setSmallIcon(R.drawable.ic_stat_memo)
            .setContentTitle(habitName)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setColor(0xFFE11D2E.toInt())
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .addAction(0, "Hecho", donePending)
            .addAction(0, "No la voy a hacer", skipPending)
            .addAction(0, "Posponer 30 min", snoozePending)
            .build()

        notify(context, notifId, notification)
    }

    fun showNoteReminder(context: Context, noteId: Long, text: String) {
        if (!hasNotificationPermission(context)) return
        val notifId = (5000 + noteId).toInt()

        val openIntent = PendingIntent.getActivity(
            context,
            notifId,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val donePending = actionPendingIntent(context, ACTION_NOTE_DONE, notifId, noteId = noteId)
        val snoozePending = actionPendingIntent(context, ACTION_NOTE_SNOOZE, notifId + 10000, noteId = noteId)

        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_NOTES)
            .setSmallIcon(R.drawable.ic_stat_memo)
            .setContentTitle("Recordatorio de nota")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setColor(0xFFE11D2E.toInt())
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .addAction(0, "Listo", donePending)
            .addAction(0, "Posponer", snoozePending)
            .build()

        notify(context, notifId, notification)
    }

    fun showFlameLitNotification(context: Context, streakDays: Int) {
        if (!hasNotificationPermission(context)) return
        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_SUMMARY)
            .setSmallIcon(R.drawable.ic_stat_memo)
            .setContentTitle("Llama encendida: $streakDays días seguidos")
            .setContentText("Completaste todo lo de hoy. El sapo aprueba.")
            .setColor(0xFFE11D2E.toInt())
            .setSilent(true)
            .setAutoCancel(true)
            .build()
        notify(context, FLAME_NOTIF_ID, notification)
    }

    fun showMonthlySummaryNotification(context: Context, monthLabel: String, percent: Int, perfectDays: Int) {
        if (!hasNotificationPermission(context)) return
        val text = "Cerraste $monthLabel con $percent% de cumplimiento y $perfectDays días perfectos."
        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_SUMMARY)
            .setSmallIcon(R.drawable.ic_stat_memo)
            .setContentTitle("Resumen mensual de Memo")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setColor(0xFFE11D2E.toInt())
            .setAutoCancel(true)
            .build()
        notify(context, MONTHLY_NOTIF_ID, notification)
    }

    fun showUpdateAvailableNotification(context: Context, version: String, notes: String) {
        if (!hasNotificationPermission(context)) return
        val openIntent = PendingIntent.getActivity(
            context,
            UPDATE_NOTIF_ID,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_SUMMARY)
            .setSmallIcon(R.drawable.ic_stat_memo)
            .setContentTitle("Hay una versión nueva de Memo ($version)")
            .setContentText(notes.ifBlank { "Entrá a Ajustes para actualizar." })
            .setColor(0xFFE11D2E.toInt())
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .build()
        notify(context, UPDATE_NOTIF_ID, notification)
    }

    fun cancel(context: Context, notifId: Int) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(notifId)
    }

    private fun notify(context: Context, id: Int, notification: android.app.Notification) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(id, notification)
    }

    private fun actionPendingIntent(
        context: Context,
        action: String,
        requestCode: Int,
        habitId: Long = 0L,
        noteId: Long = 0L
    ): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_HABIT_ID, habitId)
            putExtra(EXTRA_NOTE_ID, noteId)
            putExtra(EXTRA_NOTIFICATION_ID, if (habitId > 0) (1000 + habitId).toInt() else (5000 + noteId).toInt())
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun pickToadReminderText(habitName: String, hourOfDay: Int, habitId: Long): String {
        val morning = listOf(
            "Acordate de $habitName. Cuanto antes lo liquides, mejor.",
            "Buen día. Tenés pendiente $habitName.",
            "El sapo te mira: hoy toca $habitName."
        )
        val afternoon = listOf(
            "Seguimos con $habitName pendiente. Marcala como hecha.",
            "Che, no te olvides de $habitName.",
            "Pasaron las horas y $habitName sigue ahí esperando."
        )
        val night = listOf(
            "Último tramo del día: te falta $habitName antes de las 00:00.",
            "Se cierra el día y $habitName sigue pendiente. No cortes la racha.",
            "El sapo ya está impaciente por $habitName."
        )
        val pool = when {
            hourOfDay < 13 -> morning
            hourOfDay < 19 -> afternoon
            else -> night
        }
        val idx = ((hourOfDay + habitId).toInt() and 0x7FFFFFFF) % pool.size
        return pool[idx]
    }
}
