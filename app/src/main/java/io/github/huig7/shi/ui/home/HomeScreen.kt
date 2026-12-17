package io.github.huig7.shi.ui.home

import io.github.huig7.shi.domain.model.SharedBoundary
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.huig7.shi.ui.common.DatePickerSheet
import io.github.huig7.shi.util.DateTimeFormat
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.launch

/**
 * 时间轴页：外壳（MainActivity）统一提供页签、搜索、更多菜单与右下角「+」按钮，
 * 这样时间轴与统计页可以放在同一个 HorizontalPager 里左右滑动切换。
 */
@Composable
fun TimelinePage(
    state: HomeUiState,
    visible: Boolean,
    onDateVisible: (LocalDate) -> Unit,
    onOlder: () -> Unit,
    onGoTo: (LocalDate) -> Unit,
    onArrived: () -> Unit,
    onEventClick: (Long) -> Unit,
    onEventLongClick: (Long) -> Unit,
    onFillGap: (Long, Long) -> Unit,
    onMoveBoundary: (SharedBoundary, Long) -> Unit,
    onNewRecord: () -> Unit,
    onPlanRecord: (Long) -> Unit,
    snackbarHostState: SnackbarHostState,
) {
    var deleteId by remember { mutableStateOf<Long?>(null) }
    val scope = rememberCoroutineScope()
    var emptyDateMessage by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    deleteId?.let { id ->
        val target = state.events.firstOrNull { it.event.id == id }
        if (target != null) io.github.huig7.shi.ui.record.DeleteRecordDialog(
            description = target.categoryPath + " · " + DateTimeFormat.rangeText(target.event.startAt, target.event.endAt),
            onDelete = {
                deleteId = null
                onEventLongClick(id)
            },
            onDismiss = { deleteId = null },
        )
    }
    LaunchedEffect(state.days.isEmpty()) {
        if (state.days.isEmpty()) onDateVisible(LocalDate.now(DateTimeFormat.zone()))
    }
    Column(modifier = Modifier.fillMaxSize()) {
        if (visible) DailyLimitNotice(state.planPrompts)
        PlanPromptStrip(
            prompts = state.planPrompts,
            onRecord = onPlanRecord,
        )
        Box(modifier = Modifier.weight(1f)) {
            when {
                state.isLoading -> Unit
                state.days.isEmpty() && !state.canLoadMore && state.jump == null -> EmptyTimeline(onNewRecord = onNewRecord)
                else -> TimelineList(
                    days = state.days,
                    onDateVisible = onDateVisible,
                    canLoadMore = state.canLoadMore,
                    onOlder = onOlder,
                    jump = state.jump,
                    onGoTo = onGoTo,
                    onArrived = { emptyDate ->
                        emptyDateMessage?.cancel()
                        onArrived()
                        if (emptyDate != null && emptyDate < LocalDate.now()) {
                            emptyDateMessage = scope.launch {
                                val result = snackbarHostState.showSnackbar(
                                    "${DateTimeFormat.monthDay(emptyDate)}没有记录",
                                    actionLabel = "补记这一天",
                                    duration = SnackbarDuration.Long,
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    val (start, end) = historicalGap(emptyDate, LocalTime.now())
                                    onFillGap(start, end)
                                }
                            }
                        }
                    },
                    onEventClick = onEventClick,
                    onEventLongClick = { deleteId = it },
                    onFillGap = onFillGap,
                    onMoveBoundary = onMoveBoundary,
                )
            }
        }
    }
}

// 以当前时刻往前半小时作为可调整的初值，凌晨补记时两端都留在选中的日期。
internal fun historicalGap(date: LocalDate, now: LocalTime): Pair<Long, Long> {
    val zone = DateTimeFormat.zone()
    val first = date.atStartOfDay(zone)
    val end = date.atTime(now.withSecond(0).withNano(0)).atZone(zone).coerceAtLeast(first.plusMinutes(30))
    return end.minusMinutes(30).toInstant().toEpochMilli() to end.toInstant().toEpochMilli()
}

@Composable
private fun EmptyTimeline(onNewRecord: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "今天还没有记录",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onNewRecord,
            shape = RoundedCornerShape(22.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier.height(48.dp),
        ) {
            Text("记录第一段时间", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.TimelineList(
    onDateVisible: (LocalDate) -> Unit,
    canLoadMore: Boolean,
    onOlder: () -> Unit,
    onGoTo: (LocalDate) -> Unit,
    jump: Pair<LocalDate, Long>?,
    onArrived: (LocalDate?) -> Unit,
    days: List<HomeDay>,
    onEventClick: (Long) -> Unit,
    onEventLongClick: (Long) -> Unit,
    onFillGap: (Long, Long) -> Unit,
    onMoveBoundary: (SharedBoundary, Long) -> Unit,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var pickerDate by remember { mutableStateOf<LocalDate?>(null) }
    val offset = if (canLoadMore) 1 else 0
    val itemCount = offset + days.size + days.sumOf { it.segments.size } + days.count { it.isToday }
    val todayIndex = days.indexOfFirst { it.isToday }
    val latest = days.getOrNull(todayIndex)
        ?.segments?.lastOrNull { !it.isUnrecorded }?.endAt ?: 0L
    var last by rememberSaveable { mutableStateOf<Long?>(null) }
    var following by rememberSaveable { mutableStateOf(true) }
    var pickedDay by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    val nearBottom by remember { derivedStateOf { !listState.canScrollForward } }
    val dayIndices = remember(days, offset) {
        var index = offset
        days.map { day ->
            val header = index
            index += 1 + day.segments.size + if (day.isToday) 1 else 0
            header to day.date
        }
    }
    val todayEnd = if (todayIndex < 0) itemCount - 1 else
        dayIndices[todayIndex].first + 1 + days[todayIndex].segments.size
    LaunchedEffect(dayIndices, listState) {
        androidx.compose.runtime.snapshotFlow {
            pickedDay?.takeIf { date -> days.any { it.date == date } } ?: if (nearBottom) days.lastOrNull()?.date
            else dayIndices.lastOrNull { it.first <= listState.firstVisibleItemIndex }?.second
        }.collect { if (it != null) onDateVisible(it) }
    }
    val todayDate = days.getOrNull(todayIndex)?.date
    var lastToday by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    LaunchedEffect(latest, jump, todayDate) {
        if (jump != null) {
            val index = indexOfDay(days, jump.first)
            if (jump.first == LocalDate.now() && itemCount > 0) {
                pickedDay = null
                listState.scrollToItem(todayEnd)
            } else if (index != null) {
                listState.scrollToItem(index + offset)
                // 两天的内容同时容得下时，仍以用户刚刚选择的那天为标题。
                pickedDay = jump.first
            }
            onArrived(jump.first.takeIf { index == null })
        } else if (itemCount > 0 && (last == null || (following && (todayDate != lastToday || latest > (last ?: 0L))))) {
            pickedDay = null
            listState.scrollToItem(todayEnd)
        }
        last = latest
        lastToday = todayDate
    }
    LaunchedEffect(listState.isScrollInProgress, nearBottom) {
        if (listState.isScrollInProgress) pickedDay = null
        if (listState.isScrollInProgress || nearBottom) following = nearBottom
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(top = 10.dp, bottom = 20.dp),
    ) {
        if (canLoadMore) item(key = "previous") {
            TextButton(onClick = onOlder, modifier = Modifier.fillMaxWidth()) { Text("加载更早 30 天") }
        }
        days.forEachIndexed { dayIndex, day ->
            item(key = "day-${day.date}") {
                Surface(color = MaterialTheme.colorScheme.background) {
                    if (!day.isToday || dayIndex > 0) DayHeader(day = day, onDateClick = { pickerDate = day.date })
                }
            }
            itemsIndexed(
                items = day.segments,
                key = { _, segment ->
                    "seg-${day.date}-${segment.startAt}-" +
                        segment.events.joinToString(",") { it.event.id.toString() }
                },
            ) { index, segment ->
                val zone = DateTimeFormat.zone()
                // 恰好在午夜交接时，手柄放在次日第一行的 00:00 处。
                fun boundaryAt(i: Int) = SharedBoundary.between(
                    if (i == 0) days.getOrNull(dayIndex - 1)?.segments?.lastOrNull()
                    else day.segments.getOrNull(i - 1),
                    day.segments.getOrNull(i), zone,
                )
                TimelineSegmentRow(
                    above = boundaryAt(index),
                    below = boundaryAt(index + 1),
                    onMoveBoundary = onMoveBoundary,
                    segment = segment,
                    onEventClick = onEventClick,
                    onEventLongClick = onEventLongClick,
                    onFillGap = { onFillGap(segment.startAt, segment.endAt) },
                    centerTimeLabel = index > 0,
                )
            }
            if (day.isToday) {
                item(key = "now-${day.date}") {
                    NowMarker()
                }
            }
        }
    }

    if ((!nearBottom || pickedDay != null) && days.isNotEmpty()) {
        OutlinedButton(onClick = {
            scope.launch {
                pickedDay = null
                listState.scrollToItem(todayEnd)
            }
        },
            colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.align(Alignment.BottomStart).padding(20.dp)) { Text("回到今天") }
    }
    pickerDate?.let { initialDate ->
        DatePickerSheet(
            initialDate = initialDate,
            onDismiss = { pickerDate = null },
            onConfirm = { date ->
                pickerDate = null
                onGoTo(date)
            },
        )
    }
}

/** 某一天在 LazyColumn 里的 header 下标；不存在时返回 null。 */
private fun indexOfDay(days: List<HomeDay>, date: LocalDate): Int? {
    var index = 0
    for (day in days) {
        if (day.date == date) return index
        index += 1 + day.segments.size + if (day.isToday) 1 else 0
    }
    return null
}

@Composable
private fun DayHeader(day: HomeDay, onDateClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClickLabel = "切换日期", onClick = onDateClick)
        .padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.material3.HorizontalDivider(Modifier.weight(1f))
        Text(day.subtitle + "  " + DateTimeFormat.monthDay(day.date),
            Modifier.padding(horizontal = 14.dp), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        androidx.compose.material3.HorizontalDivider(Modifier.weight(1f))
    }
}

@Composable
private fun NowMarker() {
    var now by remember { androidx.compose.runtime.mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            kotlinx.coroutines.delay(60000L - now % 60000L)
        }
    }
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(DateTimeFormat.time(now), Modifier.padding(end = 14.dp),
            color = colors.primary, style = MaterialTheme.typography.labelLarge)
        Box(Modifier.size(9.dp).background(colors.tertiary, CircleShape))
        androidx.compose.material3.HorizontalDivider(Modifier.weight(1f), color = colors.primaryContainer)
        Text("现在", Modifier.padding(start = 10.dp), color = colors.primary,
            style = MaterialTheme.typography.labelMedium)
    }
}
