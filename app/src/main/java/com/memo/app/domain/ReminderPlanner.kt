package com.memo.app.domain

import com.memo.app.data.local.HabitEntity
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZonedDateTime

/** Lógica pura para calcular los próximos instantes exactos de alarmas. */
object ReminderPlanner {

    /**
     * Calcula el próximo instante exacto de recordatorio para un hábito.
     * Retorna null si el hábito está pausado, archivado o sin notificaciones.
     */
    fun nextHabitReminder(
        habit: HabitEntity,
        now: ZonedDateTime,
        isTodayPending: Boolean
    ): ZonedDateTime? {
        if (habit.archived || habit.paused || !habit.notificationsEnabled) return null

        val interval = habit.reminderIntervalMinutes.coerceAtLeast(1)
        val startMin = habit.windowStartMinutes.coerceIn(0, 23 * 60 + 59)
        val endMin = habit.windowEndMinutes.coerceIn(startMin, 23 * 60 + 59)
        val firstMin = habit.firstReminderMinutes.coerceIn(startMin, endMin)

        val today = now.toLocalDate()
        val nowMinutes = now.hour * 60 + now.minute

        // Intentar hoy si todavía está pendiente y aplica hoy
        if (isTodayPending && HabitScheduleCalculator.isScheduledOn(habit, today)) {
            var candidateMin = firstMin
            while (candidateMin <= endMin) {
                val candidate = today.atTime(LocalTime.of(candidateMin / 60, candidateMin % 60))
                    .atZone(now.zone)
                if (candidate.isAfter(now)) {
                    return candidate
                }
                candidateMin += interval
            }
        }

        // Buscar el próximo día programado (hasta 60 días adelante)
        for (offset in 1..60) {
            val date = today.plusDays(offset.toLong())
            if (HabitScheduleCalculator.isScheduledOn(habit, date)) {
                return date.atTime(LocalTime.of(firstMin / 60, firstMin % 60)).atZone(now.zone)
            }
        }
        return null
    }

    /** Próximo cierre exacto de día a las 00:00 hora local. */
    fun nextMidnight(now: ZonedDateTime): ZonedDateTime {
        return now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
    }

    /** Próximo aviso de resumen mensual: día 1 del próximo mes a las 09:00 hora local. */
    fun nextMonthlySummary(now: ZonedDateTime): ZonedDateTime {
        val nextMonthFirst: LocalDate = YearMonth.from(now.toLocalDate()).plusMonths(1).atDay(1)
        return nextMonthFirst.atTime(9, 0).atZone(now.zone)
    }
}
