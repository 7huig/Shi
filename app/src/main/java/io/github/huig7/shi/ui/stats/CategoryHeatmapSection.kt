package io.github.huig7.shi.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.huig7.shi.domain.plan.CategoryHeatmap
import io.github.huig7.shi.ui.home.CategoryDot
import io.github.huig7.shi.util.DateTimeFormat
import java.time.LocalDate

@Composable
fun CategoryHeatmapSection(heatmaps: List<CategoryHeatmap>) {
    if (heatmaps.isEmpty()) return
    Spacer(Modifier.height(24.dp))
    heatmaps.forEach { HeatmapRow(it) }
}

@Composable
private fun HeatmapRow(heatmap: CategoryHeatmap) {
    var picked by remember(heatmap.categoryId, heatmap.days.size) { mutableStateOf<LocalDate?>(null) }
    val accent = Color(heatmap.colorHex)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryDot(colorHex = heatmap.colorHex, size = 8.dp)
            Spacer(Modifier.width(8.dp))
            Text(
                text = heatmap.categoryName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = totalText(heatmap.totalMillis) + " · " + heatmap.activeDays + " 天",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.width((heatmap.days.size / 7 * 11).dp), horizontalArrangement = Arrangement.SpaceBetween) {
            heatmap.days.map { it.date.monthValue }.distinct().forEach {
                Text("${it}月", style = MaterialTheme.typography.labelSmall)
            }
        }
        HeatmapGrid(heatmap, accent, { picked = it })
        Spacer(Modifier.height(4.dp))
        Text(
            text = heatmap.days.find { it.date == picked }?.let { "${it.date} · ${totalText(it.millis)}" }
                ?: "${heatmap.days.first().date} 至 ${heatmap.days.last().date}",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * 7 行 × 24 列的日格：按日期顺序每 7 天换一列。
 *
 * 用 Canvas 一次画完，避免一百多个 Box 在滚动列表里反复测量。
 */
@Composable
private fun HeatmapGrid(heatmap: CategoryHeatmap, accent: Color, pick: (LocalDate) -> Unit) {
    val days = heatmap.days
    if (days.isEmpty()) return
    val rows = 7
    val columns = (days.size + rows - 1) / rows
    val cell = 9.dp
    val gap = 2.dp
    val gridWidth = cell * columns + gap * (columns - 1)
    val gridHeight = cell * rows + gap * (rows - 1)
    val empty = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
    val max = heatmap.maxMillis

    Canvas(
        modifier = Modifier
            .width(gridWidth)
            .height(gridHeight)
            .semantics { contentDescription = "最近 $columns 周，${heatmap.activeDays} 天有记录" }
            .pointerInput(days) {
                fun dateAt(at: Offset): LocalDate {
                    val col = (at.x / size.width * columns).toInt().coerceIn(0, columns - 1)
                    val row = (at.y / size.height * rows).toInt().coerceIn(0, rows - 1)
                    return days[(col * rows + row).coerceAtMost(days.lastIndex)].date
                }
                detectTapGestures(onTap = { pick(dateAt(it)) })
            },
    ) {
        val cellPx = cell.toPx()
        val gapPx = gap.toPx()
        val radius = CornerRadius(2.dp.toPx())
        days.forEachIndexed { index, day ->
            val column = index / rows
            val row = index % rows
            val x = column * (cellPx + gapPx)
            val y = row * (cellPx + gapPx)
            val color = if (day.millis <= 0L || max <= 0L) {
                empty
            } else {
                val ratio = (day.millis.toFloat() / max.toFloat()).coerceIn(0f, 1f)
                accent.copy(alpha = 0.20f + 0.72f * ratio)
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(cellPx, cellPx),
                cornerRadius = radius,
            )
        }
    }
}

private fun totalText(millis: Long): String =
    if (millis <= 0L) "0 分钟" else DateTimeFormat.durationText(millis)
