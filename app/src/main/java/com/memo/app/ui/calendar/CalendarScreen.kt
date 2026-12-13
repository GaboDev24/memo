package com.memo.app.ui.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.memo.app.data.local.HabitDayStatus
import com.memo.app.domain.DayOutcome
import com.memo.app.domain.FlameState
import com.memo.app.mascot.FlameView
import com.memo.app.ui.components.isReduceMotionEnabled
import com.memo.app.ui.theme.MemoColors
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val reduceMotion = isReduceMotionEnabled(LocalContext.current)
    val locale = Locale("es", "AR")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Column {
                        Text(
                            text = "${state.streakSummary.currentStreak} días seguidos",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Mejor racha global: ${state.streakSummary.bestStreak} días",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FlameView(
                        flameState = state.streakSummary.flameState,
                        reduceMotion = reduceMotion,
                        size = 40.dp
                    )
                }
            }
        }

        // Navegación de mes
        item {
            val monthName = state.currentMonth.month.getDisplayName(TextStyle.FULL, locale)
                .replaceFirstChar { it.uppercase() }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = viewModel::previousMonth) {
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Mes anterior",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Text(
                    text = "$monthName ${state.currentMonth.year}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                IconButton(onClick = viewModel::nextMonth) {
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Mes siguiente",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        // Grilla mensual
        item {
            val headers = listOf("L", "M", "X", "J", "V", "S", "D")
            Row(modifier = Modifier.fillMaxWidth()) {
                headers.forEach { label ->
                    Text(
                        text = label,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))

            val firstDayOffset = (state.currentMonth.atDay(1).dayOfWeek.value - 1)
            val totalSlots = firstDayOffset + state.days.size
            val rows = (totalSlots + 6) / 7

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (row in 0 until rows) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        for (col in 0 until 7) {
                            val idx = row * 7 + col - firstDayOffset
                            if (idx in state.days.indices) {
                                val cell = state.days[idx]
                                CalendarDayBox(
                                    cell = cell,
                                    reduceMotion = reduceMotion,
                                    onClick = { viewModel.selectDate(cell.date) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Rachas por hábito
        if (state.habitStreaks.isNotEmpty()) {
            item {
                Text(
                    text = "Rachas por hábito",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            items(state.habitStreaks, key = { it.first.id }) { (habit, summary) ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Text(habit.name, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Actual ${summary.currentStreak} d · Mejor ${summary.bestStreak} d",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }

    // Hoja inferior para corregir un día seleccionado
    val selDate = state.selectedDate
    if (selDate != null) {
        ModalBottomSheet(
            onDismissRequest = viewModel::clearSelection,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Detalle del ${selDate.dayOfMonth}/${selDate.monthValue}/${selDate.year}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (state.selectedDetails.isEmpty()) {
                    Text("No había rachas activas ese día.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    state.selectedDetails.forEach { detail ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = detail.habit.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    HabitDayStatus.DONE to "Hecha",
                                    HabitDayStatus.MISSED to "No hecha",
                                    HabitDayStatus.SKIPPED to "Omitida"
                                ).forEach { (st, label) ->
                                    FilterChip(
                                        selected = detail.status == st,
                                        onClick = { viewModel.correctStatus(detail.habit.id, selDate, st) },
                                        label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MemoColors.RedPrimary,
                                            selectedLabelColor = MemoColors.White
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun CalendarDayBox(
    cell: CalendarDayCell,
    reduceMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when (cell.outcome) {
        DayOutcome.PERFECT -> MaterialTheme.colorScheme.primaryContainer
        DayOutcome.PARTIAL -> MemoColors.RedDark
        DayOutcome.FAILED -> MaterialTheme.colorScheme.surfaceVariant
        DayOutcome.IN_PROGRESS -> MaterialTheme.colorScheme.surface
        DayOutcome.NO_TASKS -> MaterialTheme.colorScheme.background
    }
    val borderColor = when (cell.outcome) {
        DayOutcome.PERFECT -> MemoColors.RedPrimary
        DayOutcome.IN_PROGRESS -> MaterialTheme.colorScheme.onBackground
        else -> MaterialTheme.colorScheme.outline
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        if (cell.outcome == DayOutcome.PERFECT) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                FlameView(
                    flameState = FlameState(isLit = true, streakDays = 1, isAtRisk = false, isBrokenToday = false),
                    reduceMotion = reduceMotion,
                    size = 18.dp
                )
                Text(
                    text = cell.date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            Text(
                text = cell.date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = when (cell.outcome) {
                    DayOutcome.FAILED -> MemoColors.RedPrimary
                    DayOutcome.PARTIAL -> MemoColors.White
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}
