package com.memo.app.ui.summary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.memo.app.data.MemoRepository
import com.memo.app.domain.ClockProvider
import com.memo.app.domain.MonthlySummary
import com.memo.app.domain.MonthlySummaryCalculator
import com.memo.app.mascot.ToadMood
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth
import javax.inject.Inject

data class SummaryUiState(
    val summary: MonthlySummary? = null,
    val toadMood: ToadMood = ToadMood.NEUTRAL
)

@HiltViewModel
class SummaryViewModel @Inject constructor(
    repository: MemoRepository,
    private val clock: ClockProvider
) : ViewModel() {

    private val selectedMonth = MutableStateFlow(YearMonth.from(clock.today()))

    val uiState: StateFlow<SummaryUiState> = combine(
        repository.observeAllHabits(),
        repository.observeAllHabitDays(),
        selectedMonth
    ) { habits, allDays, month ->
        val summary = MonthlySummaryCalculator.compute(
            yearMonth = month,
            habits = habits,
            allDays = allDays,
            today = clock.today()
        )
        val mood = when {
            summary.completionPercent >= 90 -> ToadMood.CELEBRATING
            summary.completionPercent >= 70 -> ToadMood.HAPPY
            summary.completionPercent >= 40 -> ToadMood.WORRIED
            else -> ToadMood.ANGRY
        }
        SummaryUiState(summary = summary, toadMood = mood)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SummaryUiState()
    )

    fun previousMonth() {
        selectedMonth.value = selectedMonth.value.minusMonths(1)
    }

    fun nextMonth() {
        selectedMonth.value = selectedMonth.value.plusMonths(1)
    }
}
