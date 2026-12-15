package io.github.huig7.shi.domain

import io.github.huig7.shi.domain.model.TimeGuess
import io.github.huig7.shi.domain.model.TimelineEvent
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class TimeReference(
    val days: Int,
    val dailyMillis: Long?,
    val occurrences: Int,
    val intervalMillis: Long?,
)

fun referenceStart(until: Long, zone: ZoneId): Long =
    Instant.ofEpochMilli(until).atZone(zone).minusWeeks(4).toInstant().toEpochMilli()

fun referenceOf(events: List<TimelineEvent>, ids: Set<Long>, until: Long, zone: ZoneId): TimeReference {
    val from = referenceStart(until, zone)
    val days = mutableSetOf<LocalDate>()
    var duration = 0L
    var first = Long.MAX_VALUE
    var last = Long.MIN_VALUE
    var count = 0
    for ((event) in events) {
        if (event.categoryId !in ids || event.endAt > until || event.endAt <= from ||
            event.endAt <= event.startAt) continue

        // 跨过窗口起点的记录只计窗口内用时，不能算一次新的开始。
        val start = maxOf(from, event.startAt)
        duration += event.endAt - start
        var day = Instant.ofEpochMilli(start).atZone(zone).toLocalDate()
        val endDay = Instant.ofEpochMilli(event.endAt - 1).atZone(zone).toLocalDate()
        while (day <= endDay) {
            days.add(day)
            day = day.plusDays(1)
        }
        if (event.startAt >= from) {
            first = minOf(first, start)
            last = maxOf(last, start)
            count++
        }
    }
    return TimeReference(
        days.size, if (days.isEmpty()) null else duration / days.size,
        count, if (count >= 2 && last > first) (last - first) / (count - 1) else null,
    )
}

/** 以揭晓时的真实时长为分母，保留方向，超过预期与不足预期分别显示。 */
fun guessBias(rows: List<TimeGuess>): Double =
    if (rows.isEmpty()) 0.0 else rows.map { (it.guessedMinutes * 60000.0 / it.actualMillis - 1) * 100 }.average()
