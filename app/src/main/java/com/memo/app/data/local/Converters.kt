package com.memo.app.data.local

import androidx.room.TypeConverter

/** Conversores de tipos enum para Room. */
class Converters {
    @TypeConverter
    fun fromScheduleType(value: ScheduleType): String = value.name

    @TypeConverter
    fun toScheduleType(value: String): ScheduleType = ScheduleType.valueOf(value)

    @TypeConverter
    fun fromHabitDayStatus(value: HabitDayStatus): String = value.name

    @TypeConverter
    fun toHabitDayStatus(value: String): HabitDayStatus = HabitDayStatus.valueOf(value)

    @TypeConverter
    fun fromClosedBy(value: ClosedBy): String = value.name

    @TypeConverter
    fun toClosedBy(value: String): ClosedBy = ClosedBy.valueOf(value)

    @TypeConverter
    fun fromNoteStatus(value: NoteStatus): String = value.name

    @TypeConverter
    fun toNoteStatus(value: String): NoteStatus = NoteStatus.valueOf(value)
}
