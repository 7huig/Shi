package io.github.huig7.shi.ui.record

import androidx.compose.foundation.layout.*
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.huig7.shi.ui.common.Symbol
import io.github.huig7.shi.util.DateTimeFormat
import kotlinx.coroutines.delay
import kotlin.math.roundToLong

/** 只把相对分钟数交给滑条，避免大时间戳转 Float 丢失精度。 */
internal data class MinuteScale(val left: Long, val right: Long) {
    val span get() = (right - left).toFloat()
    fun minute(offset: Float) = (left + offset.roundToLong()).coerceIn(left, right)

    fun resolve(start: Float, end: Float, a: Long, b: Long): Pair<Long, Long> {
        val from = minute(start)
        val to = minute(end)
        return when {
            from != a -> minOf(from, b - 1) to b
            to != b -> a to maxOf(to, a + 1).coerceAtMost(right)
            else -> a to b
        }
    }

    companion object {
        fun around(start: Long, end: Long, now: Long, current: Boolean): MinuteScale {
            val duration = end - start
            val pad = (duration / 4).coerceAtLeast(if (duration < 15L) 10L else 45L)
            val left = if (duration < 15L) start - pad else Math.floorDiv(start - pad, 15L) * 15L
            val right = if (current) maxOf(now, end) else minOf(now, end + pad).coerceAtLeast(end)
            return MinuteScale(left, right)
        }
    }
}

@Composable
internal fun RecordTimes(
    state: RecordUiState, startAt: Long, endAt: Long, duration: String?,
    startDate: () -> Unit, endDate: () -> Unit, startTime: () -> Unit, endTime: () -> Unit,
    change: (Long, Long) -> Unit, controls: EditorControls, compact: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.surfaceContainerLowest, shape = RoundedCornerShape(26.dp)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = if (compact) 0.dp else 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ClockColumn(Modifier.weight(1f), "开始", startAt, startDate, startTime, compact)
                Symbol("arrow", 19.dp, colors.onSurfaceVariant)
                ClockColumn(Modifier.weight(1f), "结束", endAt, endDate, endTime, compact)
            }
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (LocalDensity.current.fontScale <= 1.2f) {
                    Spacer(Modifier.weight(1f))
                    Spacer(Modifier.width(31.dp))
                }
                Text(duration.orEmpty(), Modifier.weight(1f), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelLarge, color = colors.primary)
            }
            if (endAt >= startAt) {
                val a = startAt / 60000
                val b = endAt / 60000
                var minute by remember { mutableLongStateOf(System.currentTimeMillis() / 60000) }
                LaunchedEffect(Unit) {
                    while (true) {
                        delay(60000 - System.currentTimeMillis() % 60000)
                        minute = System.currentTimeMillis() / 60000
                    }
                }
                val current = !state.isEditing && !state.isGapFill
                var bounds by remember { mutableStateOf(MinuteScale.around(a, b, minute, current)) }
                val range = when {
                    a < bounds.left || b > bounds.right || b < bounds.left || a >= bounds.right ->
                        MinuteScale.around(a, b, minute, current)
                    current && minute != bounds.right -> bounds.copy(right = maxOf(minute, b))
                    else -> bounds
                }
                SideEffect { bounds = range }
                RangeSlider(
                    modifier = Modifier.onGloballyPositioned { controls.slider = it.boundsInRoot() }.semantics { contentDescription = "调整起止时间" },
                    value = (a - range.left).toFloat()..(b - range.left).toFloat(),
                    valueRange = 0f..range.span,
                    enabled = !state.isSaving,
                    onValueChange = { drag ->
                        val (from, to) = range.resolve(drag.start, drag.endInclusive, a, b)
                        if (from != a || to != b) change(from * 60000, to * 60000)
                    },
                    onValueChangeFinished = {
                        if (a == range.left) bounds = range.copy(left = a - 60)
                    },
                )
                Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    val cross = DateTimeFormat.toLocalDateTime(range.left * 60000).toLocalDate() !=
                        DateTimeFormat.toLocalDateTime(range.right * 60000).toLocalDate()
                    fun label(value: Long): String {
                        val time = DateTimeFormat.toLocalDateTime(value * 60000)
                        return (if (cross) DateTimeFormat.monthDay(time.toLocalDate()) + " " else "") +
                            DateTimeFormat.clock(time.toLocalTime())
                    }
                    Text(label(range.left), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    Text(if (range.right == minute) "现在" else label(range.right),
                        style = MaterialTheme.typography.bodySmall, color = colors.primary)
                }
            }
        }
    }
}

@Composable
private fun ClockColumn(modifier: Modifier, label: String, millis: Long, dateClick: () -> Unit, timeClick: () -> Unit, compact: Boolean) {
    val local = DateTimeFormat.toLocalDateTime(millis)
    val day = local.toLocalDate()
    val today = java.time.LocalDate.now(DateTimeFormat.zone())
    val date = when {
        day == today || day == today.minusDays(1) -> DateTimeFormat.sectionSubtitle(day, today)
        day.year != today.year -> day.toString()
        else -> DateTimeFormat.monthDay(day)
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        TextButton(dateClick, contentPadding = PaddingValues(0.dp)) {
            Text("$label  $date ▾", color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        Surface(timeClick, shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.primaryContainer) {
            BoxWithConstraints(Modifier.fillMaxWidth().heightIn(min = if (compact) 48.dp else 62.dp), contentAlignment = Alignment.Center) {
                val clockSize = with(LocalDensity.current) { (maxWidth / 3.15f).toSp().value.coerceAtMost(36f).sp }
                Text(DateTimeFormat.clock(local.toLocalTime()), style = MaterialTheme.typography.titleLarge,
                    fontSize = clockSize, lineHeight = clockSize * 1.2f, maxLines = 1)
            }
        }
    }
}
