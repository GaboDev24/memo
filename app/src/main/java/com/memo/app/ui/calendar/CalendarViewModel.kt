package com.memo.app.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.memo.app.data.MemoRepository
import com.memo.app.data.local.ClosedBy
import com.memo.app.data.local.HabitDayEntity
import com.memo.app.data.local.HabitDayStatus
import com.memo.app.data.local.HabitEntity
import com.memo.app.domain.ClockProvider
import com.memo.app.domain.DayOutcome
import com.memo.app.domain.FlameState
import com.memo.app.domain.GlobalStreakSummary
import com.memo.app.domain.HabitStreakSummary
import com.memo.app.domain.SchedulingCoordinator
import com.memo.app.domain.StreakCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class CalendarDayCell(
    val date: LocalDate,
    val outcome: DayOutcome
)

data class DayHabitDetail(
    val habit: HabitEntity,
    val status: HabitDayStatus
)

data class CalendarUiState(
    val currentMonth: YearMonth = YearMonth.now(),
    val days: List<CalendarDayCell> = emptyList(),
    val streakSummary: GlobalStreakSummary = GlobalStreakSummary(
        0, 0, FlameState(false, 0, false, false)
    ),
    val habitStreaks: List<Pair<HabitEntity, HabitStreakSummary>> = emptyList(),
    val selectedDate: LocalDate? = null,
    val selectedDetails: List<DayHabitDetail> = emptyList()
)

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val repository: MemoRepository,
    private val clock: ClockProvider,
    private val schedulingCoordinator: SchedulingCoordinator
) : ViewModel() {

    private val selectedMonth = MutableStateFlow(YearMonth.from(clock.today()))
    private val selectedDate = MutableStateFlow<LocalDate?>(null)

    val uiState: StateFlow<CalendarUiState> = combine(
        repository.observeAllHabits(),
        repository.observeAllHabitDays(),
        selectedMonth,
        selectedDate
    ) { habits, allDays, month, selDate ->
        val today = clock.today()
        val byDate = allDays.groupBy { LocalDate.parse(it.date) }

        val cells = (1..month.lengthOfMonth()).map { dayNum ->
            val d = month.atDay(dayNum)
            val outcome = if (d.isAfter(today)) {
                DayOutcome.NO_TASKS
            } else {
                StreakCalculator.evaluateDayOutcome(byDate[d].orEmpty(), isToday = d == today)
            }
            CalendarDayCell(date = d, outcome = outcome)
        }

        val habitMap = habits.associateBy { it.id }
        val details = if (selDate != null && !selDate.isAfter(today)) {
            val entries = byDate[selDate].orEmpty()
            val mapped = entries.mapNotNull { entry ->
                habitMap[entry.habitId]?.let { DayHabitDetail(it, entry.status) }
            }
            // Si es hoy o un día pasado sin filas, también permitir corregir hábitos activos
            if (mapped.isNotEmpty()) mapped else habits.filter { !it.archived }.map {
                DayHabitDetail(it, HabitDayStatus.MISSED)
            }
        } else {
            emptyList()
        }

        val perHabit = habits.filter { !it.archived }.map { h ->
            h to StreakCalculator.computeHabitStreak(h, allDays, today)
        }

        CalendarUiState(
            currentMonth = month,
            days = cells,
            streakSummary = StreakCalculator.computeGlobalStreaks(allDays, today),
            habitStreaks = perHabit,
            selectedDate = selDate,
            selectedDetails = details
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CalendarUiState(currentMonth = YearMonth.from(clock.today()))
    )

    fun previousMonth() {
        selectedMonth.value = selectedMonth.value.minusMonths(1)
    }

    fun nextMonth() {
        selectedMonth.value = selectedMonth.value.plusMonths(1)
    }

    fun selectDate(date: LocalDate) {
        if (!date.isAfter(clock.today())) {
            selectedDate.value = date
        }
    }

    fun clearSelection() {
        selectedDate.value = null
    }

    fun correctStatus(habitId: Long, date: LocalDate, newStatus: HabitDayStatus) {
        viewModelScope.launch {
            repository.setHabitDayStatus(habitId, date, newStatus, ClosedBy.USER)
            schedulingCoordinator.rescheduleAll()
            schedulingCoordinator.updateWidgets()
        }
    }
}
