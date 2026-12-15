package io.github.huig7.shi.ui.home

import io.github.huig7.shi.domain.model.SharedBoundary
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.huig7.shi.ui.common.DatePickerSheet
import io.github.huig7.shi.util.DateTimeFormat
import java.time.LocalDate
import kotlinx.coroutines.launch

/**
 * 时间轴页：外壳（MainActivity）统一提供页签、搜索、分类菜单与右下角「+」按钮，
 * 这样时间轴与统计页可以放在同一个 HorizontalPager 里左右滑动切换。
 */
@Composable
fun TimelinePage(
    state: HomeUiState,
    visible: Boolean,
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
                    canLoadMore = state.canLoadMore,
                    onOlder = onOlder,
                    jump = state.jump,
                    onGoTo = onGoTo,
                    onArrived = onArrived,
                    onEventClick = onEventClick,
                    onEventLongClick = onEventLongClick,
                    onFillGap = onFillGap,
                    onMoveBoundary = onMoveBoundary,
                    snackbarHostState = snackbarHostState,
                )
            }
        }
    }
}

/**
 * 时间轴页右下角的悬浮加号：主题主色圆圈 + 对应前景色「+」，点击新建记录。
 */
@Composable
fun TimelineFabOverlay(
    onNewRecord: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomEnd,
    ) {
        Box(
            modifier = Modifier
                .padding(end = 24.dp, bottom = 24.dp)
                .navigationBarsPadding()
                .size(62.dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .clickable(
                    role = Role.Button,
                    onClickLabel = "新建记录",
                    onClick = onNewRecord,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "新建记录",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(30.dp),
            )
        }
    }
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
    canLoadMore: Boolean,
    onOlder: () -> Unit,
    onGoTo: (LocalDate) -> Unit,
    jump: Pair<LocalDate, Long>?,
    onArrived: () -> Unit,
    days: List<HomeDay>,
    onEventClick: (Long) -> Unit,
    onEventLongClick: (Long) -> Unit,
    onFillGap: (Long, Long) -> Unit,
    onMoveBoundary: (SharedBoundary, Long) -> Unit,
    snackbarHostState: SnackbarHostState,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var pickerDate by remember { mutableStateOf<LocalDate?>(null) }
    val offset = if (canLoadMore) 1 else 0
    val itemCount = offset + days.size + days.sumOf { it.segments.size } + days.count { it.isToday }
    val latest = days.lastOrNull()?.segments?.lastOrNull { !it.isUnrecorded }?.endAt ?: 0L
    var last by rememberSaveable { mutableStateOf<Long?>(null) }
    var following by rememberSaveable { mutableStateOf(true) }
    val nearBottom by remember { derivedStateOf { !listState.canScrollForward } }
    LaunchedEffect(latest, jump) {
        if (jump != null) {
            val index = indexOfDay(days, jump.first)
            if (index != null) listState.scrollToItem(index + offset)
            else if (jump.first == LocalDate.now() && itemCount > 0) listState.scrollToItem(itemCount - 1)
            else scope.launch { snackbarHostState.showSnackbar("这天没有记录") }
            onArrived()
        } else if (itemCount > 0 && (last == null || (following && latest > (last ?: 0L)))) {
            listState.scrollToItem(itemCount - 1)
        }
        last = latest
    }
    LaunchedEffect(listState.isScrollInProgress, nearBottom) {
        if (listState.isScrollInProgress || nearBottom) following = nearBottom
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        // 底部留 96dp 给右下角的悬浮「+」，避免遮住最后一条记录。
        contentPadding = PaddingValues(top = 10.dp, bottom = 96.dp),
    ) {
        if (canLoadMore) item(key = "previous") {
            TextButton(onClick = onOlder, modifier = Modifier.fillMaxWidth()) { Text("加载更早 30 天") }
        }
        days.forEachIndexed { dayIndex, day ->
            stickyHeader(key = "day-${day.date}") {
                Surface(color = MaterialTheme.colorScheme.background) {
                    DayHeader(day = day, onDateClick = { pickerDate = day.date })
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

    if (!nearBottom && days.isNotEmpty()) {
        OutlinedButton(onClick = {
            scope.launch {
                val today = indexOfDay(days, LocalDate.now())
                val lastToday = if (today == null) itemCount - 1 else
                    offset + today + 1 + (days.firstOrNull { it.isToday }?.segments?.size ?: 0)
                listState.scrollToItem(lastToday.coerceAtMost(itemCount - 1))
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
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "切换日期", onClick = onDateClick)
            .padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = day.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = day.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        Spacer(Modifier.height(5.dp))
        DayOverviewBar(day = day, modifier = Modifier.fillMaxWidth().height(4.dp))
    }
}

/** 一天 24 小时的记录密度：有记录的弧段用分类色，没有记录的时间保持轨道色。 */
@Composable
private fun DayOverviewBar(day: HomeDay, modifier: Modifier) {
    val zone = DateTimeFormat.zone()
    val dayStart = day.date.atStartOfDay(zone).toInstant().toEpochMilli()
    val dayEnd = day.date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val span = (dayEnd - dayStart).coerceAtLeast(1L)
    val track = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    Canvas(
        modifier = modifier.clip(RoundedCornerShape(2.dp)),
    ) {
        drawRect(color = track, size = size)
        day.segments.forEach { segment ->
            if (segment.isUnrecorded) return@forEach
            val start = segment.startAt.coerceIn(dayStart, dayEnd)
            val end = segment.endAt.coerceIn(dayStart, dayEnd)
            if (end <= start) return@forEach
            val left = ((start - dayStart).toFloat() / span.toFloat()) * size.width
            val width = ((end - start).toFloat() / span.toFloat()) * size.width
            drawRect(
                color = Color(segment.events.first().categoryColor),
                topLeft = Offset(left, 0f),
                size = Size(width.coerceAtLeast(1f), size.height),
            )
        }
    }
}

@Composable
private fun NowMarker() {
    val gutter = (48f * LocalDensity.current.fontScale).coerceIn(48f, 96f).dp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.width(gutter), contentAlignment = Alignment.CenterEnd) {
            Text(
                text = "现在",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(end = 2.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant),
        )
    }
}
