package com.memo.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Tipo de programación de días en que aplica una racha. */
enum class ScheduleType {
    DAILY,
    WEEKDAYS,
    EVERY_N_DAYS
}

/** Estado de una racha para un día calendario concreto. */
enum class HabitDayStatus {
    PENDING,
    DONE,
    SKIPPED,
    MISSED
}

/** Quién cerró o actualizó el estado de un día. */
enum class ClosedBy {
    USER,
    AUTO
}

/** Estado de una nota de recordatorio única. */
enum class NoteStatus {
    ACTIVE,
    DONE,
    DISMISSED
}

/** Entidad principal de racha (hábito/tarea configurable). */
@Entity(tableName = "habit")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val icon: String,
    val scheduleType: ScheduleType,
    val weekdaysMask: Int,
    val everyNDays: Int,
    val anchorDate: String, // yyyy-MM-dd: fecha desde la cual rige la programación actual
    val reminderIntervalMinutes: Int,
    val windowStartMinutes: Int,
    val windowEndMinutes: Int,
    val firstReminderMinutes: Int,
    val notificationsEnabled: Boolean = true,
    val paused: Boolean = false,
    val archived: Boolean = false,
    val createdAt: Long
)

/** Registro diario de cumplimiento de una racha. */
@Entity(
    tableName = "habit_day",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["habitId", "date"], unique = true),
        Index(value = ["date"])
    ]
)
data class HabitDayEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val habitId: Long,
    val date: String, // yyyy-MM-dd
    val status: HabitDayStatus,
    val updatedAt: Long,
    val closedBy: ClosedBy
)

/** Nota rápida con recordatorio único. */
@Entity(tableName = "note")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val text: String,
    val remindAt: Long,
    val status: NoteStatus,
    val createdAt: Long
)
