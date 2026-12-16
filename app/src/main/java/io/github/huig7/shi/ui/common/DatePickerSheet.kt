package io.github.huig7.shi.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.huig7.shi.util.DateTimeFormat
import java.time.LocalDate

@Composable
internal fun DatePickerSheet(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit,
) {
    CalendarDialog(initialDate, null, onDismiss) { date, _ -> onConfirm(date) }
}

internal data class CalendarSelection(val first: LocalDate, val last: LocalDate?) {
    fun select(day: LocalDate) = when {
        last != null -> CalendarSelection(day, null)
        day < first -> CalendarSelection(day, first)
        else -> CalendarSelection(first, day)
    }
}

@Composable
internal fun CalendarDialog(
    initialStart: LocalDate,
    initialEnd: LocalDate?,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate, LocalDate) -> Unit,
) {
    val today = LocalDate.now(DateTimeFormat.zone())
    val isRange = initialEnd != null
    var start by rememberSaveable { mutableStateOf(initialStart.coerceAtMost(today)) }
    var end by rememberSaveable { mutableStateOf(initialEnd?.coerceAtMost(today)) }
    var month by rememberSaveable { mutableStateOf((end ?: start).withDayOfMonth(1)) }
    val selection = CalendarSelection(start, end)
    val colors = MaterialTheme.colorScheme
    fun choose(date: LocalDate) {
        if (!isRange) return onConfirm(date, date)
        val next = selection.select(date)
        start = next.first
        end = next.last
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.padding(14.dp).widthIn(max = 408.dp).fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceContainerLowest,
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    IconButton({ month = month.minusMonths(1) }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "上个月")
                    }
                    Text("${month.year} 年 ${month.monthValue} 月", style = MaterialTheme.typography.titleMedium)
                    if (month.plusMonths(1) <= today) {
                        IconButton({ month = month.plusMonths(1) }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "下个月")
                        }
                    } else Spacer(Modifier.size(48.dp))
                }
                if (isRange) {
                    fun stamp(date: LocalDate) = (if (date.year == month.year) "" else "${date.year}年") +
                        DateTimeFormat.monthDay(date)
                    val label = end?.let { "${stamp(start)} – ${stamp(it)}" }
                        ?: "${stamp(start)} – 选择结束日期"
                    Text(label, Modifier.align(Alignment.CenterHorizontally),
                        style = MaterialTheme.typography.labelLarge, color = colors.primary)
                }
                Row {
                    "一二三四五六日".forEach {
                        Box(Modifier.weight(1f).height(40.dp), contentAlignment = Alignment.Center) {
                            Text(it.toString(), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                        }
                    }
                }
                val offset = month.dayOfWeek.value - 1
                val length = month.lengthOfMonth()
                repeat((length + offset + 6) / 7) { row ->
                    Row(Modifier.fillMaxWidth()) {
                        repeat(7) { col ->
                            val index = row * 7 + col - offset
                            val date = month.plusDays(index.toLong())
                            val cell = Modifier.weight(1f).height(44.dp)
                            if (index in 0 until length) {
                                DayCell(cell, date, today, selection) { choose(date) }
                            } else Spacer(cell)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(
                        onClick = {
                            month = today.withDayOfMonth(1)
                            choose(today)
                        },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = colors.primaryContainer, contentColor = colors.onPrimaryContainer,
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                    ) { Text("回到今天") }
                    Spacer(Modifier.weight(1f))
                    TextButton(onDismiss) { Text("取消") }
                    if (isRange) TextButton(
                        onClick = { end?.let { onConfirm(start, it) } }, enabled = end != null,
                    ) { Text("确定") }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    modifier: Modifier, date: LocalDate, today: LocalDate, selection: CalendarSelection, onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val edge = date == selection.first || date == selection.last
    val inside = selection.last != null && date > selection.first && date < selection.last
    val enabled = date <= today
    Box(modifier.padding(vertical = 2.dp).clip(CircleShape)
        .background(when {
            edge -> colors.primary
            inside -> colors.primaryContainer
            else -> Color.Transparent
        })
        .semantics {
            contentDescription = "${date.year}年" + DateTimeFormat.monthDay(date)
            selected = edge || inside
        }
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center) {
        Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.bodyMedium,
            color = when {
                !enabled -> colors.onSurface.copy(alpha = .30f)
                edge -> colors.onPrimary
                inside -> colors.onPrimaryContainer
                else -> colors.onSurface
            })
    }
}
