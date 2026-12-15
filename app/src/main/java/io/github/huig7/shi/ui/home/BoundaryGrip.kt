package io.github.huig7.shi.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import io.github.huig7.shi.domain.model.SharedBoundary
import io.github.huig7.shi.util.DateTimeFormat
import kotlin.math.roundToInt

@Composable
internal fun BoxScope.BoundaryGrip(
    pair: SharedBoundary,
    top: Boolean,
    onMove: (SharedBoundary, Long) -> Unit,
) {
    val feedback = androidx.compose.ui.platform.LocalHapticFeedback.current
    val step = with(LocalDensity.current) { 6.dp.toPx() }
    var preview by remember(pair.before, pair.after) { mutableStateOf<Long?>(null) }
    val move by rememberUpdatedState(onMove)
    val actions = if (!top) Modifier else Modifier.semantics {
        contentDescription = "长按后上下拖动调整 " + DateTimeFormat.time(pair.at)
        customActions = buildList {
            if (pair.earlier > 0) add(CustomAccessibilityAction("提前一分钟") {
                move(pair, pair.shifted(-1))
                true
            })
            if (pair.later > 0) add(CustomAccessibilityAction("推迟一分钟") {
                move(pair, pair.shifted(1))
                true
            })
        }
    }
    Box(
        Modifier.align(if (top) Alignment.TopEnd else Alignment.BottomEnd)
            .fillMaxWidth().height(if (top) 28.dp else 22.dp)
            .then(actions)
            .pointerInput(pair.before, pair.after, step) {
                var distance = 0f
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        distance = 0f
                        preview = pair.at
                        feedback.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                    },
                    onDragCancel = { preview = null },
                    onDragEnd = {
                        preview?.takeIf { it != pair.at }?.let { move(pair, it) }
                        preview = null
                    },
                ) { change, delta ->
                    change.consume()
                    distance = (distance + delta.y).coerceIn(-pair.earlier * step, pair.later * step)
                    preview = pair.shifted((distance / step).roundToInt().toLong())
                }
            },
    ) {
        if (top) {
            Column(
                Modifier.align(Alignment.BottomEnd).padding(end = 11.dp, bottom = 5.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                repeat(2) {
                    Spacer(Modifier.size(15.dp, 1.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)))
                }
            }
        }
        preview?.let { time ->
            val offsetY = ((time - pair.at) / 60_000L * step).roundToInt()
            Popup(
                alignment = if (top) Alignment.TopStart else Alignment.BottomStart,
                offset = IntOffset((step * 10).roundToInt(), offsetY),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                ) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                        val date = DateTimeFormat.toLocalDateTime(time).toLocalDate()
                        val original = DateTimeFormat.toLocalDateTime(pair.at).toLocalDate()
                        val prefix = when (date) {
                            original -> ""
                            original.plusDays(1) -> "次日 "
                            original.minusDays(1) -> "前一日 "
                            else -> DateTimeFormat.monthDay(date) + " "
                        }
                        Text(prefix + DateTimeFormat.time(time), style = MaterialTheme.typography.titleMedium)
                        Text("前段 " + DateTimeFormat.durationText(pair.before.startAt, time) +
                            "  ·  后段 " + DateTimeFormat.durationText(time, pair.after.endAt),
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
