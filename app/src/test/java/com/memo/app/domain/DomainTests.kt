package com.memo.app.domain

import com.memo.app.data.local.ClosedBy
import com.memo.app.data.local.HabitDayEntity
import com.memo.app.data.local.HabitDayStatus
import com.memo.app.data.local.HabitEntity
import com.memo.app.data.local.ScheduleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class DomainTests {

    private fun habit(
        id: Long = 1L,
        name: String = "Duolingo",
        scheduleType: ScheduleType = ScheduleType.DAILY,
        weekdaysMask: Int = WeekdayMask.ALL_DAYS,
        everyNDays: Int = 1,
        anchorDate: String = "2026-12-01",
        paused: Boolean = false,
        archived: Boolean = false,
        createdAt: Long = 1796083200000L // 2026-12-01T00:00:00Z
    ) = HabitEntity(
        id = id,
        name = name,
        icon = "check",
        scheduleType = scheduleType,
        weekdaysMask = weekdaysMask,
        everyNDays = everyNDays,
        anchorDate = anchorDate,
        reminderIntervalMinutes = 120,
        windowStartMinutes = 480,
        windowEndMinutes = 1380,
        firstReminderMinutes = 540,
        notificationsEnabled = true,
        paused = paused,
        archived = archived,
        createdAt = createdAt
    )

    private fun day(
        habitId: Long,
        date: String,
        status: HabitDayStatus,
        closedBy: ClosedBy = ClosedBy.USER
    ) = HabitDayEntity(
        id = 0L,
        habitId = habitId,
        date = date,
        status = status,
        updatedAt = 1000L,
        closedBy = closedBy
    )

    @Test
    fun schedule_weekdays_and_every_n_days_work_correctly() {
        val tuesdayThursday = habit(
            scheduleType = ScheduleType.WEEKDAYS,
            weekdaysMask = WeekdayMask.fromDays(setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY))
        )
        // 2026-12-01 es martes, 2026-12-02 es miércoles, 2026-12-03 es jueves
        assertTrue(HabitScheduleCalculator.isScheduledOn(tuesdayThursday, LocalDate.of(2026, 12, 1)))
        assertFalse(HabitScheduleCalculator.isScheduledOn(tuesdayThursday, LocalDate.of(2026, 12, 2)))
        assertTrue(HabitScheduleCalculator.isScheduledOn(tuesdayThursday, LocalDate.of(2026, 12, 3)))

        val every3Days = habit(
            scheduleType = ScheduleType.EVERY_N_DAYS,
            everyNDays = 3,
            anchorDate = "2026-12-01"
        )
        assertTrue(HabitScheduleCalculator.isScheduledOn(every3Days, LocalDate.of(2026, 12, 1)))
        assertFalse(HabitScheduleCalculator.isScheduledOn(every3Days, LocalDate.of(2026, 12, 2)))
        assertFalse(HabitScheduleCalculator.isScheduledOn(every3Days, LocalDate.of(2026, 12, 3)))
        assertTrue(HabitScheduleCalculator.isScheduledOn(every3Days, LocalDate.of(2026, 12, 4)))
    }

    @Test
    fun flame_lights_up_on_last_done_and_turns_off_on_undo() {
        val today = LocalDate.of(2026, 12, 5)
        val history = listOf(
            day(1L, "2026-12-03", HabitDayStatus.DONE),
            day(1L, "2026-12-04", HabitDayStatus.DONE),
            day(1L, "2026-12-05", HabitDayStatus.DONE),
            day(2L, "2026-12-05", HabitDayStatus.PENDING)
        )

        // Todavía falta la tarea 2 hoy -> llama apagada pero racha previa en juego (2 días)
        val pendingSummary = StreakCalculator.computeGlobalStreaks(history, today)
        assertFalse(pendingSummary.flameState.isLit)
        assertTrue(pendingSummary.flameState.isAtRisk)
        assertEquals(2, pendingSummary.flameState.streakDays)

        // Se completa la última tarea de hoy -> llama se enciende y racha sube a 3
        val allDone = history.dropLast(1) + day(2L, "2026-12-05", HabitDayStatus.DONE)
        val litSummary = StreakCalculator.computeGlobalStreaks(allDone, today)
        assertTrue(litSummary.flameState.isLit)
        assertFalse(litSummary.flameState.isAtRisk)
        assertEquals(3, litSummary.flameState.streakDays)

        // Se deshace una tarea -> la llama se apaga de nuevo
        val undoneSummary = StreakCalculator.computeGlobalStreaks(history, today)
        assertFalse(undoneSummary.flameState.isLit)
        assertEquals(2, undoneSummary.flameState.streakDays)
    }

    @Test
    fun flame_and_streak_cut_on_skipped_or_missed_and_preserved_on_no_tasks_day() {
        val today = LocalDate.of(2026, 12, 5)
        val daysWithNoTasksToday = listOf(
            day(1L, "2026-12-03", HabitDayStatus.DONE),
            day(1L, "2026-12-04", HabitDayStatus.DONE)
        )
        // Sin tareas hoy -> conserva racha de 2 días y no se corta
        val noTaskSummary = StreakCalculator.computeGlobalStreaks(daysWithNoTasksToday, today)
        assertEquals(2, noTaskSummary.currentStreak)
        assertTrue(noTaskSummary.flameState.isLit)

        // Con una tarea omitida hoy ("No la voy a hacer") -> racha cortada a 0
        val skippedToday = daysWithNoTasksToday + day(1L, "2026-12-05", HabitDayStatus.SKIPPED)
        val brokenSummary = StreakCalculator.computeGlobalStreaks(skippedToday, today)
        assertEquals(0, brokenSummary.currentStreak)
        assertFalse(brokenSummary.flameState.isLit)
        assertTrue(brokenSummary.flameState.isBrokenToday)
        assertEquals(2, brokenSummary.bestStreak)
    }

    @Test
    fun day_close_recovers_overdue_and_powered_off_days_without_duplicates() {
        val zone = ZoneId.of("America/Argentina/Buenos_Aires")
        val created = ZonedDateTime.of(2026, 12, 1, 8, 0, 0, 0, zone).toInstant().toEpochMilli()
        val h = habit(id = 1L, anchorDate = "2026-12-01", createdAt = created)

        val existing = listOf(
            day(1L, "2026-12-01", HabitDayStatus.DONE),
            day(1L, "2026-12-02", HabitDayStatus.PENDING)
        )
        // El teléfono estuvo apagado el 3 y 4 de diciembre y se enciende el 5.
        val plan = DayCloseCalculator.computePlan(
            habits = listOf(h),
            existingDays = existing,
            lastClosedDate = LocalDate.of(2026, 12, 1),
            today = LocalDate.of(2026, 12, 5),
            nowMillis = 999999L,
            zoneId = zone
        )

        // El 2 pasa de PENDING a MISSED
        assertEquals(1, plan.toMarkMissed.size)
        assertEquals("2026-12-02", plan.toMarkMissed.first().date)
        assertEquals(HabitDayStatus.MISSED, plan.toMarkMissed.first().status)
        assertEquals(ClosedBy.AUTO, plan.toMarkMissed.first().closedBy)

        // El 3 y 4 se crean como MISSED automáticamente
        assertEquals(listOf("2026-12-03", "2026-12-04"), plan.missingPastDaysToInsert.map { it.date })
        assertTrue(plan.missingPastDaysToInsert.all { it.status == HabitDayStatus.MISSED })

        // El 5 se crea como PENDING
        assertEquals(1, plan.todayPendingToInsert.size)
        assertEquals("2026-12-05", plan.todayPendingToInsert.first().date)
        assertEquals(HabitDayStatus.PENDING, plan.todayPendingToInsert.first().status)
    }

    @Test
    fun individual_habit_streak_skips_unscheduled_days() {
        val h = habit(
            id = 10L,
            scheduleType = ScheduleType.WEEKDAYS,
            weekdaysMask = WeekdayMask.fromDays(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY))
        )
        val days = listOf(
            day(10L, "2026-11-30", HabitDayStatus.DONE), // Lunes
            // Martes sin programación
            day(10L, "2026-12-02", HabitDayStatus.DONE)  // Miércoles
        )
        val summary = StreakCalculator.computeHabitStreak(h, days, LocalDate.of(2026, 12, 3))
        assertEquals(2, summary.currentStreak)
        assertEquals(2, summary.bestStreak)
    }
}
