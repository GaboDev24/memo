package com.memo.app.domain

/** Interfaz para disparar reprogramación de alarmas y actualización de widgets desde la capa UI/Datos. */
interface SchedulingCoordinator {
    suspend fun rescheduleAll()
    suspend fun cancelHabitReminders(habitId: Long)
    suspend fun notifyFlameLitIfNeeded(streakDays: Int)
    suspend fun updateWidgets()
}
