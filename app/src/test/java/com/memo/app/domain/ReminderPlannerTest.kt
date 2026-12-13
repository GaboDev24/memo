package com.memo.app.domain

import com.memo.app.data.local.HabitEntity
import com.memo.app.data.local.ScheduleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderPlannerTest {

    private val zone = ZoneId.of("America/Argentina/Buenos_Aires")

    private fun baseHabit(
        firstMin: Int = 9 * 60,
        intervalMin: Int = 120,
        startMin: Int = 8 * 60,
        endMin: Int = 22 * 60,
        notificationsEnabled: Boolean = true
    ) = HabitEntity(
        id = 1L,
        name = "Agua",
        icon = "water",
        scheduleType = ScheduleType.DAILY,
        weekdaysMask = WeekdayMask.ALL_DAYS,
        everyNDays = 1,
        anchorDate = "2026-12-01",
        reminderIntervalMinutes = intervalMin,
        windowStartMinutes = startMin,
        windowEndMinutes = endMin,
        firstReminderMinutes = firstMin,
        notificationsEnabled = notificationsEnabled,
        createdAt = 1000L
    )

    @Test
    fun schedules_next_slot_within_active_window() {
        val now = ZonedDateTime.of(2026, 12, 5, 10, 15, 0, 0, zone)
        val next = ReminderPlanner.nextHabitReminder(baseHabit(), now, isTodayPending = true)
        assertNotNull(next)
        // Primero fue 09:00, intervalo 2h -> siguiente es 11:00
        assertEquals(11, next!!.hour)
        assertEquals(0, next.minute)
        assertEquals(5, next.dayOfMonth)
    }

    @Test
    fun moves_to_tomorrow_when_past_window_or_already_done() {
        val late = ZonedDateTime.of(2026, 12, 5, 22, 30, 0, 0, zone)
        val nextLate = ReminderPlanner.nextHabitReminder(baseHabit(), late, isTodayPending = true)
        assertEquals(6, nextLate!!.dayOfMonth)
        assertEquals(9, nextLate.hour)

        val morning = ZonedDateTime.of(2026, 12, 5, 8, 30, 0, 0, zone)
        val nextDone = ReminderPlanner.nextHabitReminder(baseHabit(), morning, isTodayPending = false)
        assertEquals(6, nextDone!!.dayOfMonth)
        assertEquals(9, nextDone.hour)
    }

    @Test
    fun returns_null_when_notifications_disabled() {
        val now = ZonedDateTime.of(2026, 12, 5, 10, 0, 0, 0, zone)
        assertNull(ReminderPlanner.nextHabitReminder(baseHabit(notificationsEnabled = false), now, true))
    }

    @Test
    fun computes_next_midnight_and_monthly_summary() {
        val now = ZonedDateTime.of(2026, 12, 13, 11, 30, 0, 0, zone)
        val midnight = ReminderPlanner.nextMidnight(now)
        assertEquals(14, midnight.dayOfMonth)
        assertEquals(0, midnight.hour)
        assertEquals(0, midnight.minute)

        val monthly = ReminderPlanner.nextMonthlySummary(now)
        assertEquals(2027, monthly.year)
        assertEquals(1, monthly.monthValue)
        assertEquals(1, monthly.dayOfMonth)
        assertEquals(9, monthly.hour)
    }
}
