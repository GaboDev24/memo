package com.memo.app.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

/** Canales de notificación separados para Rachas, Notas y Resumen mensual. */
object NotificationChannels {
    const val CHANNEL_HABITS = "memo_habits"
    const val CHANNEL_NOTES = "memo_notes"
    const val CHANNEL_SUMMARY = "memo_summary"

    fun createAll(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val habitsChannel = NotificationChannel(
            CHANNEL_HABITS,
            "Rachas y recordatorios",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Avisos insistentes de tus rachas pendientes."
        }

        val notesChannel = NotificationChannel(
            CHANNEL_NOTES,
            "Notas de recordatorio",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Avisos únicos de tus notas rápidas."
        }

        val summaryChannel = NotificationChannel(
            CHANNEL_SUMMARY,
            "Resumen mensual y llama",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Resumen del mes anterior y aviso silencioso de llama encendida."
        }

        manager.createNotificationChannels(listOf(habitsChannel, notesChannel, summaryChannel))
    }
}
