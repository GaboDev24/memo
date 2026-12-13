package com.memo.app.ui.habitform

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.memo.app.data.MemoRepository
import com.memo.app.data.local.HabitEntity
import com.memo.app.data.local.ScheduleType
import com.memo.app.data.local.SettingsRepository
import com.memo.app.domain.ClockProvider
import com.memo.app.domain.SchedulingCoordinator
import com.memo.app.domain.WeekdayMask
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HabitFormUiState(
    val habitId: Long = 0L,
    val isEditMode: Boolean = false,
    val name: String = "",
    val icon: String = "check",
    val everyDay: Boolean = true,
    val useEveryNDays: Boolean = false,
    val weekdaysMask: Int = WeekdayMask.ALL_DAYS,
    val everyNDays: Int = 2,
    val reminderIntervalMinutes: Int = 120,
    val windowStartMinutes: Int = 8 * 60,
    val windowEndMinutes: Int = 23 * 60,
    val firstReminderMinutes: Int = 9 * 60,
    val notificationsEnabled: Boolean = true,
    val paused: Boolean = false,
    val archived: Boolean = false,
    val debugShortIntervals: Boolean = false,
    val nameError: String? = null,
    val saved: Boolean = false
)

@HiltViewModel
class HabitFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: MemoRepository,
    private val settingsRepository: SettingsRepository,
    private val clock: ClockProvider,
    private val schedulingCoordinator: SchedulingCoordinator
) : ViewModel() {

    private val habitIdArg: Long = savedStateHandle.get<Long>("habitId") ?: 0L

    private val _uiState = MutableStateFlow(HabitFormUiState())
    val uiState: StateFlow<HabitFormUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val settings = settingsRepository.getSettings()
            if (habitIdArg > 0L) {
                val existing = repository.getHabitById(habitIdArg)
                if (existing != null) {
                    _uiState.value = HabitFormUiState(
                        habitId = existing.id,
                        isEditMode = true,
                        name = existing.name,
                        icon = existing.icon,
                        everyDay = existing.scheduleType == ScheduleType.DAILY,
                        useEveryNDays = existing.scheduleType == ScheduleType.EVERY_N_DAYS,
                        weekdaysMask = existing.weekdaysMask,
                        everyNDays = existing.everyNDays,
                        reminderIntervalMinutes = existing.reminderIntervalMinutes,
                        windowStartMinutes = existing.windowStartMinutes,
                        windowEndMinutes = existing.windowEndMinutes,
                        firstReminderMinutes = existing.firstReminderMinutes,
                        notificationsEnabled = existing.notificationsEnabled,
                        paused = existing.paused,
                        archived = existing.archived,
                        debugShortIntervals = settings.debugShortIntervalsEnabled
                    )
                    return@launch
                }
            }
            _uiState.update {
                it.copy(
                    windowStartMinutes = settings.defaultWindowStartMinutes,
                    windowEndMinutes = settings.defaultWindowEndMinutes,
                    debugShortIntervals = settings.debugShortIntervalsEnabled
                )
            }
        }
    }

    fun updateName(name: String) = _uiState.update { it.copy(name = name, nameError = null) }
    fun updateIcon(icon: String) = _uiState.update { it.copy(icon = icon) }

    fun setEveryDay(everyDay: Boolean) {
        _uiState.update {
            it.copy(
                everyDay = everyDay,
                useEveryNDays = if (everyDay) false else it.useEveryNDays
            )
        }
    }

    fun setUseEveryNDays(useEveryN: Boolean) {
        _uiState.update { it.copy(useEveryNDays = useEveryN) }
    }

    fun setWeekdaysMask(mask: Int) {
        _uiState.update { it.copy(weekdaysMask = mask) }
    }

    fun setEveryNDays(n: Int) {
        _uiState.update { it.copy(everyNDays = n.coerceIn(1, 30)) }
    }

    fun setIntervalMinutes(minutes: Int) {
        _uiState.update { it.copy(reminderIntervalMinutes = minutes.coerceAtLeast(1)) }
    }

    fun setWindowStart(minutes: Int) {
        _uiState.update { it.copy(windowStartMinutes = minutes) }
    }

    fun setWindowEnd(minutes: Int) {
        _uiState.update { it.copy(windowEndMinutes = minutes) }
    }

    fun setFirstReminder(minutes: Int) {
        _uiState.update { it.copy(firstReminderMinutes = minutes) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        _uiState.update { it.copy(notificationsEnabled = enabled) }
    }

    fun save() {
        val s = _uiState.value
        val trimmed = s.name.trim()
        if (trimmed.isEmpty()) {
            _uiState.update { it.copy(nameError = "Poné un nombre para la racha") }
            return
        }

        val scheduleType = when {
            s.everyDay -> ScheduleType.DAILY
            s.useEveryNDays -> ScheduleType.EVERY_N_DAYS
            else -> ScheduleType.WEEKDAYS
        }

        val safeMask = if (scheduleType == ScheduleType.WEEKDAYS && s.weekdaysMask == 0) {
            WeekdayMask.ALL_DAYS
        } else {
            s.weekdaysMask
        }

        viewModelScope.launch {
            val existing = if (s.habitId > 0L) repository.getHabitById(s.habitId) else null
            // Si cambia la programación al editar, rige desde hoy hacia adelante sin reescribir el pasado.
            val anchorDate = clock.today().toString()

            val entity = HabitEntity(
                id = s.habitId,
                name = trimmed,
                icon = s.icon,
                scheduleType = scheduleType,
                weekdaysMask = safeMask,
                everyNDays = s.everyNDays,
                anchorDate = anchorDate,
                reminderIntervalMinutes = s.reminderIntervalMinutes,
                windowStartMinutes = s.windowStartMinutes,
                windowEndMinutes = s.windowEndMinutes,
                firstReminderMinutes = s.firstReminderMinutes,
                notificationsEnabled = s.notificationsEnabled,
                paused = s.paused,
                archived = s.archived,
                createdAt = existing?.createdAt ?: clock.nowMillis()
            )
            repository.saveHabit(entity)
            runCatching { schedulingCoordinator.rescheduleAll() }
            runCatching { schedulingCoordinator.updateWidgets() }
            _uiState.update { it.copy(saved = true) }
        }
    }

    fun togglePaused() {
        val s = _uiState.value
        if (!s.isEditMode) return
        viewModelScope.launch {
            repository.setHabitPaused(s.habitId, !s.paused)
            schedulingCoordinator.rescheduleAll()
            schedulingCoordinator.updateWidgets()
            _uiState.update { it.copy(paused = !s.paused) }
        }
    }

    fun archive() {
        val s = _uiState.value
        if (!s.isEditMode) return
        viewModelScope.launch {
            repository.setHabitArchived(s.habitId, true)
            schedulingCoordinator.cancelHabitReminders(s.habitId)
            schedulingCoordinator.updateWidgets()
            _uiState.update { it.copy(saved = true) }
        }
    }
}
