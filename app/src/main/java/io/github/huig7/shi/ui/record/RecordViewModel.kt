package io.github.huig7.shi.ui.record

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.huig7.shi.data.repository.SaveEventResult
import io.github.huig7.shi.data.repository.TimeLogRepository
import io.github.huig7.shi.data.repository.UndoSave
import io.github.huig7.shi.domain.OverlapPlan
import io.github.huig7.shi.domain.model.Event
import io.github.huig7.shi.domain.usecase.SaveEventUseCase
import io.github.huig7.shi.ui.home.EditorTarget
import io.github.huig7.shi.util.DateTimeFormat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RecordViewModel(
    private val repository: TimeLogRepository,
    prefs: android.content.SharedPreferences,
    handle: SavedStateHandle,
) : ViewModel() {
    private val estimates = EstimateBook(prefs)
    val pendingEstimate = estimates.pending
    fun cancelEstimate(estimate: ActivityEstimate) = estimates.clear(estimate)

    fun beginEstimate(minutes: Int) {
        val state = uiState.value
        if (state.isEditing || !state.isReady || state.isSaving || state.isGapFill) return
        estimates.begin(state.selectedCategoryId ?: return, minutes, state.note)
    }

    private val _uiState = MutableStateFlow(RecordUiState())
    val uiState: StateFlow<RecordUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var saveJob: Job? = null
    private var activeTarget: EditorTarget? = null
    private var sessionCounter = 0L
    private val saveEvent = SaveEventUseCase(repository)
    private var savingEstimate: ActivityEstimate? = null
    private var pendingSave: SaveEventUseCase.Request? = null

    fun restoreEstimate(estimate: ActivityEstimate) = estimates.restore(estimate)
    fun ledgerReplaced() { pendingEstimate.value?.let(estimates::clear) }

    private val undoResults = Channel<Pair<UndoSave, ActivityEstimate?>>(Channel.BUFFERED)
    val saves = undoResults.receiveAsFlow()
    private var original: Event? = null
    private val drafts = RecordDraft(handle, repository, viewModelScope, _uiState)
    val resumedTarget get() = drafts.resumedTarget

    init {
        drafts.watchDraft()
        viewModelScope.launch {
            combine(repository.categoryTree, uiState.map { it.eventId }.distinctUntilChanged()) { all, id ->
                if (id == null) all.active() else all
            }.collect { tree ->
                _uiState.update { state ->
                    state.copy(tree = tree, selectedCategoryId = state.selectedCategoryId?.takeIf { tree.find(it) != null })
                }
            }
        }
    }

    fun start(target: EditorTarget) {
        // 同一会话在旋转等配置变更后仍然保留，不能重复初始化草稿。
        if (activeTarget == target) return
        loadJob?.cancel()
        saveJob?.cancel()
        pendingSave = null
        original = null
        activeTarget = target
        val session = ++sessionCounter
        _uiState.update { current ->
            RecordUiState(
                tree = current.tree,
                isLoading = true,
            )
        }
        when (target) {
            is EditorTarget.New -> if (drafts.draft != null) drafts.restoreDraft(pendingEstimate.value) else startNew(target, session)
            is EditorTarget.Edit -> startEdit(target.eventId, session)
        }
    }

    private fun startNew(prefill: EditorTarget.New, session: Long) {
        val estimate = pendingEstimate.value
        if (estimate != null && !prefill.isGapFill && prefill.startAt == null &&
            (prefill.categoryId == null || prefill.categoryId == estimate.categoryId)) {
            val start = DateTimeFormat.toLocalDateTime(estimate.startAt)
            val end = LocalDateTime.now(DateTimeFormat.zone()).withSecond(0).withNano(0)
            updateSession(session) {
                it.copy(estimate = estimate, selectedCategoryId = estimate.categoryId, note = estimate.note,
                    startDate = start.toLocalDate(), startTime = start.toLocalTime(),
                    endDate = end.toLocalDate(), endTime = end.toLocalTime(),
                    isLoading = false, isReady = true)
            }
            return
        }
        if (prefill.startAt != null && prefill.endAt != null && prefill.endAt > prefill.startAt) {
            val startLocal = DateTimeFormat.toLocalDateTime(prefill.startAt)
            val endLocal = DateTimeFormat.toLocalDateTime(prefill.endAt)
            updateSession(session) {
                it.copy(
                    isEditing = false,
                    eventId = null,
                    note = "",
                    startDate = startLocal.toLocalDate(),
                    startTime = startLocal.toLocalTime().withSecond(0).withNano(0),
                    endDate = endLocal.toLocalDate(),
                    endTime = endLocal.toLocalTime().withSecond(0).withNano(0),
                    selectedCategoryId = prefill.categoryId ?: it.selectedCategoryId,
                    isGapFill = prefill.isGapFill,
                    isLoading = false,
                    isReady = true,
                )
            }
            return
        }
        startNewNow(session, prefill.categoryId)
    }

    fun separateRecord() {
        val state = uiState.value
        if (state.estimate == null || state.isSaving || state.isDirty) return
        _uiState.value = RecordUiState(tree = state.tree, isLoading = true)
        startNewNow(++sessionCounter, null)
    }

    private fun startNewNow(session: Long, categoryId: Long?) {
        val now = LocalDateTime.now(DateTimeFormat.zone()).withSecond(0).withNano(0)
        val fallbackStart = now.toLocalDate().atStartOfDay()
        updateSession(session) {
            it.copy(
                isEditing = false,
                eventId = null,
                note = "",
                selectedCategoryId = categoryId,
                startDate = fallbackStart.toLocalDate(),
                startTime = fallbackStart.toLocalTime(),
                endDate = now.toLocalDate(),
                endTime = now.toLocalTime(),
            )
        }
        loadJob = viewModelScope.launch {
            try {
                val nowMillis = DateTimeFormat.toEpochMillis(now.toLocalDate(), now.toLocalTime())
                val lastEnd = repository.latestEventEnd(nowMillis)
                val startLocal = alignedStart(now, lastEnd)
                updateSession(session) { state ->
                    if (state.timeDirty) {
                        state.copy(
                            isLoading = false,
                            isReady = true,
                        )
                    } else {
                        state.copy(
                            startDate = startLocal.toLocalDate(),
                            startTime = startLocal.toLocalTime().withSecond(0).withNano(0),
                            endDate = now.toLocalDate(),
                            endTime = now.toLocalTime(),
                            isLoading = false,
                            isReady = true,
                        )
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // 自动续接失败时保留今日零点。
                updateSession(session) { it.copy(isLoading = false, isReady = true) }
            }
        }
    }

    private fun startEdit(eventId: Long, session: Long) {
        updateSession(session) { it.copy(isEditing = true, eventId = eventId) }
        loadJob = viewModelScope.launch {
            try {
                val event = repository.getEvent(eventId)
                if (event == null) {
                    updateSession(session) {
                        it.copy(
                            isLoading = false,
                            isReady = false,
                            errorMessage = "记录已不存在，请关闭后重试",
                        )
                    }
                    return@launch
                }
                original = event
                val startLocal = DateTimeFormat.toLocalDateTime(event.startAt)
                val endLocal = DateTimeFormat.toLocalDateTime(event.endAt)
                updateSession(session) {
                    it.copy(
                        isEditing = true,
                        eventId = event.id,
                        note = event.note.orEmpty(),
                        startDate = startLocal.toLocalDate(),
                        startTime = startLocal.toLocalTime().withSecond(0).withNano(0),
                        endDate = endLocal.toLocalDate(),
                        endTime = endLocal.toLocalTime().withSecond(0).withNano(0),
                        selectedCategoryId = event.categoryId,
                        isLoading = false,
                        isReady = true,
                    )
                }
                drafts.restoreDraft()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                updateSession(session) {
                    it.copy(
                        isLoading = false,
                        isReady = false,
                        errorMessage = "记录加载失败，请关闭后重试",
                    )
                }
            }
        }
    }

    fun onNoteChange(value: String) {
        _uiState.update { state ->
            if (value == state.note) state else state.copy(
                note = value,
                isDirty = true,
                errorMessage = null,
            )
        }
    }

    fun onCategorySelected(categoryId: Long) {
        _uiState.update { state ->
            if (categoryId == state.selectedCategoryId) state else state.copy(
                selectedCategoryId = categoryId,
                isDirty = true,
                errorMessage = null,
            )
        }
    }

    fun onStartDateSelected(date: LocalDate) = updateStart(date, _uiState.value.startTime)

    fun onStartTimeSelected(time: LocalTime) =
        updateStart(_uiState.value.startDate, time.withSecond(0).withNano(0))

    private fun updateStart(date: LocalDate, time: LocalTime) {
        _uiState.update { state ->
            val endDate = maxOf(date, state.endDate)
            val updated = state.copy(startDate = date, startTime = time, endDate = endDate)
            updated.copy(isDirty = true, timeDirty = true, timeError = false, errorMessage = null)
        }
    }

    fun onEndDateSelected(date: LocalDate) {
        _uiState.update {
            it.copy(
                endDate = date,
                isDirty = true,
                timeDirty = true,
                timeError = false,
                errorMessage = null,
            )
        }
    }

    fun onEndTimeSelected(time: LocalTime) {
        _uiState.update {
            it.copy(
                endTime = time.withSecond(0).withNano(0),
                isDirty = true,
                timeDirty = true,
                timeError = false,
                errorMessage = null,
            )
        }
    }

    fun changeRange(start: Long, end: Long) {
        if (end - start < 60_000) return
        val a = DateTimeFormat.toLocalDateTime(start)
        val b = DateTimeFormat.toLocalDateTime(end)
        _uiState.update {
            it.copy(startDate = a.toLocalDate(), startTime = a.toLocalTime(),
                endDate = b.toLocalDate(), endTime = b.toLocalTime(),
                isDirty = true, timeDirty = true, timeError = false, errorMessage = null)
        }
    }

    fun save() {
        val state = _uiState.value
        if (!state.isReady || state.isSaving || pendingSave != null) return
        val categoryId = state.selectedCategoryId ?: return
        val unchanged = original?.takeIf { !state.timeDirty ||
            (it.startAt == DateTimeFormat.toEpochMillis(state.startDate, state.startTime) &&
                it.endAt == DateTimeFormat.toEpochMillis(state.endDate, state.endTime)) }
        val startAt = unchanged?.startAt ?: DateTimeFormat.toEpochMillis(state.startDate, state.startTime)
        val endAt = unchanged?.endAt ?: DateTimeFormat.toEpochMillis(state.endDate, state.endTime)
        if (endAt <= startAt) {
            _uiState.update { it.copy(timeError = true) }
            return
        }
        val session = sessionCounter
        savingEstimate = state.estimate?.takeIf { it.categoryId == categoryId }
        val pending = SaveEventUseCase.Request(
            session = session,
            id = state.eventId,
            note = state.note,
            startAt = startAt,
            endAt = endAt,
            categoryId = categoryId,
            plan = null,
        )
        _uiState.update { it.copy(isSaving = true, timeError = false, errorMessage = null) }
        saveJob = viewModelScope.launch {
            try {
                val plan = saveEvent.preview(pending, unchanged)
                if (!isCurrent(session)) return@launch
                if (plan != OverlapPlan()) {
                    pendingSave = pending.copy(plan = plan)
                    updateSession(session) {
                        it.copy(isSaving = false, pendingPlan = plan, pendingOverwrite = plan.victims + plan.updates.map { u -> u.event })
                    }
                } else {
                    val result = saveEvent.commit(pending.copy(plan = plan))
                    handleSaveResult(result, session)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                pendingSave = null
                updateSession(session) {
                    it.copy(
                        isSaving = false,
                        pendingPlan = null, pendingOverwrite = emptyList(),
                        errorMessage = "保存失败，请重试",
                    )
                }
            }
        }
    }

    fun confirmOverwrite() {
        val pending = pendingSave ?: return
        if (_uiState.value.isSaving || pending.session != sessionCounter) return
        if (pending.plan == null) return
        _uiState.update { it.copy(isSaving = true, errorMessage = null) }
        saveJob = viewModelScope.launch {
            try {
                val result = saveEvent.commit(pending)
                handleSaveResult(result, pending.session)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // 保留确认上下文，允许直接重试。
                updateSession(pending.session) {
                    it.copy(isSaving = false, errorMessage = "保存失败，请重试")
                }
            }
        }
    }

    private fun handleSaveResult(result: SaveEventResult, session: Long) {
        when (result) {
            is SaveEventResult.Saved -> {
                val completed = savingEstimate
                completed?.let(estimates::clear)
                savingEstimate = null
                result.undo?.let { undoResults.trySend(it to completed) }
                drafts.clear()
                pendingSave = null
                updateSession(session) {
                    it.copy(
                        isSaving = false,
                        saved = true,
                        pendingPlan = null, pendingOverwrite = emptyList(),
                        errorMessage = null,
                    )
                }
            }

            SaveEventResult.EventNotFound -> {
                pendingSave = null
                updateSession(session) {
                    it.copy(
                        isSaving = false,
                        isReady = false,
                        pendingPlan = null, pendingOverwrite = emptyList(),
                        errorMessage = "记录已不存在，请关闭后重试",
                    )
                }
            }

            SaveEventResult.OverlapChanged -> {
                pendingSave = null
                updateSession(session) {
                    it.copy(
                        isSaving = false,
                        pendingPlan = null, pendingOverwrite = emptyList(),
                        errorMessage = "重叠记录已变化，请重新保存",
                    )
                }
            }
        }
    }

    fun dismissOverwrite() {
        pendingSave = null
        _uiState.update {
            it.copy(isSaving = false, pendingPlan = null, pendingOverwrite = emptyList(), errorMessage = null)
        }
    }

    fun reset() {
        drafts.clear()
        activeTarget = null
        sessionCounter++
        loadJob?.cancel()
        saveJob?.cancel()
        pendingSave = null
        _uiState.update { current ->
            RecordUiState(
                tree = current.tree,
            )
        }
    }

    private fun isCurrent(session: Long): Boolean =
        activeTarget != null && session == sessionCounter

    private fun updateSession(session: Long, transform: (RecordUiState) -> RecordUiState) {
        if (!isCurrent(session)) return
        _uiState.update(transform)
    }

    companion object {
        fun factory(repository: TimeLogRepository, prefs: android.content.SharedPreferences): ViewModelProvider.Factory = viewModelFactory {
            initializer { RecordViewModel(repository, prefs, createSavedStateHandle()) }
        }
    }
}

internal fun alignedStart(now: LocalDateTime, lastEnd: Long): LocalDateTime {
    val end = DateTimeFormat.toLocalDateTime(lastEnd)
    return if (lastEnd > 0 && end.toLocalDate() == now.toLocalDate() && end <= now) {
        end.withSecond(0).withNano(0)
    } else now.toLocalDate().atStartOfDay()
}
