package io.github.huig7.shi.ui.annual

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.huig7.shi.domain.annual.AnnualReport
import io.github.huig7.shi.util.DateTimeFormat

@Composable
internal fun AnnualMemory(report: AnnualReport) {
    val recurring = report.recurring
    val first = report.firstEvent
    val memory = when {
        recurring != null -> {
            val days = recurring.days
            val start = DateTimeFormat.monthDay(days.first())
            val end = DateTimeFormat.monthDay(days.last())
            "从 $start 到 $end，\n有 ${days.size} 天，你记下了「${recurring.path}」。"
        }
        first != null -> DateTimeFormat.datePart(first.startAt) + "，这一年的第一笔是「${first.categoryPath}」。"
        else -> return
    }
    Spacer(Modifier.height(18.dp))
    Text(memory, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary)
    if (recurring != null) {
        val months = remember(recurring) { recurring.days.map { it.monthValue }.toSet() }
        val ink = MaterialTheme.colorScheme.primary
        val progress = remember(report.year) { Animatable(0f) }
        LaunchedEffect(progress) { progress.animateTo(12f, tween(780)) }
        Canvas(Modifier.fillMaxWidth(0.85f).height(36.dp)) {
            val step = size.width / 12
            for (i in 0 until 12) {
                val active = i + 1 in months
                val reveal = (progress.value - i).coerceIn(0f, 1f)
                drawCircle(
                    ink.copy(alpha = if (active) 0.25f + reveal * 0.75f else 0.25f),
                    radius = minOf(step / 3, (2 + if (active) 3 * reveal else 0f).dp.toPx()),
                    center = Offset(step * (i + 0.5f), size.height / 2),
                )
            }
        }
        Text("这一年，有 ${months.size} 个月留下了它的印记。", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
