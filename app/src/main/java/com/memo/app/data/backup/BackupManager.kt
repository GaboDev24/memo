package com.memo.app.data.backup

import androidx.room.withTransaction
import com.memo.app.data.local.ClosedBy
import com.memo.app.data.local.HabitDao
import com.memo.app.data.local.HabitDayDao
import com.memo.app.data.local.HabitDayEntity
import com.memo.app.data.local.HabitDayStatus
import com.memo.app.data.local.HabitEntity
import com.memo.app.data.local.MemoDatabase
import com.memo.app.data.local.NoteDao
import com.memo.app.data.local.NoteEntity
import com.memo.app.data.local.NoteStatus
import com.memo.app.data.local.ScheduleType
import com.memo.app.domain.ClockProvider
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class BackupHabitDto(
    val id: Long,
    val name: String,
    val icon: String,
    val scheduleType: String,
    val weekdaysMask: Int,
    val everyNDays: Int,
    val anchorDate: String,
    val reminderIntervalMinutes: Int,
    val windowStartMinutes: Int,
    val windowEndMinutes: Int,
    val firstReminderMinutes: Int,
    val notificationsEnabled: Boolean,
    val paused: Boolean,
    val archived: Boolean,
    val createdAt: Long
)

@Serializable
data class BackupHabitDayDto(
    val habitId: Long,
    val date: String,
    val status: String,
    val updatedAt: Long,
    val closedBy: String
)

@Serializable
data class BackupNoteDto(
    val text: String,
    val remindAt: Long,
    val status: String,
    val createdAt: Long
)

@Serializable
data class MemoBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAt: Long,
    val habits: List<BackupHabitDto>,
    val habitDays: List<BackupHabitDayDto>,
    val notes: List<BackupNoteDto>
)

/** Exporta e importa la base completa de Memo en JSON sin duplicar registros. */
@Singleton
class BackupManager @Inject constructor(
    private val db: MemoDatabase,
    private val habitDao: HabitDao,
    private val habitDayDao: HabitDayDao,
    private val noteDao: NoteDao,
    private val clock: ClockProvider
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    suspend fun exportToJson(): String {
        val habits = habitDao.getAllHabits().map {
            BackupHabitDto(
                id = it.id,
                name = it.name,
                icon = it.icon,
                scheduleType = it.scheduleType.name,
                weekdaysMask = it.weekdaysMask,
                everyNDays = it.everyNDays,
                anchorDate = it.anchorDate,
                reminderIntervalMinutes = it.reminderIntervalMinutes,
                windowStartMinutes = it.windowStartMinutes,
                windowEndMinutes = it.windowEndMinutes,
                firstReminderMinutes = it.firstReminderMinutes,
                notificationsEnabled = it.notificationsEnabled,
                paused = it.paused,
                archived = it.archived,
                createdAt = it.createdAt
            )
        }
        val days = habitDayDao.getAll().map {
            BackupHabitDayDto(
                habitId = it.habitId,
                date = it.date,
                status = it.status.name,
                updatedAt = it.updatedAt,
                closedBy = it.closedBy.name
            )
        }
        val notes = noteDao.getAll().map {
            BackupNoteDto(
                text = it.text,
                remindAt = it.remindAt,
                status = it.status.name,
                createdAt = it.createdAt
            )
        }
        return json.encodeToString(
            MemoBackupPayload(
                exportedAt = clock.nowMillis(),
                habits = habits,
                habitDays = days,
                notes = notes
            )
        )
    }

    suspend fun importFromJson(rawJson: String): Int {
        val payload = json.decodeFromString<MemoBackupPayload>(rawJson)
        var importedCount = 0

        db.withTransaction {
            val existingHabits = habitDao.getAllHabits()
            val idMapping = mutableMapOf<Long, Long>()

            for (dto in payload.habits) {
                val match = existingHabits.firstOrNull {
                    it.name == dto.name && it.createdAt == dto.createdAt
                }
                val targetId = if (match != null) {
                    match.id
                } else {
                    importedCount++
                    habitDao.insert(
                        HabitEntity(
                            name = dto.name,
                            icon = dto.icon,
                            scheduleType = ScheduleType.valueOf(dto.scheduleType),
                            weekdaysMask = dto.weekdaysMask,
                            everyNDays = dto.everyNDays,
                            anchorDate = dto.anchorDate,
                            reminderIntervalMinutes = dto.reminderIntervalMinutes,
                            windowStartMinutes = dto.windowStartMinutes,
                            windowEndMinutes = dto.windowEndMinutes,
                            firstReminderMinutes = dto.firstReminderMinutes,
                            notificationsEnabled = dto.notificationsEnabled,
                            paused = dto.paused,
                            archived = dto.archived,
                            createdAt = dto.createdAt
                        )
                    )
                }
                idMapping[dto.id] = targetId
            }

            for (dayDto in payload.habitDays) {
                val mappedHabitId = idMapping[dayDto.habitId] ?: continue
                val existing = habitDayDao.getOne(mappedHabitId, dayDto.date)
                if (existing == null || dayDto.updatedAt > existing.updatedAt) {
                    habitDayDao.upsert(
                        HabitDayEntity(
                            id = existing?.id ?: 0L,
                            habitId = mappedHabitId,
                            date = dayDto.date,
                            status = HabitDayStatus.valueOf(dayDto.status),
                            updatedAt = dayDto.updatedAt,
                            closedBy = ClosedBy.valueOf(dayDto.closedBy)
                        )
                    )
                    importedCount++
                }
            }

            val existingNotes = noteDao.getAll()
            for (noteDto in payload.notes) {
                val exists = existingNotes.any {
                    it.text == noteDto.text && it.createdAt == noteDto.createdAt
                }
                if (!exists) {
                    noteDao.insert(
                        NoteEntity(
                            text = noteDto.text,
                            remindAt = noteDto.remindAt,
                            status = NoteStatus.valueOf(noteDto.status),
                            createdAt = noteDto.createdAt
                        )
                    )
                    importedCount++
                }
            }
        }
        return importedCount
    }
}
