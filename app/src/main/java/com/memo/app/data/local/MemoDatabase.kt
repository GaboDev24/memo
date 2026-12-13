package com.memo.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/** Base de datos Room 100% local de Memo. Fuente única de verdad. */
@Database(
    entities = [
        HabitEntity::class,
        HabitDayEntity::class,
        NoteEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class MemoDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun habitDayDao(): HabitDayDao
    abstract fun noteDao(): NoteDao
}
