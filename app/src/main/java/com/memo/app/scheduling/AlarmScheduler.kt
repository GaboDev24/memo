package com.memo.app.scheduling

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.memo.app.data.MemoRepository
import com.memo.app.data.local.HabitDayDao
import com.memo.app.data.local.HabitDayStatus
import com.memo.app.data.local.HabitDao
import com.memo.app.data.local.NoteDao
import com.memo.app.data.local.NoteStatus
import com.memo.app.data.local.SettingsRepository
import com.memo.app.domain.ClockProvider
import com.memo.app.domain.ReminderPlanner
import com.memo.app.domain.SchedulingCoordinator
import com.memo.app.notifications.MemoNotifier
import com.memo.app.widget.MemoWidgetUpdater
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/** Programador central de alarmas exactas (recordatorios, cierre 00:00, notas y resumen mensual). */
@Singleton
class AlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val habitDao: HabitDao,
    private val habitDayDao: HabitDayDao,
    private val noteDao: NoteDao,
    private val settingsRepository: SettingsRepository,
    private val clock: ClockProvider
) : SchedulingCoordinator {

    private val alarmManager: AlarmManager
        get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    override suspend fun rescheduleAll() {
        val settings = settingsRepository.getSettings()
        val nowZoned = clock.nowZoned()
        val todayStr = clock.today().toString()
        val todayMap = habitDayDao.getByDate(todayStr).associateBy { it.habitId }
        val habits = habitDao.getActiveHabits()

        for (habit in habits) {
            val status = todayMap[habit.id]?.status ?: HabitDayStatus.PENDING
            val isTodayPending = status == HabitDayStatus.PENDING

            if (!settings.notificationsMasterEnabled || !habit.notificationsEnabled || habit.paused || habit.archived) {
                cancelHabitReminders(habit.id)
                continue
            }

            val next = ReminderPlanner.nextHabitReminder(habit, nowZoned, isTodayPending)
            if (next != null) {
                scheduleExact(
                    triggerAtMillis = next.toInstant().toEpochMilli(),
                    pendingIntent = habitPendingIntent(habit.id)
                )
            } else {
                cancelHabitReminders(habit.id)
            }
        }

        // Cierre diario exacto a las 00:00
        val midnight = ReminderPlanner.nextMidnight(nowZoned)
        scheduleExact(
            triggerAtMillis = midnight.toInstant().toEpochMilli(),
            pendingIntent = midnightPendingIntent()
        )

        // Resumen mensual el día 1 de cada mes
        if (settings.notificationsMasterEnabled && settings.monthlySummaryNotificationEnabled) {
            val monthly = ReminderPlanner.nextMonthlySummary(nowZoned)
            scheduleExact(
                triggerAtMillis = monthly.toInstant().toEpochMilli(),
                pendingIntent = monthlyPendingIntent()
            )
        } else {
            alarmManager.cancel(monthlyPendingIntent())
        }

        // Reprogramar notas activas futuras
        if (settings.notificationsMasterEnabled && settings.noteNotificationsEnabled) {
            val nowMs = clock.nowMillis()
            noteDao.getActiveNotes()
                .filter { it.remindAt > nowMs }
                .forEach { note ->
                    scheduleExact(
                        triggerAtMillis = note.remindAt,
                        pendingIntent = notePendingIntent(note.id)
                    )
                }
        }
    }

    suspend fun scheduleHabitSnooze(habitId: Long, delayMinutes: Int = 30) {
        val triggerAt = clock.nowMillis() + delayMinutes * 60_000L
        scheduleExact(triggerAt, habitPendingIntent(habitId))
    }

    suspend fun scheduleNoteAlarm(noteId: Long, triggerAtMillis: Long) {
        val settings = settingsRepository.getSettings()
        if (!settings.notificationsMasterEnabled || !settings.noteNotificationsEnabled) return
        scheduleExact(triggerAtMillis, notePendingIntent(noteId))
    }

    fun cancelNoteAlarm(noteId: Long) {
        alarmManager.cancel(notePendingIntent(noteId))
    }

    override suspend fun cancelHabitReminders(habitId: Long) {
        alarmManager.cancel(habitPendingIntent(habitId))
    }

    override suspend fun notifyFlameLitIfNeeded(streakDays: Int) {
        val settings = settingsRepository.getSettings()
        if (settings.notificationsMasterEnabled && settings.flameLitNotificationEnabled) {
            MemoNotifier.showFlameLitNotification(context, streakDays)
        }
    }

    override suspend fun updateWidgets() {
        MemoWidgetUpdater.updateAll(context)
    }

    /** Devuelve la próxima alarma programada aproximada para la pantalla de diagnóstico. */
    suspend fun getNextScheduledAlarmInfo(): String {
        val settings = settingsRepository.getSettings()
        if (!settings.notificationsMasterEnabled) return "Notificaciones desactivadas"
        val nowZoned = clock.nowZoned()
        val todayStr = clock.today().toString()
        val todayMap = habitDayDao.getByDate(todayStr).associateBy { it.habitId }
        val nextHabit = habitDao.getActiveHabits()
            .mapNotNull { h ->
                val pending = (todayMap[h.id]?.status ?: HabitDayStatus.PENDING) == HabitDayStatus.PENDING
                ReminderPlanner.nextHabitReminder(h, nowZoned, pending)?.let { h.name to it }
            }
            .minByOrNull { it.second.toInstant().toEpochMilli() }

        return if (nextHabit != null) {
            val t = nextHabit.second
            "${nextHabit.first} · %02d/%02d %02d:%02d".format(t.dayOfMonth, t.monthValue, t.hour, t.minute)
        } else {
            val mid = ReminderPlanner.nextMidnight(nowZoned)
            "Cierre 00:00 · %02d/%02d".format(mid.dayOfMonth, mid.monthValue)
        }
    }

    private fun scheduleExact(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        if (canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    private fun habitPendingIntent(habitId: Long): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(MemoNotifier.EXTRA_HABIT_ID, habitId)
        }
        return PendingIntent.getBroadcast(
            context,
            (10_000L + habitId).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun midnightPendingIntent(): PendingIntent {
        val intent = Intent(context, MidnightCloseReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            20_000,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun monthlyPendingIntent(): PendingIntent {
        val intent = Intent(context, MonthlySummaryReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            20_001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun notePendingIntent(noteId: Long): PendingIntent {
        val intent = Intent(context, NoteAlarmReceiver::class.java).apply {
            putExtra(MemoNotifier.EXTRA_NOTE_ID, noteId)
        }
        return PendingIntent.getBroadcast(
            context,
            (30_000L + noteId).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
