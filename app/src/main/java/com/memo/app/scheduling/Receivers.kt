package com.memo.app.scheduling

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.memo.app.data.MemoRepository
import com.memo.app.data.local.HabitDayDao
import com.memo.app.data.local.HabitDayStatus
import com.memo.app.data.local.NoteStatus
import com.memo.app.data.local.SettingsRepository
import com.memo.app.domain.ClockProvider
import com.memo.app.domain.MonthlySummaryCalculator
import com.memo.app.domain.StreakCalculator
import com.memo.app.notifications.MemoNotifier
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject

private fun BroadcastReceiver.goAsyncWith(block: suspend () -> Unit) {
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
        try {
            block()
        } finally {
            pendingResult.finish()
        }
    }
}

@AndroidEntryPoint
class ReminderAlarmReceiver : BroadcastReceiver() {
    @Inject lateinit var repository: MemoRepository
    @Inject lateinit var habitDayDao: HabitDayDao
    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var alarmScheduler: AlarmScheduler
    @Inject lateinit var clock: ClockProvider

    override fun onReceive(context: Context, intent: Intent) {
        val habitId = intent.getLongExtra(MemoNotifier.EXTRA_HABIT_ID, 0L)
        if (habitId <= 0L) return

        goAsyncWith {
            repository.reconcileDays()
            val settings = settingsRepository.getSettings()
            val habit = repository.getHabitById(habitId)
            val todayDay = habitDayDao.getOne(habitId, clock.today().toString())
            val isPending = todayDay == null || todayDay.status == HabitDayStatus.PENDING

            if (habit != null &&
                !habit.paused &&
                !habit.archived &&
                habit.notificationsEnabled &&
                settings.notificationsMasterEnabled &&
                isPending
            ) {
                val nowMin = clock.nowLocalMinutes()
                if (nowMin in habit.windowStartMinutes..habit.windowEndMinutes) {
                    MemoNotifier.showHabitReminder(
                        context = context,
                        habitId = habit.id,
                        habitName = habit.name,
                        hourOfDay = clock.nowZoned().hour
                    )
                }
            }
            alarmScheduler.rescheduleAll()
        }
    }
}

@AndroidEntryPoint
class MidnightCloseReceiver : BroadcastReceiver() {
    @Inject lateinit var repository: MemoRepository
    @Inject lateinit var alarmScheduler: AlarmScheduler

    override fun onReceive(context: Context, intent: Intent) {
        goAsyncWith {
            repository.reconcileDays()
            alarmScheduler.rescheduleAll()
            alarmScheduler.updateWidgets()
        }
    }
}

@AndroidEntryPoint
class BootAndTimeReceiver : BroadcastReceiver() {
    @Inject lateinit var repository: MemoRepository
    @Inject lateinit var alarmScheduler: AlarmScheduler

    override fun onReceive(context: Context, intent: Intent) {
        goAsyncWith {
            repository.reconcileDays()
            alarmScheduler.rescheduleAll()
            alarmScheduler.updateWidgets()
        }
    }
}

@AndroidEntryPoint
class NotificationActionReceiver : BroadcastReceiver() {
    @Inject lateinit var repository: MemoRepository
    @Inject lateinit var habitDayDao: HabitDayDao
    @Inject lateinit var alarmScheduler: AlarmScheduler
    @Inject lateinit var clock: ClockProvider

    override fun onReceive(context: Context, intent: Intent) {
        val notifId = intent.getIntExtra(MemoNotifier.EXTRA_NOTIFICATION_ID, 0)
        val habitId = intent.getLongExtra(MemoNotifier.EXTRA_HABIT_ID, 0L)
        val noteId = intent.getLongExtra(MemoNotifier.EXTRA_NOTE_ID, 0L)

        if (notifId > 0) {
            MemoNotifier.cancel(context, notifId)
        }

        goAsyncWith {
            when (intent.action) {
                MemoNotifier.ACTION_HABIT_DONE -> if (habitId > 0) {
                    val today = clock.today()
                    repository.setHabitDayStatus(habitId, today, HabitDayStatus.DONE)
                    alarmScheduler.cancelHabitReminders(habitId)
                    alarmScheduler.updateWidgets()
                    val allDays = habitDayDao.getAll()
                    val summary = StreakCalculator.computeGlobalStreaks(allDays, today)
                    if (summary.flameState.isLit) {
                        alarmScheduler.notifyFlameLitIfNeeded(summary.currentStreak)
                    }
                }
                MemoNotifier.ACTION_HABIT_SKIP -> if (habitId > 0) {
                    repository.setHabitDayStatus(habitId, clock.today(), HabitDayStatus.SKIPPED)
                    alarmScheduler.cancelHabitReminders(habitId)
                    alarmScheduler.updateWidgets()
                }
                MemoNotifier.ACTION_HABIT_SNOOZE -> if (habitId > 0) {
                    alarmScheduler.scheduleHabitSnooze(habitId, delayMinutes = 30)
                }
                MemoNotifier.ACTION_NOTE_DONE -> if (noteId > 0) {
                    repository.updateNoteStatus(noteId, NoteStatus.DONE)
                    alarmScheduler.cancelNoteAlarm(noteId)
                }
                MemoNotifier.ACTION_NOTE_SNOOZE -> if (noteId > 0) {
                    val note = repository.getNoteById(noteId)
                    if (note != null) {
                        val snoozedAt = clock.nowMillis() + 30 * 60_000L
                        repository.saveNote(note.copy(remindAt = snoozedAt, status = NoteStatus.ACTIVE))
                        alarmScheduler.scheduleNoteAlarm(noteId, snoozedAt)
                    }
                }
            }
        }
    }
}

@AndroidEntryPoint
class NoteAlarmReceiver : BroadcastReceiver() {
    @Inject lateinit var repository: MemoRepository
    @Inject lateinit var settingsRepository: SettingsRepository

    override fun onReceive(context: Context, intent: Intent) {
        val noteId = intent.getLongExtra(MemoNotifier.EXTRA_NOTE_ID, 0L)
        if (noteId <= 0L) return

        goAsyncWith {
            val settings = settingsRepository.getSettings()
            val note = repository.getNoteById(noteId)
            if (note != null &&
                note.status == NoteStatus.ACTIVE &&
                settings.notificationsMasterEnabled &&
                settings.noteNotificationsEnabled
            ) {
                MemoNotifier.showNoteReminder(context, note.id, note.text)
            }
        }
    }
}

@AndroidEntryPoint
class MonthlySummaryReceiver : BroadcastReceiver() {
    @Inject lateinit var habitDao: com.memo.app.data.local.HabitDao
    @Inject lateinit var habitDayDao: HabitDayDao
    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var alarmScheduler: AlarmScheduler
    @Inject lateinit var clock: ClockProvider

    override fun onReceive(context: Context, intent: Intent) {
        goAsyncWith {
            val settings = settingsRepository.getSettings()
            if (settings.notificationsMasterEnabled && settings.monthlySummaryNotificationEnabled) {
                val prevMonth = YearMonth.from(clock.today()).minusMonths(1)
                val summary = MonthlySummaryCalculator.compute(
                    yearMonth = prevMonth,
                    habits = habitDao.getAllHabits(),
                    allDays = habitDayDao.getAll(),
                    today = clock.today()
                )
                val monthName = prevMonth.month.getDisplayName(TextStyle.FULL, Locale("es", "AR"))
                MemoNotifier.showMonthlySummaryNotification(
                    context = context,
                    monthLabel = monthName,
                    percent = summary.completionPercent,
                    perfectDays = summary.perfectDays
                )
            }
            alarmScheduler.rescheduleAll()
        }
    }
}
