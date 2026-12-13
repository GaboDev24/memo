package com.memo.app.di

import com.memo.app.domain.SchedulingCoordinator
import com.memo.app.scheduling.AlarmScheduler
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SchedulingModule {

    @Binds
    @Singleton
    abstract fun bindSchedulingCoordinator(impl: AlarmScheduler): SchedulingCoordinator
}
