package io.github.huig7.shi.ui.home

import io.github.huig7.shi.domain.model.SharedBoundary
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.huig7.shi.data.repository.TimeLogRepository
import io.github.huig7.shi.data.repository.UndoSave
import io.github.huig7.shi.domain.model.TimelineBuilder
import io.github.huig7.shi.domain.model.TimelineDay
import io.github.huig7.shi.domain.model.TimelineEvent
import io.github.huig7.shi.domain.model.TimelineSegment
import io.github.huig7.shi.domain.plan.PlanPrompt
import io.github.huig7.shi.domain.plan.PlanPromptBuilder
import io.github.huig7.shi.util.DateTimeFormat
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 首页一天的展示数据（标题由 UI 语言层负责，时间轴本身在 domain 里）。 */
data class HomeDay(
    val date: LocalDate,
    val title: String,
    val subtitle: String,
    val isToday: Boolean,
    val segments: List<TimelineSegment>,
)

data class HomeUiState(
    val isLoading: Boolean = true,
    val days: List<HomeDay> = emptyList(),
    val events: List<TimelineEvent> = emptyList(),
    val loadedFrom: LocalDate? = null,
    val canLoadMore: Boolean = false,
    val jump: Pair<LocalDate, Long>? = null,
    /** 今天的目标 / 固定时间 / 间隔待办提示；未配置任何计划时为空。 */
    val planPrompts: List<PlanPrompt> = emptyList(),
)

sealed interface EditorTarget {
    /**
     * 新建；startAt / endAt 非空时表示由时间轴空隙点进来，直接预填这段时间。
     */
    data class New(
        val startAt: Long? = null,
        val endAt: Long? = null,
        val categoryId: Long? = null,
        val isGapFill: Boolean = false,
    ) : EditorTarget

    data class Edit(val eventId: Long) : EditorTarget
}

/** 首页一次性的提示 / 撤销事件；由 MainActivity 用 Snackbar 消费。 */
sealed interface HomeUiEvent {
    data class Adjusted(val change: UndoSave) : HomeUiEvent
    data class Deleted(val event: TimelineEvent) : HomeUiEvent
    data class Restored(val event: TimelineEvent) : HomeUiEvent
    data class Message(val text: String) : HomeUiEvent
}

class HomeViewModel(private val repository: TimeLogRepository) : ViewModel() {

    private data class Transient(
        val editor: EditorTarget? = null,
    )

    private val transient = MutableStateFlow(Transient())
    val editor = transient.map { it.editor }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val messages = Channel<HomeUiEvent>(Channel.BUFFERED)
    val uiEvents: Flow<HomeUiEvent> = messages.receiveAsFlow()

    private val from = MutableStateFlow(LocalDate.now().minusDays(29))
    private val jump = MutableStateFlow<Pair<LocalDate, Long>?>(null)
    fun older() { from.update { it.minusDays(30) } }
    fun goTo(date: LocalDate) {
        if (date < from.value) from.value = date
        jump.value = date to System.nanoTime()
    }
    fun arrived() { jump.value = null }

    private val dates = repository.clock.map { DateTimeFormat.toLocalDateTime(it).toLocalDate() to DateTimeFormat.zone() }
        .distinctUntilChanged()
    private data class Window(val from: LocalDate, val today: LocalDate, val zone: ZoneId, val events: List<TimelineEvent>)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val windows = combine(from, dates) { first, date -> first to date }.flatMapLatest { (first, date) ->
        val (today, zone) = date
        repository.range(first.atStartOfDay(zone).toInstant().toEpochMilli(), Long.MAX_VALUE).map {
            Window(first, today, zone, it)
        }
    }
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val prompts = dates.flatMapLatest { (today, zone) ->
        val start = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        repository.categoryPlans.flatMapLatest { plans ->
            if (plans.isEmpty()) flowOf(emptyList()) else combine(
                repository.range(start, end), repository.categoryTree, repository.lastEnds(start), repository.clock,
            ) { events, tree, previous, now ->
                val active = tree.active()
                PlanPromptBuilder.build(plans.filter { active.find(it.categoryId) != null }, tree, events, now, zone, previous)
            }
        }
    }
    private var cachedWindow: Window? = null
    private var cachedDays = emptyList<TimelineDay>()
    private val content = combine(windows, repository.clock, repository.earliest) { window, now, earliest ->
        val (_, today, zone, events) = window
        val timelineDays = if (
            window === cachedWindow &&
            cachedDays.isNotEmpty()
        ) {
            cachedDays.map { day ->
                if (day.date == today) {
                    TimelineBuilder.buildDay(
                        date = today,
                        events = events,
                        today = today,
                        now = now,
                        zone = zone,
                    )
                } else {
                    day
                }
            }
        } else {
            TimelineBuilder.build(
                events = events,
                today = today,
                now = now,
                zone = zone,
            ).filter { it.date >= window.from }.also {
                cachedWindow = window
                cachedDays = it
            }
        }
        val days = timelineDays.map { day ->
            HomeDay(
                date = day.date,
                title = DateTimeFormat.sectionTitle(day.date, today),
                subtitle = DateTimeFormat.sectionSubtitle(day.date, today),
                isToday = day.isToday,
                segments = day.segments,
            )
        }
        HomeUiState(
            isLoading = false,
            days = days,
            events = events,
            loadedFrom = window.from,
            canLoadMore = earliest != null && earliest < window.from.atStartOfDay(zone).toInstant().toEpochMilli(),
        )
    }
    val uiState: StateFlow<HomeUiState> = combine(content, prompts, jump) { page, cards, target ->
        page.copy(planPrompts = cards, jump = target?.takeIf {
            page.loadedFrom?.let { first -> first <= it.first } == true
        })
    }
        // 时间轴构建是全量排序聚合，不放主线程。
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeUiState(),
        )

    fun resume(target: EditorTarget) { transient.update { it.copy(editor = target) } }

    fun moveBoundary(pair: SharedBoundary, time: Long) {
        if (!pair.accepts(time)) return
        viewModelScope.launch {
            try {
                val change = repository.moveBoundary(pair, time)
                messages.send(if (change == null) HomeUiEvent.Message("记录已变化，请重新调整")
                    else HomeUiEvent.Adjusted(change))
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                messages.send(HomeUiEvent.Message("调整失败，请重试"))
            }
        }
    }

    fun openNewRecord() {
        transient.update { it.copy(editor = EditorTarget.New()) }
    }

    fun openFillGap(startAt: Long, endAt: Long) {
        transient.update { it.copy(editor = EditorTarget.New(startAt, endAt, isGapFill = true)) }
    }

    fun openPlanRecord(categoryId: Long) {
        transient.update { it.copy(editor = EditorTarget.New(categoryId = categoryId)) }
    }

    fun openEditRecord(eventId: Long) {
        transient.update { it.copy(editor = EditorTarget.Edit(eventId)) }
    }

    fun closeRecord() {
        transient.update { it.copy(editor = null) }
    }

    /**
     * 长按删除：直接删除并给出可撤销 Snackbar，不再用确认框打断。
     * 删除失败时保持原状并提示。
     */
    fun requestDelete(eventId: Long) {
        val known = uiState.value.events.firstOrNull { it.event.id == eventId }
        viewModelScope.launch {
            try {
                val target = known ?: repository.getEvent(eventId)?.let {
                    TimelineEvent(it, repository.categoryTree.first().pathOf(it.categoryId), 0)
                } ?: return@launch
                repository.deleteEvent(eventId)
                messages.send(HomeUiEvent.Deleted(target))
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                messages.send(HomeUiEvent.Message("删除失败，请重试"))
            }
        }
    }

    /** 撤销刚才的删除；记录按新 id 重新插入，备注、分类与时间保持不变。 */
    fun undoDelete(event: TimelineEvent) {
        viewModelScope.launch {
            try {
                if (repository.restoreEvent(event.event)) {
                    messages.send(HomeUiEvent.Restored(event))
                } else {
                    // 分类在删除记录后也被删掉了，没有「未分类」可以兜底。
                    messages.send(HomeUiEvent.Message("撤销失败：原分类已被删除"))
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                messages.send(HomeUiEvent.Message("撤销失败，记录可能已被修改"))
            }
        }
    }

    /** 编辑页内确认删除后调用；与长按删除共用撤销逻辑。 */
    fun deleteEvent(eventId: Long) {
        requestDelete(eventId)
    }

    companion object {

        fun factory(repository: TimeLogRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { HomeViewModel(repository) }
        }
    }
}
