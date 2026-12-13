package com.memo.app.data

import com.memo.app.data.local.ClosedBy
import com.memo.app.data.local.HabitDao
import com.memo.app.data.local.HabitDayDao
import com.memo.app.data.local.HabitDayEntity
import com.memo.app.data.local.HabitDayStatus
import com.memo.app.data.local.HabitEntity
import com.memo.app.data.local.NoteDao
import com.memo.app.data.local.NoteEntity
import com.memo.app.data.local.NoteStatus
import com.memo.app.data.local.SettingsRepository
import com.memo.app.domain.ClockProvider
import com.memo.app.domain.DayCloseCalculator
import com.memo.app.domain.GlobalStreakSummary
import com.memo.app.domain.HabitScheduleCalculator
import com.memo.app.domain.HabitStreakSummary
import com.memo.app.domain.StreakCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** Ítem combinado para mostrar una racha en la pantalla Hoy. */
data class TodayHabitItem(
    val habit: HabitEntity,
    val status: HabitDayStatus,
    val streak: HabitStreakSummary
)

/** Repositorio central de Memo sobre la base local Room. */
@Singleton
class MemoRepository @Inject constructor(
    private val habitDao: HabitDao,
    private val habitDayDao: HabitDayDao,
    private val noteDao: NoteDao,
    private val settingsRepository: SettingsRepository,
    private val clock: ClockProvider
) {
    fun observeActiveHabits(): Flow<List<HabitEntity>> = habitDao.observeActiveHabits()

    fun observeAllHabits(): Flow<List<HabitEntity>> = habitDao.observeAllHabits()

    fun observeAllHabitDays(): Flow<List<HabitDayEntity>> = habitDayDao.observeAll()

    fun observeNotes(): Flow<List<NoteEntity>> = noteDao.observeAll()

    fun observeGlobalStreaks(): Flow<GlobalStreakSummary> {
        return habitDayDao.observeAll().map { allDays ->
            StreakCalculator.computeGlobalStreaks(allDays, clock.today())
        }
    }

    suspend fun getGlobalStreaksNow(): GlobalStreakSummary {
        return StreakCalculator.computeGlobalStreaks(habitDayDao.getAll(), clock.today())
    }

    fun observeOtherActiveHabitsToday(): Flow<List<HabitEntity>> {
        return combine(
            habitDao.observeActiveHabits(),
            habitDayDao.observeAll()
        ) { habits, allDays ->
            val today = clock.today()
            val todayStr = today.toString()
            val todayIds = allDays.filter { it.date == todayStr }.mapTo(HashSet()) { it.habitId }
            habits.filter { habit ->
                !habit.archived &&
                    !HabitScheduleCalculator.isScheduledOn(habit, today) &&
                    habit.id !in todayIds
            }
        }
    }

    fun observeTodayItems(): Flow<List<TodayHabitItem>> {
        return combine(
            habitDao.observeActiveHabits(),
            habitDayDao.observeAll()
        ) { habits, allDays ->
            val today = clock.today()
            val todayStr = today.toString()
            val todayMap = allDays.filter { it.date == todayStr }.associateBy { it.habitId }

            habits
                .filter { habit ->
                    HabitScheduleCalculator.isScheduledOn(habit, today) || todayMap.containsKey(habit.id)
                }
                .filter { !it.paused && !it.archived }
                .map { habit ->
                    val status = todayMap[habit.id]?.status ?: HabitDayStatus.PENDING
                    val streak = StreakCalculator.computeHabitStreak(habit, allDays, today)
                    TodayHabitItem(habit = habit, status = status, streak = streak)
                }
        }
    }

    /** Ejecuta el cierre determinístico de días vencidos y asegura los pendientes de hoy. */
    suspend fun reconcileDays(): Boolean {
        val today = clock.today()
        val now = clock.nowMillis()
        val settings = settingsRepository.getSettings()
        val lastClosed = settings.lastClosedDate.takeIf { it.isNotBlank() }?.let { LocalDate.parse(it) }

        val habits = habitDao.getAllHabits()
        val existingDays = habitDayDao.getAll()

        val plan = DayCloseCalculator.computePlan(
            habits = habits,
            existingDays = existingDays,
            lastClosedDate = lastClosed,
            today = today,
            nowMillis = now,
            zoneId = clock.zoneId()
        )

        var changed = false
        if (plan.toMarkMissed.isNotEmpty()) {
            habitDayDao.upsertAll(plan.toMarkMissed)
            changed = true
        }
        if (plan.missingPastDaysToInsert.isNotEmpty()) {
            habitDayDao.upsertAll(plan.missingPastDaysToInsert)
            changed = true
        }
        if (plan.todayPendingToInsert.isNotEmpty()) {
            habitDayDao.upsertAll(plan.todayPendingToInsert)
            changed = true
        }

        val yesterdayStr = today.minusDays(1).toString()
        if (settings.lastClosedDate != yesterdayStr) {
            settingsRepository.setLastClosedDate(yesterdayStr)
        }
        return changed
    }

    suspend fun saveHabit(habit: HabitEntity): Long {
        val id = if (habit.id == 0L) {
            habitDao.insert(habit)
        } else {
            habitDao.update(habit)
            habit.id
        }
        reconcileDays()
        return id
    }

    suspend fun getHabitById(id: Long): HabitEntity? = habitDao.getById(id)

    suspend fun setHabitPaused(id: Long, paused: Boolean) {
        habitDao.setPaused(id, paused)
    }

    suspend fun setHabitArchived(id: Long, archived: Boolean) {
        habitDao.setArchived(id, archived)
    }

    suspend fun setHabitDayStatus(
        habitId: Long,
        date: LocalDate,
        status: HabitDayStatus,
        closedBy: ClosedBy = ClosedBy.USER
    ) {
        val dateStr = date.toString()
        val existing = habitDayDao.getOne(habitId, dateStr)
        val now = clock.nowMillis()
        val entity = existing?.copy(
            status = status,
            updatedAt = now,
            closedBy = closedBy
        ) ?: HabitDayEntity(
            habitId = habitId,
            date = dateStr,
            status = status,
            updatedAt = now,
            closedBy = closedBy
        )
        habitDayDao.upsert(entity)
    }

    suspend fun saveNote(note: NoteEntity): Long {
        return if (note.id == 0L) {
            noteDao.insert(note)
        } else {
            noteDao.update(note)
            note.id
        }
    }

    suspend fun updateNoteStatus(id: Long, status: NoteStatus) {
        noteDao.updateStatus(id, status)
    }

    suspend fun deleteNote(id: Long) {
        noteDao.deleteById(id)
    }

    suspend fun getNoteById(id: Long): NoteEntity? = noteDao.getById(id)
}
