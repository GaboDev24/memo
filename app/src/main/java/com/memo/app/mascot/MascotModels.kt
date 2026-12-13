package com.memo.app.mascot

/** Estados emocionales mínimos del sapo de Memo. */
enum class ToadMood {
    HAPPY,       // Todo hecho hoy
    NEUTRAL,     // Día en curso sin apuro
    WORRIED,     // Hay pendientes / insistente
    ANGRY,       // Día cerrado con faltas o racha cortada
    SLEEPING,    // Notificaciones desactivadas o fuera de franja
    CELEBRATING  // Hitos de racha: 3, 7, 30, 100 días
}

object ToadMilestones {
    private val milestones = setOf(3, 7, 30, 100)
    fun isMilestone(streakDays: Int): Boolean = streakDays in milestones
}
