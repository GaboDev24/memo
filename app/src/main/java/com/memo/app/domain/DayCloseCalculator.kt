package com.memo.app.domain

import com.memo.app.data.local.ClosedBy
import com.memo.app.data.local.HabitDayEntity
import com.memo.app.data.local.HabitDayStatus
import com.memo.app.data.local.HabitEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Resultado de la reconciliación de cierre de día (00:00 o recuperación tras apagado). */
data class DayClosePlan(
    val toMarkMissed: List<HabitDayEntity>,
    val missingPastDaysToInsert: List<HabitDayEntity>,
    val todayPendingToInsert: List<HabitDayEntity>
)

/** Lógica pura y determinística para cerrar días vencidos y asegurar pendientes de hoy. */
object DayCloseCalculator {

    fun computePlan(
        habits: List<HabitEntity>,
        existingDays: List<HabitDayEntity>,
        lastClosedDate: LocalDate?,
        today: LocalDate,
        nowMillis: Long,
        zoneId: ZoneId
    ): DayClosePlan {
        val todayStr = today.toString()

        // 1. Todo PENDING con fecha anterior a hoy pasa automáticamente a MISSED.
        val toMarkMissed = existingDays
            .filter { it.status == HabitDayStatus.PENDING && LocalDate.parse(it.date).isBefore(today) }
            .map {
                it.copy(
                    status = HabitDayStatus.MISSED,
                    updatedAt = nowMillis,
                    closedBy = ClosedBy.AUTO
                )
            }

        val existingKeys = existingDays.mapTo(HashSet()) { it.habitId to it.date }

        // 2. Recuperar días intermedios perdidos si el teléfono estuvo apagado entre lastClosedDate y ayer.
        val missingPastDays = mutableListOf<HabitDayEntity>()
        if (lastClosedDate != null && lastClosedDate.isBefore(today.minusDays(1))) {
            var cursor = lastClosedDate.plusDays(1)
            val yesterday = today.minusDays(1)
            while (!cursor.isAfter(yesterday)) {
                val dateStr = cursor.toString()
                for (habit in habits) {
                    val createdDate = Instant.ofEpochMilli(habit.createdAt).atZone(zoneId).toLocalDate()
                    if (!cursor.isBefore(createdDate) &&
                        HabitScheduleCalculator.isScheduledOn(habit, cursor) &&
                        (habit.id to dateStr) !in existingKeys
                    ) {
                        missingPastDays.add(
                            HabitDayEntity(
                                habitId = habit.id,
                                date = dateStr,
                                status = HabitDayStatus.MISSED,
                                updatedAt = nowMillis,
                                closedBy = ClosedBy.AUTO
                            )
                        )
                        existingKeys.add(habit.id to dateStr)
                    }
                }
                cursor = cursor.plusDays(1)
            }
        }

        // 3. Asegurar filas PENDING para las rachas que aplican hoy y aún no tienen registro.
        val todayPending = mutableListOf<HabitDayEntity>()
        for (habit in habits) {
            if (HabitScheduleCalculator.isScheduledOn(habit, today) &&
                (habit.id to todayStr) !in existingKeys
            ) {
                todayPending.add(
                    HabitDayEntity(
                        habitId = habit.id,
                        date = todayStr,
                        status = HabitDayStatus.PENDING,
                        updatedAt = nowMillis,
                        closedBy = ClosedBy.AUTO
                    )
                )
            }
        }

        return DayClosePlan(
            toMarkMissed = toMarkMissed,
            missingPastDaysToInsert = missingPastDays,
            todayPendingToInsert = todayPending
        )
    }
}
