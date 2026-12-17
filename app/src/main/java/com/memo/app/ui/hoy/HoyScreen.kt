package com.memo.app.ui.hoy

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.memo.app.data.TodayHabitItem
import com.memo.app.data.local.HabitDayStatus
import com.memo.app.mascot.FlameView
import com.memo.app.mascot.ToadView
import com.memo.app.ui.components.HabitIcons
import com.memo.app.ui.components.isReduceMotionEnabled
import com.memo.app.ui.components.pressBounce
import com.memo.app.ui.theme.MemoColors

@Composable
fun HoyScreen(
    onCreateHabit: () -> Unit,
    onEditHabit: (Long) -> Unit,
    viewModel: HoyViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val reduceMotion = isReduceMotionEnabled(LocalContext.current)

    val pendingItems = state.items.filter { it.status == HabitDayStatus.PENDING }
    val finishedItems = state.items.filter { it.status != HabitDayStatus.PENDING }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            val fabInteraction = remember { MutableInteractionSource() }
            FloatingActionButton(
                onClick = onCreateHabit,
                interactionSource = fabInteraction,
                containerColor = MemoColors.RedPrimary,
                contentColor = MemoColors.White,
                modifier = Modifier.pressBounce(fabInteraction, reduceMotion)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Nueva racha")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Cabecera de estado: Memo + Llama + Días seguidos
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (state.streakSummary.flameState.isLit) MemoColors.RedPrimary else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                ToadView(
                                    mood = state.toadMood,
                                    reduceMotion = reduceMotion,
                                    size = 104.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "${state.streakSummary.currentStreak} días seguidos",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Mejor racha: ${state.streakSummary.bestStreak} días",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            FlameView(
                                flameState = state.streakSummary.flameState,
                                reduceMotion = reduceMotion,
                                size = 48.dp
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = state.toadMessage,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (state.items.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Sin rachas para hoy",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tocá el botón + para armar tu primera racha.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (pendingItems.isNotEmpty()) {
                item {
                    Text(
                        text = "Pendientes (${pendingItems.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MemoColors.RedPrimary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(pendingItems, key = { it.habit.id }) { item ->
                    PendingHabitRow(
                        item = item,
                        reduceMotion = reduceMotion,
                        onDone = { viewModel.markDone(item.habit.id) },
                        onSkip = { viewModel.markSkipped(item.habit.id) },
                        onEdit = { onEditHabit(item.habit.id) },
                        modifier = if (reduceMotion) Modifier else Modifier.animateItem()
                    )
                }
            }

            if (finishedItems.isNotEmpty()) {
                item {
                    Text(
                        text = "Resueltas hoy (${finishedItems.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(finishedItems, key = { it.habit.id }) { item ->
                    FinishedHabitRow(
                        item = item,
                        onUndo = { viewModel.undoToPending(item.habit.id) },
                        onEdit = { onEditHabit(item.habit.id) },
                        modifier = if (reduceMotion) Modifier else Modifier.animateItem()
                    )
                }
            }

            if (state.otherDayHabits.isNotEmpty()) {
                item {
                    Text(
                        text = "Otros días (${state.otherDayHabits.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(state.otherDayHabits, key = { "other_${it.id}" }) { habit ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEditHabit(habit.id) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = HabitIcons.resolve(habit.icon),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = habit.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (habit.paused) "Pausada · tocá para editar" else "No aplica hoy · tocá para editar",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }
}

@Composable
private fun PendingHabitRow(
    item: TodayHabitItem,
    reduceMotion: Boolean,
    onDone: () -> Unit,
    onSkip: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MemoColors.RedPrimary),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = HabitIcons.resolve(item.habit.icon),
                    contentDescription = null,
                    tint = MemoColors.RedPrimary,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.habit.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Racha: ${item.streak.currentStreak} d · cada ${formatInterval(item.habit.reminderIntervalMinutes)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Editar ${item.habit.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val doneInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = onDone,
                    interactionSource = doneInteraction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MemoColors.RedPrimary,
                        contentColor = MemoColors.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .pressBounce(doneInteraction, reduceMotion)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Hecha")
                }

                val skipInteraction = remember { MutableInteractionSource() }
                OutlinedButton(
                    onClick = onSkip,
                    interactionSource = skipInteraction,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .pressBounce(skipInteraction, reduceMotion)
                ) {
                    Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("No la hago")
                }
            }
        }
    }
}

@Composable
private fun FinishedHabitRow(
    item: TodayHabitItem,
    onUndo: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDone = item.status == HabitDayStatus.DONE
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = if (isDone) Icons.Rounded.Check else Icons.Rounded.Block,
                contentDescription = null,
                tint = if (isDone) MaterialTheme.colorScheme.onSurface else MemoColors.RedPrimary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.habit.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isDone) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    textDecoration = if (isDone) TextDecoration.None else TextDecoration.LineThrough
                )
                Text(
                    text = if (isDone) "Hecha · racha ${item.streak.currentStreak} d" else "Omitida hoy",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onUndo, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Replay,
                    contentDescription = "Deshacer ${item.habit.name}",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

private fun formatInterval(minutes: Int): String =
    if (minutes >= 60 && minutes % 60 == 0) "${minutes / 60} h" else "$minutes min"
