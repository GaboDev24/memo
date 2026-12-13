package com.memo.app.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.memo.app.data.MemoRepository
import com.memo.app.data.local.NoteEntity
import com.memo.app.data.local.NoteStatus
import com.memo.app.domain.ClockProvider
import com.memo.app.scheduling.AlarmScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NotesUiState(
    val activeNotes: List<NoteEntity> = emptyList(),
    val overdueNotes: List<NoteEntity> = emptyList(),
    val completedNotes: List<NoteEntity> = emptyList()
)

@HiltViewModel
class NotesViewModel @Inject constructor(
    private val repository: MemoRepository,
    private val alarmScheduler: AlarmScheduler,
    private val clock: ClockProvider
) : ViewModel() {

    val uiState: StateFlow<NotesUiState> = repository.observeNotes()
        .map { notes ->
            val now = clock.nowMillis()
            NotesUiState(
                activeNotes = notes.filter { it.status == NoteStatus.ACTIVE && it.remindAt > now },
                overdueNotes = notes.filter { it.status == NoteStatus.ACTIVE && it.remindAt <= now },
                completedNotes = notes.filter { it.status != NoteStatus.ACTIVE }
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = NotesUiState()
        )

    fun saveNote(id: Long, text: String, delayMinutes: Int) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val now = clock.nowMillis()
            val remindAt = now + delayMinutes.coerceAtLeast(1) * 60_000L
            val savedId = repository.saveNote(
                NoteEntity(
                    id = id,
                    text = clean,
                    remindAt = remindAt,
                    status = NoteStatus.ACTIVE,
                    createdAt = now
                )
            )
            alarmScheduler.scheduleNoteAlarm(savedId, remindAt)
        }
    }

    fun markDone(noteId: Long) {
        viewModelScope.launch {
            repository.updateNoteStatus(noteId, NoteStatus.DONE)
            alarmScheduler.cancelNoteAlarm(noteId)
        }
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch {
            alarmScheduler.cancelNoteAlarm(noteId)
            repository.deleteNote(noteId)
        }
    }
}
