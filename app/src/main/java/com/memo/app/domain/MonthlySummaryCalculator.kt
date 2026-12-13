package com.memo.app.domain

import com.memo.app.data.local.HabitDayEntity
import com.memo.app.data.local.HabitDayStatus
import com.memo.app.data.local.HabitEntity
import java.time.LocalDate
import java.time.YearMonth

data class HabitMonthlyStat(
    val habitId: Long,
    val habitName: String,
    val doneCount: Int,
    val totalCount: Int,
    val completionPercent: Int
)

data class DailyCompliancePoint(
    val dayOfMonth: Int,
    val doneCount: Int,
    val totalCount: Int,
    val outcome: DayOutcome
)

data class MonthlySummary(
    val yearMonth: YearMonth,
    val completionPercent: Int,
    val perfectDays: Int,
    val bestStreakInMonth: Int,
    val ranking: List<HabitMonthlyStat>,
    val dailyPoints: List<DailyCompliancePoint>,
    val toadMessage: String
)

/** Cálculo puro del resumen mensual de cumplimiento. */
object MonthlySummaryCalculator {

    fun compute(
        yearMonth: YearMonth,
        habits: List<HabitEntity>,
        allDays: List<HabitDayEntity>,
        today: LocalDate
    ): MonthlySummary {
        val start = yearMonth.atDay(1)
        val end = yearMonth.atEndOfMonth()
        val monthDays = allDays.filter {
            val d = LocalDate.parse(it.date)
            !d.isBefore(start) && !d.isAfter(end) && !d.isAfter(today)
        }

        val byDate = monthDays.groupBy { LocalDate.parse(it.date) }
        var totalTasks = 0
        var totalDone = 0
        var perfectDays = 0
        var bestStreak = 0
        var runningStreak = 0

        val dailyPoints = mutableListOf<DailyCompliancePoint>()
        for (dayNum in 1..yearMonth.lengthOfMonth()) {
            val date = yearMonth.atDay(dayNum)
            if (date.isAfter(today)) break
            val entries = byDate[date].orEmpty()
            val outcome = StreakCalculator.evaluateDayOutcome(entries, isToday = date == today)
            val done = entries.count { it.status == HabitDayStatus.DONE }
            totalTasks += entries.size
            totalDone += done

            when (outcome) {
                DayOutcome.PERFECT -> {
                    perfectDays++
                    runningStreak++
                    if (runningStreak > bestStreak) bestStreak = runningStreak
                }
                DayOutcome.NO_TASKS, DayOutcome.IN_PROGRESS -> Unit
                DayOutcome.PARTIAL, DayOutcome.FAILED -> runningStreak = 0
            }

            dailyPoints.add(
                DailyCompliancePoint(
                    dayOfMonth = dayNum,
                    doneCount = done,
                    totalCount = entries.size,
                    outcome = outcome
                )
            )
        }

        val completionPercent = if (totalTasks == 0) 0 else ((totalDone * 100f) / totalTasks).toInt()

        val habitMap = habits.associateBy { it.id }
        val ranking = monthDays
            .groupBy { it.habitId }
            .mapNotNull { (habitId, entries) ->
                val habit = habitMap[habitId] ?: return@mapNotNull null
                val done = entries.count { it.status == HabitDayStatus.DONE }
                val total = entries.size
                val pct = if (total == 0) 0 else ((done * 100f) / total).toInt()
                HabitMonthlyStat(
                    habitId = habitId,
                    habitName = habit.name,
                    doneCount = done,
                    totalCount = total,
                    completionPercent = pct
                )
            }
            .sortedByDescending { it.completionPercent }

        val toadMessage = when {
            totalTasks == 0 -> "Todavía no hay registros en este mes. Arrancá hoy y dejame de mirar así."
            completionPercent >= 90 -> "Impecable lo tuyo. Casi ni te tuve que insistir este mes."
            completionPercent >= 70 -> "Buen mes, che. Se nota que le pusiste onda, aunque algún día patinaste."
            completionPercent >= 40 -> "Safaste raspando. El mes que viene te quiero más firme con las rachas."
            else -> "Flojísimo este mes. Menos excusas y más marcar como hechas."
        }

        return MonthlySummary(
            yearMonth = yearMonth,
            completionPercent = completionPercent,
            perfectDays = perfectDays,
            bestStreakInMonth = bestStreak,
            ranking = ranking,
            dailyPoints = dailyPoints,
            toadMessage = toadMessage
        )
    }
}
