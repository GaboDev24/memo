package com.memo.app.domain

import com.memo.app.data.local.HabitEntity
import com.memo.app.data.local.ScheduleType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Utilidades puras para máscaras de días de la semana y programación de rachas. */
object WeekdayMask {
    const val ALL_DAYS: Int = 0b1111111
    const val MON_TO_FRI: Int = 0b0011111
    const val WEEKENDS: Int = 0b1100000

    fun bitFor(dayOfWeek: DayOfWeek): Int = 1 shl (dayOfWeek.value - 1)

    fun contains(mask: Int, dayOfWeek: DayOfWeek): Boolean = (mask and bitFor(dayOfWeek)) != 0

    fun toggle(mask: Int, dayOfWeek: DayOfWeek): Int = mask xor bitFor(dayOfWeek)

    fun fromDays(days: Set<DayOfWeek>): Int = days.fold(0) { acc, d -> acc or bitFor(d) }

    fun toDays(mask: Int): Set<DayOfWeek> =
        DayOfWeek.entries.filter { contains(mask, it) }.toSet()
}

/** Calcula si una racha aplica en una fecha calendario determinada. */
object HabitScheduleCalculator {

    fun isScheduledOn(habit: HabitEntity, date: LocalDate): Boolean {
        if (habit.archived || habit.paused) return false
        val anchor = LocalDate.parse(habit.anchorDate)
        if (date.isBefore(anchor)) return false

        return when (habit.scheduleType) {
            ScheduleType.DAILY -> true
            ScheduleType.WEEKDAYS -> WeekdayMask.contains(habit.weekdaysMask, date.dayOfWeek)
            ScheduleType.EVERY_N_DAYS -> {
                val interval = habit.everyNDays.coerceAtLeast(1)
                val diff = ChronoUnit.DAYS.between(anchor, date)
                diff >= 0 && (diff % interval.toLong()) == 0L
            }
        }
    }
}
