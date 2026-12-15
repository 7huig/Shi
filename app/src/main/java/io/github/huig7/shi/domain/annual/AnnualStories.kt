package io.github.huig7.shi.domain.annual

import io.github.huig7.shi.domain.StatsWindows
import io.github.huig7.shi.domain.clipTo
import io.github.huig7.shi.domain.model.TimelineEvent
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** 仅供本人翻阅，不进入文字、图片分享模型。 */
data class AnnualStories(
    val smallCount: Int = 0,
    val smallMillis: Long = 0L,
    val comeback: Comeback? = null,
    val moments: List<TimelineEvent> = emptyList(),
    val mostFrequent: Pair<String, Int>? = null,
)

data class Comeback(val path: String, val date: LocalDate, val blankDays: Long, val laterCount: Int)

fun annualStories(events: List<TimelineEvent>, year: Int, now: Long, zone: ZoneId): AnnualStories {
    val date = LocalDate.of(year, 1, 1)
    val start = StatsWindows.startOfDay(date, zone)
    val end = minOf(StatsWindows.startOfDay(date.plusYears(1), zone), now)
    val started = clipTo(events, start, end).map { it.event }
        .filter { it.event.startAt >= start }.sortedBy { it.event.startAt }
    // 仅取完整的短记录，跨年裁剪后剩余几分钟的长记录不能当成碎片。
    val small = started.filter { it.event.endAt <= end && it.event.durationMillis < 15 * 60_000L }
    val grouped = started.groupBy { it.event.categoryId }
    val frequent = grouped.values.maxByOrNull { it.size }?.takeIf { it.size > 1 }
    var gap: Comeback? = null
    for (rows in grouped.values) {
        var lastEnd = rows.first().event.endAt
        for (index in 1..rows.lastIndex) {
            val row = rows[index]
            val next = StatsWindows.dateOf(row.event.startAt, zone)
            val days = ChronoUnit.DAYS.between(StatsWindows.dateOf(lastEnd - 1, zone), next) - 1
            if (days >= 14 && days > (gap?.blankDays ?: 0)) {
                gap = Comeback(row.categoryPath, next, days, rows.lastIndex - index)
            }
            lastEnd = maxOf(lastEnd, row.event.endAt)
        }
    }
    return AnnualStories(
        smallCount = small.size,
        smallMillis = small.sumOf { it.event.durationMillis },
        comeback = gap,
        moments = started.filter { !it.event.note.isNullOrBlank() },
        mostFrequent = frequent?.let { it.first().categoryPath to it.size },
    )
}
