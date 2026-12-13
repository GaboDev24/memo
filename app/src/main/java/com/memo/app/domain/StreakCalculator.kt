package com.memo.app.domain

import com.memo.app.data.local.HabitDayEntity
import com.memo.app.data.local.HabitDayStatus
import com.memo.app.data.local.HabitEntity
import java.time.LocalDate

/** Resultado agregado de un día calendario para la vista mensual y cálculo de racha. */
enum class DayOutcome {
    PERFECT,
    PARTIAL,
    FAILED,
    IN_PROGRESS,
    NO_TASKS
}

/** Estado calculado de la llama (nunca se guarda como campo aparte en la BD). */
data class FlameState(
    val isLit: Boolean,
    val streakDays: Int,
    val isAtRisk: Boolean,
    val isBrokenToday: Boolean
)

/** Resumen global de rachas y llama. */
data class GlobalStreakSummary(
    val currentStreak: Int,
    val bestStreak: Int,
    val flameState: FlameState
)

/** Resumen de racha para un hábito individual. */
data class HabitStreakSummary(
    val currentStreak: Int,
    val bestStreak: Int
)

/** Cálculo puro de rachas globales, individuales y estado de la llama desde la base de datos. */
object StreakCalculator {

    fun evaluateDayOutcome(
        daysForDate: List<HabitDayEntity>,
        isToday: Boolean
    ): DayOutcome {
        if (daysForDate.isEmpty()) return DayOutcome.NO_TASKS

        val hasDone = daysForDate.any { it.status == HabitDayStatus.DONE }
        val hasPending = daysForDate.any { it.status == HabitDayStatus.PENDING }
        val hasFailed = daysForDate.any {
            it.status == HabitDayStatus.MISSED || it.status == HabitDayStatus.SKIPPED
        }

        return when {
            daysForDate.all { it.status == HabitDayStatus.DONE } -> DayOutcome.PERFECT
            hasFailed && hasDone -> DayOutcome.PARTIAL
            hasFailed -> DayOutcome.FAILED
            isToday && hasPending -> DayOutcome.IN_PROGRESS
            hasPending -> DayOutcome.FAILED
            else -> DayOutcome.NO_TASKS
        }
    }

    fun computeGlobalStreaks(
        allDays: List<HabitDayEntity>,
        today: LocalDate
    ): GlobalStreakSummary {
        val byDate = allDays.groupBy { LocalDate.parse(it.date) }
        val todayDays = byDate[today].orEmpty()
        val todayOutcome = evaluateDayOutcome(todayDays, isToday = true)

        // Calcular mejor racha histórica recorriendo todas las fechas ordenadas.
        var bestStreak = 0
        var running = 0
        val allDates = byDate.keys.sorted()
        for (date in allDates) {
            if (date.isAfter(today)) continue
            val outcome = evaluateDayOutcome(byDate[date].orEmpty(), isToday = date == today)
            when (outcome) {
                DayOutcome.PERFECT -> {
                    running++
                    if (running > bestStreak) bestStreak = running
                }
                DayOutcome.NO_TASKS, DayOutcome.IN_PROGRESS -> {
                    // Un día sin tareas o aún en curso no corta la racha acumulada.
                }
                DayOutcome.PARTIAL, DayOutcome.FAILED -> {
                    running = 0
                }
            }
        }

        // Calcular racha actual viva hacia atrás desde ayer (o desde hoy si hoy ya es PERFECT).
        val earliestDate = allDates.minOrNull()
        var currentFromYesterday = 0
        if (earliestDate != null && !earliestDate.isAfter(today)) {
            var cursor = today.minusDays(1)
            while (!cursor.isBefore(earliestDate)) {
                val outcome = evaluateDayOutcome(byDate[cursor].orEmpty(), isToday = false)
                when (outcome) {
                    DayOutcome.PERFECT -> currentFromYesterday++
                    DayOutcome.NO_TASKS -> { /* No corta la racha */ }
                    DayOutcome.PARTIAL, DayOutcome.FAILED, DayOutcome.IN_PROGRESS -> break
                }
                cursor = cursor.minusDays(1)
            }
        }

        val currentStreak: Int
        val flameLit: Boolean
        val isAtRisk: Boolean
        val isBrokenToday: Boolean

        when (todayOutcome) {
            DayOutcome.PERFECT -> {
                currentStreak = currentFromYesterday + 1
                flameLit = true
                isAtRisk = false
                isBrokenToday = false
            }
            DayOutcome.NO_TASKS -> {
                currentStreak = currentFromYesterday
                // Sin tareas hoy: conserva el estado de la racha viva sin prenderla ni apagarla por falta.
                flameLit = currentFromYesterday > 0
                isAtRisk = false
                isBrokenToday = false
            }
            DayOutcome.IN_PROGRESS -> {
                currentStreak = currentFromYesterday
                flameLit = false
                isAtRisk = currentFromYesterday > 0
                isBrokenToday = false
            }
            DayOutcome.PARTIAL, DayOutcome.FAILED -> {
                currentStreak = 0
                flameLit = false
                isAtRisk = false
                isBrokenToday = true
            }
        }

        if (currentStreak > bestStreak) {
            bestStreak = currentStreak
        }

        return GlobalStreakSummary(
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            flameState = FlameState(
                isLit = flameLit,
                streakDays = currentStreak,
                isAtRisk = isAtRisk,
                isBrokenToday = isBrokenToday
            )
        )
    }

    fun computeHabitStreak(
        habit: HabitEntity,
        habitDays: List<HabitDayEntity>,
        today: LocalDate
    ): HabitStreakSummary {
        val byDate = habitDays.filter { it.habitId == habit.id }.associateBy { LocalDate.parse(it.date) }
        val dates = byDate.keys.sorted()

        var best = 0
        var running = 0
        for (date in dates) {
            if (date.isAfter(today)) continue
            when (byDate[date]?.status) {
                HabitDayStatus.DONE -> {
                    running++
                    if (running > best) best = running
                }
                HabitDayStatus.SKIPPED, HabitDayStatus.MISSED -> running = 0
                HabitDayStatus.PENDING, null -> { /* Si es hoy, no corta todavía */ }
            }
        }

        val earliest = dates.minOrNull()
        var current = 0
        if (earliest != null) {
            val todayStatus = byDate[today]?.status
            if (todayStatus == HabitDayStatus.SKIPPED || todayStatus == HabitDayStatus.MISSED) {
                current = 0
            } else {
                if (todayStatus == HabitDayStatus.DONE) {
                    current++
                }
                var cursor = today.minusDays(1)
                while (!cursor.isBefore(earliest)) {
                    when (byDate[cursor]?.status) {
                        HabitDayStatus.DONE -> current++
                        HabitDayStatus.SKIPPED, HabitDayStatus.MISSED -> break
                        HabitDayStatus.PENDING, null -> {
                            // Día sin programación registrada no corta la racha.
                        }
                    }
                    cursor = cursor.minusDays(1)
                }
            }
        }

        return HabitStreakSummary(
            currentStreak = current,
            bestStreak = maxOf(best, current)
        )
    }
}
