package io.github.huig7.shi.ui.search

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.huig7.shi.data.local.dao.SearchTotals
import io.github.huig7.shi.domain.model.TimelineEvent
import io.github.huig7.shi.ui.home.CategoryDot
import io.github.huig7.shi.util.DateTimeFormat
import java.time.LocalDate

internal fun searchRangeText(startAt: Long, endAt: Long, currentYear: Int): String {
    val start = DateTimeFormat.toLocalDateTime(startAt)
    val end = DateTimeFormat.toLocalDateTime(endAt)
    fun stamp(date: LocalDate) =
        (if (date.year == currentYear && start.year == end.year) "" else "${date.year}年") +
            DateTimeFormat.monthDay(date)
    val first = stamp(start.toLocalDate()) + "  " + DateTimeFormat.clock(start.toLocalTime())
    val last = if (start.toLocalDate() == end.toLocalDate()) "" else stamp(end.toLocalDate()) + " "
    return first + "–" + last + DateTimeFormat.clock(end.toLocalTime())
}

@Composable
internal fun SearchResultList(
    results: List<TimelineEvent>,
    totals: SearchTotals,
    more: () -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState,
    query: String,
    onOpenEvent: (Long) -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp),
    ) {
        item(key = "count") {
            Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 10.dp, bottom = 2.dp)) {
                val clipped = totals.withinMillis != totals.millis
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "找到 ${totals.count} 条记录",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = (if (clipped) "区间内 " else "共 ") + DateTimeFormat.durationText(totals.withinMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (clipped) Text(
                    text = "部分记录跨出所选日期，整段合计 " + DateTimeFormat.durationText(totals.millis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(items = results, key = { it.event.id }) { item ->
            SearchResultRow(
                item = item,
                query = query,
                onClick = { onOpenEvent(item.event.id) },
            )
        }
        if (results.size < totals.count) item {
            TextButton(onClick = more, modifier = Modifier.fillMaxWidth()) { Text("加载更多") }
        }
    }
}

@Composable
private fun SearchResultRow(
    item: TimelineEvent,
    query: String,
    onClick: () -> Unit,
) {
    val event = item.event
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(modifier = Modifier.padding(top = 7.dp)) {
                CategoryDot(colorHex = item.categoryColor, size = 8.dp)
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                val note = event.note?.takeIf { it.isNotBlank() }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = highlightMatches(item.categoryPath.substringAfterLast(" / "), query),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (note != null) {
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = highlightMatches(note, query),
                            modifier = Modifier.weight(1.5f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.End,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        text = searchRangeText(event.startAt, event.endAt, LocalDate.now().year),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = DateTimeFormat.durationText(event.startAt, event.endAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 42.dp)
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant),
        )
    }
}

/** 把命中的关键词标出来；长备注里一眼能看到匹配位置。 */
@Composable
private fun highlightMatches(text: String, query: String) = highlightMatches(
    text, query, SpanStyle(
        color = MaterialTheme.colorScheme.onSurface,
        background = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
        fontWeight = FontWeight.Medium,
    ),
)

// 转小写可能改变 UTF-16 长度（例如 İ）。查找和着色都使用原文坐标。
internal fun highlightMatches(text: String, query: String, style: SpanStyle): AnnotatedString {
    val needle = query.trim()
    if (needle.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        var cursor = 0
        while (cursor < text.length) {
            val start = text.indexOf(needle, cursor, ignoreCase = true)
            if (start < 0) break
            cursor = start + needle.length
            addStyle(style, start, cursor)
        }
    }
}

@Composable
internal fun NoSearchResult(
    query: String,
    hasCategoryFilter: Boolean,
    hasTimeFilter: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = if (!hasTimeFilter && !hasCategoryFilter && query.isBlank()) "还没有记录" else "没有找到",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = if (query.isBlank()) {
                if (hasTimeFilter) {
                    "这个时间段内没有匹配的记录。"
                } else if (hasCategoryFilter) {
                    "这个分类下还没有记录。"
                } else {
                    "保存后，记录会出现在这里。"
                }
            } else {
                "没有备注包含「" + query.trim() + "」。" +
                    if (hasCategoryFilter) "也可以清除分类筛选后再试。" else ""
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
