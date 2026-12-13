package com.memo.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Query("SELECT * FROM habit WHERE archived = 0 ORDER BY createdAt ASC")
    fun observeActiveHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habit ORDER BY createdAt ASC")
    fun observeAllHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habit WHERE archived = 0")
    suspend fun getActiveHabits(): List<HabitEntity>

    @Query("SELECT * FROM habit")
    suspend fun getAllHabits(): List<HabitEntity>

    @Query("SELECT * FROM habit WHERE id = :id")
    suspend fun getById(id: Long): HabitEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(habit: HabitEntity): Long

    @Update
    suspend fun update(habit: HabitEntity)

    @Query("UPDATE habit SET paused = :paused WHERE id = :id")
    suspend fun setPaused(id: Long, paused: Boolean)

    @Query("UPDATE habit SET archived = :archived WHERE id = :id")
    suspend fun setArchived(id: Long, archived: Boolean)

    @Query("DELETE FROM habit WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface HabitDayDao {
    @Query("SELECT * FROM habit_day WHERE date = :date")
    fun observeByDate(date: String): Flow<List<HabitDayEntity>>

    @Query("SELECT * FROM habit_day ORDER BY date ASC")
    fun observeAll(): Flow<List<HabitDayEntity>>

    @Query("SELECT * FROM habit_day WHERE date BETWEEN :startDate AND :endDate ORDER BY date ASC")
    fun observeBetween(startDate: String, endDate: String): Flow<List<HabitDayEntity>>

    @Query("SELECT * FROM habit_day WHERE date = :date")
    suspend fun getByDate(date: String): List<HabitDayEntity>

    @Query("SELECT * FROM habit_day WHERE habitId = :habitId AND date = :date LIMIT 1")
    suspend fun getOne(habitId: Long, date: String): HabitDayEntity?

    @Query("SELECT * FROM habit_day WHERE status = 'PENDING' AND date < :todayDate")
    suspend fun getOverduePending(todayDate: String): List<HabitDayEntity>

    @Query("SELECT * FROM habit_day")
    suspend fun getAll(): List<HabitDayEntity>

    @Query("SELECT MAX(date) FROM habit_day")
    suspend fun getLatestRecordedDate(): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(day: HabitDayEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(days: List<HabitDayEntity>)
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM note ORDER BY remindAt ASC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM note WHERE status = 'ACTIVE'")
    suspend fun getActiveNotes(): List<NoteEntity>

    @Query("SELECT * FROM note")
    suspend fun getAll(): List<NoteEntity>

    @Query("SELECT * FROM note WHERE id = :id")
    suspend fun getById(id: Long): NoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: NoteEntity): Long

    @Update
    suspend fun update(note: NoteEntity)

    @Query("UPDATE note SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: NoteStatus)

    @Query("DELETE FROM note WHERE id = :id")
    suspend fun deleteById(id: Long)
}
