package com.memo.app.ui.summary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.memo.app.domain.DayOutcome
import com.memo.app.domain.FlameState
import com.memo.app.mascot.FlameView
import com.memo.app.mascot.ToadView
import com.memo.app.ui.components.isReduceMotionEnabled
import com.memo.app.ui.theme.MemoColors
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun SummaryScreen(
    viewModel: SummaryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val summary = state.summary ?: return
    val reduceMotion = isReduceMotionEnabled(LocalContext.current)
    val locale = Locale("es", "AR")
    val monthName = summary.yearMonth.month.getDisplayName(TextStyle.FULL, locale)
        .replaceFirstChar { it.uppercase() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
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
                    text = "$monthName ${summary.yearMonth.year}",
                    style = MaterialTheme.typography.headlineMedium,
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

        // Mensaje del sapo
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp)
                ) {
                    ToadView(mood = state.toadMood, reduceMotion = reduceMotion, size = 64.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = summary.toadMessage,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Métricas clave del mes
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                MetricBox(
                    value = "${summary.completionPercent}%",
                    label = "Cumplimiento",
                    modifier = Modifier.weight(1f)
                )
                MetricBox(
                    value = "${summary.perfectDays}",
                    label = "Días perfectos",
                    showFlame = summary.perfectDays > 0,
                    reduceMotion = reduceMotion,
                    modifier = Modifier.weight(1f)
                )
                MetricBox(
                    value = "${summary.bestStreakInMonth} d",
                    label = "Mejor racha",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Gráfico simple por día
        if (summary.dailyPoints.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Actividad diaria",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.Bottom,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                        ) {
                            summary.dailyPoints.forEach { pt ->
                                val ratio = if (pt.totalCount == 0) 0.1f else {
                                    (pt.doneCount.toFloat() / pt.totalCount).coerceIn(0.15f, 1f)
                                }
                                val barColor = when (pt.outcome) {
                                    DayOutcome.PERFECT -> MemoColors.RedPrimary
                                    DayOutcome.PARTIAL -> MaterialTheme.colorScheme.onSurface
                                    DayOutcome.FAILED -> MemoColors.RedDark
                                    else -> MaterialTheme.colorScheme.outline
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height((60 * ratio).dp)
                                        .background(barColor, RoundedCornerShape(2.dp))
                                )
                            }
                        }
                    }
                }
            }
        }

        if (summary.ranking.isNotEmpty()) {
            item {
                Text(
                    text = "Ranking de rachas",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            items(summary.ranking, key = { it.habitId }) { item ->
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.habitName, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${item.doneCount} de ${item.totalCount} días",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Text(
                            text = "${item.completionPercent}%",
                            color = if (item.completionPercent >= 80) MemoColors.RedPrimary else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricBox(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    showFlame: Boolean = false,
    reduceMotion: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (showFlame) {
                    FlameView(
                        flameState = FlameState(true, 1, false, false),
                        reduceMotion = reduceMotion,
                        size = 20.dp
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
