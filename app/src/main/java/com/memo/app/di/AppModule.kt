package com.memo.app.di

import android.content.Context
import androidx.room.Room
import com.memo.app.data.local.HabitDao
import com.memo.app.data.local.HabitDayDao
import com.memo.app.data.local.MemoDatabase
import com.memo.app.data.local.NoteDao
import com.memo.app.domain.ClockProvider
import com.memo.app.domain.SystemClockProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideMemoDatabase(@ApplicationContext context: Context): MemoDatabase {
        return Room.databaseBuilder(
            context,
            MemoDatabase::class.java,
            "memo.db"
        ).build()
    }

    @Provides
    fun provideHabitDao(db: MemoDatabase): HabitDao = db.habitDao()

    @Provides
    fun provideHabitDayDao(db: MemoDatabase): HabitDayDao = db.habitDayDao()

    @Provides
    fun provideNoteDao(db: MemoDatabase): NoteDao = db.noteDao()

    @Provides
    @Singleton
    fun provideClockProvider(): ClockProvider = SystemClockProvider()

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }
}
