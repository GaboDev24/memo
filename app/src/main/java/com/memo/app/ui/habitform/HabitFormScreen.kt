package com.memo.app.ui.habitform

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.memo.app.domain.WeekdayMask
import com.memo.app.ui.components.HabitIcons
import com.memo.app.ui.theme.MemoColors
import java.time.DayOfWeek

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HabitFormScreen(
    onBack: () -> Unit,
    viewModel: HabitFormViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.saved) {
        if (state.saved) onBack()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(if (state.isEditMode) "Editar racha" else "Nueva racha")
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = state.name,
                onValueChange = viewModel::updateName,
                label = { Text("Nombre de la racha") },
                placeholder = { Text("Ej. Duolingo, Piernas, Leer") },
                isError = state.nameError != null,
                supportingText = state.nameError?.let { { Text(it) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Selector de icono
            Text("Icono", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                HabitIcons.options.forEach { opt ->
                    val selected = opt.key == state.icon
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.updateIcon(opt.key) },
                        label = { Text(opt.label) },
                        leadingIcon = {
                            Icon(opt.icon, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MemoColors.RedPrimary,
                            selectedLabelColor = MemoColors.White,
                            selectedLeadingIconColor = MemoColors.White
                        )
                    )
                }
            }

            // Días en que aplica
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Todos los días", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("Racha diaria sin saltear", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = state.everyDay,
                            onCheckedChange = viewModel::setEveryDay,
                            colors = SwitchDefaults.colors(checkedTrackColor = MemoColors.RedPrimary)
                        )
                    }

                    if (!state.everyDay) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilterChip(
                                selected = !state.useEveryNDays,
                                onClick = { viewModel.setUseEveryNDays(false) },
                                label = { Text("Días de la semana") }
                            )
                            FilterChip(
                                selected = state.useEveryNDays,
                                onClick = { viewModel.setUseEveryNDays(true) },
                                label = { Text("Cada N días") }
                            )
                        }

                        if (!state.useEveryNDays) {
                            val dayLabels = listOf(
                                DayOfWeek.MONDAY to "L",
                                DayOfWeek.TUESDAY to "M",
                                DayOfWeek.WEDNESDAY to "X",
                                DayOfWeek.THURSDAY to "J",
                                DayOfWeek.FRIDAY to "V",
                                DayOfWeek.SATURDAY to "S",
                                DayOfWeek.SUNDAY to "D"
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                dayLabels.forEach { (day, label) ->
                                    val selected = WeekdayMask.contains(state.weekdaysMask, day)
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            viewModel.setWeekdaysMask(WeekdayMask.toggle(state.weekdaysMask, day))
                                        },
                                        label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MemoColors.RedPrimary,
                                            selectedLabelColor = MemoColors.White
                                        )
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { viewModel.setWeekdaysMask(WeekdayMask.MON_TO_FRI) }) {
                                    Text("Lunes a viernes")
                                }
                                OutlinedButton(onClick = { viewModel.setWeekdaysMask(WeekdayMask.WEEKENDS) }) {
                                    Text("Fines de semana")
                                }
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(onClick = { viewModel.setEveryNDays(state.everyNDays - 1) }) {
                                    Text("-")
                                }
                                Text(
                                    text = "Cada ${state.everyNDays} días",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                OutlinedButton(onClick = { viewModel.setEveryNDays(state.everyNDays + 1) }) {
                                    Text("+")
                                }
                            }
                        }
                    }
                }
            }

            // Recordatorios y franja horaria
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Recordatorios", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)

                    val intervals = if (state.debugShortIntervals) {
                        listOf(1 to "1 min", 2 to "2 min", 5 to "5 min", 120 to "2 h")
                    } else {
                        listOf(60 to "1 h", 120 to "2 h", 180 to "3 h", 240 to "4 h", 360 to "6 h")
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        intervals.forEach { (mins, label) ->
                            FilterChip(
                                selected = state.reminderIntervalMinutes == mins,
                                onClick = { viewModel.setIntervalMinutes(mins) },
                                label = { Text("Cada $label") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MemoColors.RedPrimary,
                                    selectedLabelColor = MemoColors.White
                                )
                            )
                        }
                    }

                    TimeStepperRow(
                        label = "Primer aviso",
                        minutes = state.firstReminderMinutes,
                        onChange = viewModel::setFirstReminder
                    )
                    TimeStepperRow(
                        label = "Inicio franja",
                        minutes = state.windowStartMinutes,
                        onChange = viewModel::setWindowStart
                    )
                    TimeStepperRow(
                        label = "Fin franja",
                        minutes = state.windowEndMinutes,
                        onChange = viewModel::setWindowEnd
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Avisos de esta racha", color = MaterialTheme.colorScheme.onSurface)
                        Switch(
                            checked = state.notificationsEnabled,
                            onCheckedChange = viewModel::setNotificationsEnabled,
                            colors = SwitchDefaults.colors(checkedTrackColor = MemoColors.RedPrimary)
                        )
                    }
                }
            }

            if (state.isEditMode) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = viewModel::togglePaused,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(if (state.paused) "Reanudar" else "Pausar")
                    }
                    OutlinedButton(
                        onClick = viewModel::archive,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MemoColors.RedPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Archivar")
                    }
                }
            }

            Button(
                onClick = viewModel::save,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MemoColors.RedPrimary,
                    contentColor = MemoColors.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
            ) {
                Text(if (state.isEditMode) "Guardar cambios" else "Crear racha")
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun TimeStepperRow(
    label: String,
    minutes: Int,
    onChange: (Int) -> Unit
) {
    val h = (minutes / 60).coerceIn(0, 23)
    val m = (minutes % 60).coerceIn(0, 59)
    val formatted = "%02d:%02d".format(h, m)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { onChange((minutes - 30).coerceAtLeast(0)) }) {
                Text("-30m")
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(formatted, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(onClick = { onChange((minutes + 30).coerceAtMost(23 * 60 + 30)) }) {
                Text("+30m")
            }
        }
    }
}
