package com.memo.app.ui.notes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.memo.app.data.local.NoteEntity
import com.memo.app.ui.theme.MemoColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotesScreen(
    viewModel: NotesViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showDialog by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingNote = null
                    showDialog = true
                },
                containerColor = MemoColors.RedPrimary,
                contentColor = MemoColors.White
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Nueva nota")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Notas de recordatorio",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (state.overdueNotes.isNotEmpty()) {
                item {
                    Text("Vencidas", style = MaterialTheme.typography.titleMedium, color = MemoColors.RedPrimary)
                }
                items(state.overdueNotes, key = { it.id }) { note ->
                    NoteRow(
                        note = note,
                        isOverdue = true,
                        onDone = { viewModel.markDone(note.id) },
                        onEdit = {
                            editingNote = note
                            showDialog = true
                        },
                        onDelete = { viewModel.deleteNote(note.id) }
                    )
                }
            }

            if (state.activeNotes.isNotEmpty()) {
                item {
                    Text("Activas", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                }
                items(state.activeNotes, key = { it.id }) { note ->
                    NoteRow(
                        note = note,
                        isOverdue = false,
                        onDone = { viewModel.markDone(note.id) },
                        onEdit = {
                            editingNote = note
                            showDialog = true
                        },
                        onDelete = { viewModel.deleteNote(note.id) }
                    )
                }
            }

            if (state.completedNotes.isNotEmpty()) {
                item {
                    Text("Completadas", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                items(state.completedNotes, key = { it.id }) { note ->
                    NoteRow(
                        note = note,
                        isOverdue = false,
                        onDone = null,
                        onEdit = null,
                        onDelete = { viewModel.deleteNote(note.id) }
                    )
                }
            }

            if (state.activeNotes.isEmpty() && state.overdueNotes.isEmpty() && state.completedNotes.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No tenés notas. Tocá + para que te avise en unos minutos u horas.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (showDialog) {
        var text by remember(editingNote) { mutableStateOf(editingNote?.text ?: "") }
        var delayMinutes by remember(editingNote) { mutableIntStateOf(60) }
        val presets = listOf(15 to "15 min", 30 to "30 min", 60 to "1 h", 120 to "2 h", 240 to "4 h")

        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = { Text(if (editingNote == null) "Nueva nota" else "Editar nota") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("¿Qué te tengo que recordar?") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Avisame dentro de:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        presets.forEach { (mins, label) ->
                            FilterChip(
                                selected = delayMinutes == mins,
                                onClick = { delayMinutes = mins },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MemoColors.RedPrimary,
                                    selectedLabelColor = MemoColors.White
                                )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveNote(editingNote?.id ?: 0L, text, delayMinutes)
                        showDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MemoColors.RedPrimary)
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun NoteRow(
    note: NoteEntity,
    isOverdue: Boolean,
    onDone: (() -> Unit)?,
    onEdit: (() -> Unit)?,
    onDelete: () -> Unit
) {
    val formatter = remember { SimpleDateFormat("dd/MM HH:mm", Locale("es", "AR")) }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (isOverdue) MemoColors.RedPrimary else MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(note.text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    text = "Aviso: ${formatter.format(Date(note.remindAt))}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isOverdue) MemoColors.RedPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (onDone != null) {
                IconButton(onClick = onDone, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Check, contentDescription = "Listo", tint = MaterialTheme.colorScheme.onSurface)
                }
            }
            if (onEdit != null) {
                IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Editar", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Delete, contentDescription = "Borrar", tint = MemoColors.RedPrimary)
            }
        }
    }
}
