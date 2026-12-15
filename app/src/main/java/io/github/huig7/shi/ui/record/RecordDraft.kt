package io.github.huig7.shi.ui.record

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import io.github.huig7.shi.data.repository.TimeLogRepository
import io.github.huig7.shi.ui.home.EditorTarget
import io.github.huig7.shi.util.DateTimeFormat
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class RecordDraft(
    private val handle: SavedStateHandle,
    private val repository: TimeLogRepository,
    private val viewModelScope: kotlinx.coroutines.CoroutineScope,
    private val _uiState: MutableStateFlow<RecordUiState>,
) {
    private val uiState = _uiState.asStateFlow()
    var draft = handle.get<android.os.Bundle>("record")
        private set
    val resumedTarget: EditorTarget? get() = draft?.let {
        if (it.containsKey("id")) EditorTarget.Edit(it.getLong("id")) else EditorTarget.New()
    }

    fun restoreDraft(estimate: ActivityEstimate? = null) {
        val saved = draft ?: return
        draft = null
        _uiState.update {
            it.copy(estimate = estimate?.takeIf { e -> e.startAt == saved.getLong("estimate") },
                isGapFill = saved.getBoolean("gap"), note = saved.getString("note").orEmpty(),
                startDate = LocalDate.parse(saved.getString("sd")), endDate = LocalDate.parse(saved.getString("ed")),
                startTime = LocalTime.parse(saved.getString("st")), endTime = LocalTime.parse(saved.getString("et")),
                selectedCategoryId = saved.getLong("category").takeIf { id -> id > 0 && (it.tree.roots.isEmpty() || it.tree.find(id) != null) } ?: it.selectedCategoryId,
                timeDirty = saved.getBoolean("time"), isDirty = true, isReady = true, isLoading = false)
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun watchDraft() {
        viewModelScope.launch {
            uiState.collect { state ->
                if (state.isDirty && state.isReady && !state.saved) {
                    handle["record"] = android.os.Bundle().apply {
                        state.eventId?.let { putLong("id", it) }
                        state.estimate?.let { putLong("estimate", it.startAt) }
                        putBoolean("gap", state.isGapFill)
                        putString("note", state.note)
                        putString("sd", state.startDate.toString())
                        putString("ed", state.endDate.toString())
                        putString("st", state.startTime.toString())
                        putString("et", state.endTime.toString())
                        putLong("category", state.selectedCategoryId ?: 0)
                        putBoolean("time", state.timeDirty)
                    }
                }
            }
        }
        viewModelScope.launch {
            uiState.map { state ->
                if (!state.isReady || (state.isEditing && !state.timeDirty)) null
                else Triple(DateTimeFormat.toEpochMillis(state.startDate, state.startTime),
                    DateTimeFormat.toEpochMillis(state.endDate, state.endTime), state.eventId ?: -1L)
            }.distinctUntilChanged().collectLatest { range ->
                val count = if (range == null || range.first >= range.second) 0 else {
                    kotlinx.coroutines.delay(120)
                    runCatching { repository.getOverlappingEvents(range.first, range.second, range.third).size }.getOrDefault(0)
                }
                _uiState.update { it.copy(conflicts = count) }
            }
        }
    }

    fun clear() {
        draft = null
        handle.remove<android.os.Bundle>("record")
    }
}
