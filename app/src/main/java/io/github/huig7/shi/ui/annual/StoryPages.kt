package io.github.huig7.shi.ui.annual

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import io.github.huig7.shi.ui.common.TimeTicket
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.huig7.shi.domain.annual.AnnualStories
import io.github.huig7.shi.domain.annual.Comeback
import io.github.huig7.shi.domain.guessBias
import io.github.huig7.shi.util.DateTimeFormat as Format
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
private fun Headline(text: String) {
    Spacer(Modifier.height(22.dp))
    Text(text, fontFamily = FontFamily.Serif, fontSize = 28.sp, lineHeight = 39.sp,
        textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun Detail(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
    Spacer(Modifier.height(16.dp))
}

@Composable
internal fun PocketPage(stories: AnnualStories) {
    AnnualPage(centered = true) {
        if (stories.smallCount >= 2) {
            TimeTicket("零碎的时间也会积攒", Format.durationText(stories.smallMillis),
                "有 ${stories.smallCount} 笔记录，每一笔都不到 15 分钟。")
        }
        stories.mostFrequent?.let { (name, count) ->
            Spacer(Modifier.height(18.dp))
            ChapterLabel("最常记下的事")
            Headline(name)
            Detail("在你这一年记下的时间里，它出现了 $count 次。")
        }
    }
}

@Composable
internal fun ReturnPage(story: Comeback) {
    AnnualPage(centered = true) {
        ChapterLabel("后来，你又记下了它")
        Spacer(Modifier.height(18.dp))
        TimeTicket(Format.monthDay(story.date), story.path,
            "隔了 ${story.blankDays} 天，这个分类又出现在了你的时间轴上。")
        Spacer(Modifier.height(18.dp))
        if (story.laterCount > 0) Detail("从这一天起，你又记下了 ${story.laterCount + 1} 笔。")
    }
}

@Composable
internal fun MomentsPage(state: AnnualReportUiState) {
    val moments = state.stories.moments
    var index by remember(state.year) { mutableIntStateOf(0) }
    val moment = moments.getOrNull(index) ?: moments.firstOrNull() ?: return
    var visible by remember(moment) { mutableStateOf(false) }
    AnnualPage(centered = true) {
        ChapterLabel("那一天，你写下了什么？")
        Headline(Format.datePart(moment.event.startAt))
        Detail(moment.categoryPath + " · " + Format.durationText(moment.event.durationMillis))
        AnimatedVisibility(visible) {
            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.large) {
                Text(moment.event.note.orEmpty(), Modifier.padding(20.dp), style = MaterialTheme.typography.titleMedium)
            }
        }
        TextButton(onClick = { visible = !visible }) { Text(if (visible) "收起备注" else "翻开这段回忆") }
        if (moments.size > 1) {
            TextButton(onClick = { index = (index + 1) % moments.size }) { Text("再看一段") }
        }
        Text("备注仅在这里展示，不进入分享内容。", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
internal fun SensePage(state: AnnualReportUiState) {
    val group = state.guesses.groupBy { it.first.categoryId }.values.maxByOrNull { it.size } ?: return
    val bias = guessBias(group.map { it.first })
    val direction = if (bias > 0) "高估" else "低估"
    AnnualPage(centered = true) {
        ChapterLabel("时间和想象之间")
        Headline(group.first().second)
        if (group.size > 1) Detail(if (abs(bias) < 0.5) "这 ${group.size} 次的平均估计与记录相近。"
            else "这 ${group.size} 次，你平均$direction 了 ${abs(bias).roundToInt()}%。")
        val last = group.first().first
        val guess = if (last.guessedMinutes == 0) "0 分钟" else Format.durationText(last.guessedMinutes * 60000L)
        TimeTicket("上次预估 $guess", Format.durationText(last.actualMillis), "这是当时记录的实际用时。")
    }
}

@Composable
internal fun WishPage(state: AnnualReportUiState, onWish: (Long?) -> Unit, onPlan: (Long) -> Unit) {
    var picking by remember(state.year) { mutableStateOf(false) }
    AnnualPage(centered = true) {
        ChapterLabel("写给 ${state.year + 1} 年的自己")
        Headline("下一年，想把更多时间\n留给什么？")
        state.wishName?.let { Detail("我想留给「$it」。") }
        FilledTonalButton(onClick = { picking = true }) {
            Text(if (state.wishId != null) "换个心愿" else "选一个珍视的分类")
        }
        if (state.wishId != null) {
            TextButton(onClick = { onWish(null) }) { Text("移除心愿") }
            if (state.wishId in state.choices) {
                Spacer(Modifier.height(16.dp))
                Button(onClick = { onPlan(state.wishId) }) { Text("设置分类计划") }
                Text("心愿仅供回顾，另行保存的计划从今天起生效。", textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    if (picking) AlertDialog(
        onDismissRequest = { picking = false },
        title = { Text("想留住的时光") },
        text = {
            LazyColumn {
                items(state.choices.entries.toList(), key = { it.key }) { (id, name) ->
                    TextButton(onClick = { onWish(id); picking = false }, modifier = Modifier.fillMaxWidth()) {
                        Text(name, Modifier.fillMaxWidth())
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { picking = false }) { Text("取消") } },
    )
}
