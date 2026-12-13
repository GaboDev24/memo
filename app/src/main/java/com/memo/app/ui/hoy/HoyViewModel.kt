package com.memo.app.ui.hoy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.memo.app.data.MemoRepository
import com.memo.app.data.TodayHabitItem
import com.memo.app.data.local.HabitDayStatus
import com.memo.app.data.local.SettingsRepository
import com.memo.app.domain.ClockProvider
import com.memo.app.domain.FlameState
import com.memo.app.domain.GlobalStreakSummary
import com.memo.app.domain.SchedulingCoordinator
import com.memo.app.mascot.ToadMilestones
import com.memo.app.mascot.ToadMood
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HoyUiState(
    val items: List<TodayHabitItem> = emptyList(),
    val otherDayHabits: List<com.memo.app.data.local.HabitEntity> = emptyList(),
    val streakSummary: GlobalStreakSummary = GlobalStreakSummary(
        currentStreak = 0,
        bestStreak = 0,
        flameState = FlameState(isLit = false, streakDays = 0, isAtRisk = false, isBrokenToday = false)
    ),
    val toadMood: ToadMood = ToadMood.NEUTRAL,
    val toadMessage: String = "",
    val notificationsEnabled: Boolean = true
)

@HiltViewModel
class HoyViewModel @Inject constructor(
    private val repository: MemoRepository,
    private val settingsRepository: SettingsRepository,
    private val clock: ClockProvider,
    private val schedulingCoordinator: SchedulingCoordinator
) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.reconcileDays()
            schedulingCoordinator.rescheduleAll()
        }
    }

    val uiState: StateFlow<HoyUiState> = combine(
        repository.observeTodayItems(),
        repository.observeOtherActiveHabitsToday(),
        repository.observeGlobalStreaks(),
        settingsRepository.settingsFlow
    ) { items, otherHabits, summary, settings ->
        val pendingCount = items.count { it.status == HabitDayStatus.PENDING }
        val nowMinutes = clock.nowLocalMinutes()
        val outsideWindow = nowMinutes < settings.defaultWindowStartMinutes ||
            nowMinutes > settings.defaultWindowEndMinutes

        val mood = when {
            !settings.notificationsMasterEnabled || outsideWindow -> ToadMood.SLEEPING
            summary.flameState.isBrokenToday -> ToadMood.ANGRY
            items.isNotEmpty() && pendingCount == 0 && ToadMilestones.isMilestone(summary.currentStreak) ->
                ToadMood.CELEBRATING
            items.isNotEmpty() && pendingCount == 0 -> ToadMood.HAPPY
            pendingCount > 0 -> ToadMood.WORRIED
            else -> ToadMood.NEUTRAL
        }

        val message = buildToadMessage(
            items = items,
            pendingCount = pendingCount,
            summary = summary,
            mood = mood
        )

        HoyUiState(
            items = items,
            otherDayHabits = otherHabits,
            streakSummary = summary,
            toadMood = mood,
            toadMessage = message,
            notificationsEnabled = settings.notificationsMasterEnabled
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HoyUiState()
    )

    fun markDone(habitId: Long) {
        viewModelScope.launch {
            val wasLit = repository.getGlobalStreaksNow().flameState.isLit
            repository.setHabitDayStatus(habitId, clock.today(), HabitDayStatus.DONE)
            schedulingCoordinator.cancelHabitReminders(habitId)
            schedulingCoordinator.updateWidgets()

            // Calcular la racha real desde la base de datos después de guardar
            val afterSummary = repository.getGlobalStreaksNow()
            if (!wasLit && afterSummary.flameState.isLit) {
                schedulingCoordinator.notifyFlameLitIfNeeded(afterSummary.currentStreak)
            }
        }
    }

    fun markSkipped(habitId: Long) {
        viewModelScope.launch {
            repository.setHabitDayStatus(habitId, clock.today(), HabitDayStatus.SKIPPED)
            schedulingCoordinator.cancelHabitReminders(habitId)
            schedulingCoordinator.updateWidgets()
        }
    }

    fun undoToPending(habitId: Long) {
        viewModelScope.launch {
            repository.setHabitDayStatus(habitId, clock.today(), HabitDayStatus.PENDING)
            schedulingCoordinator.rescheduleAll()
            schedulingCoordinator.updateWidgets()
        }
    }

    private fun buildToadMessage(
        items: List<TodayHabitItem>,
        pendingCount: Int,
        summary: GlobalStreakSummary,
        mood: ToadMood
    ): String {
        if (items.isEmpty()) {
            return "Hoy no tenés nada programado. Aprovechá o creá una racha nueva."
        }
        return when (mood) {
            ToadMood.CELEBRATING -> "Tremendo: ${summary.currentStreak} días seguidos. Hito desbloqueado."
            ToadMood.HAPPY -> "Todo listo por hoy. La llama quedó prendida."
            ToadMood.ANGRY -> "Omitiste algo hoy y se cortó la racha. Mañana se arranca de cero."
            ToadMood.SLEEPING -> if (pendingCount > 0) {
                "Estoy en modo descanso, pero todavía te ${if (pendingCount == 1) "falta una" else "faltan $pendingCount"}."
            } else {
                "Todo tranquilo por acá. Descansá."
            }
            ToadMood.WORRIED -> if (pendingCount == 1) {
                "Te falta una sola. Marcala como hecha y prendé la llama."
            } else {
                "Te faltan $pendingCount rachas hoy. No me hagas insistir."
            }
            ToadMood.NEUTRAL -> "Día en marcha. Vos podés."
        }
    }
}
