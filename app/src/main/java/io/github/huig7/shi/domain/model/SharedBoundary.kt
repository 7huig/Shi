package io.github.huig7.shi.domain.model

import java.time.Instant
import java.time.ZoneId

private const val MINUTE = 60_000L

/** 两条原始记录的快照。只移动整分钟，保留导入时的秒和毫秒。 */
class SharedBoundary private constructor(val before: Event, val after: Event) {
    val at get() = before.endAt
    val earlier = (at - before.startAt) / MINUTE - 1
    val later = (after.endAt - at) / MINUTE - 1

    fun shifted(minutes: Long): Long = at + minutes.coerceIn(-earlier, later) * MINUTE

    fun accepts(time: Long): Boolean =
        time != at && time in (before.startAt + MINUTE)..(after.endAt - MINUTE) &&
            (time - at) % MINUTE == 0L

    companion object {
        fun between(previous: TimelineSegment?, next: TimelineSegment?, zone: ZoneId): SharedBoundary? {
            val a = previous?.events?.singleOrNull()?.event ?: return null
            val b = next?.events?.singleOrNull()?.event ?: return null
            // 只允许外侧被自然日裁剪。接缝必须是两条真实记录各自的终点与起点。
            if (previous.endAt != a.endAt || next.startAt != b.startAt) return null
            val day = Instant.ofEpochMilli(previous.startAt).atZone(zone).toLocalDate()
            val nextDay = Instant.ofEpochMilli(next.startAt).atZone(zone).toLocalDate()
            if (previous.startAt != maxOf(a.startAt, day.atStartOfDay(zone).toInstant().toEpochMilli()) ||
                next.endAt != minOf(b.endAt, nextDay.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli())
            ) return null
            return from(a, b)
        }

        fun from(a: Event, b: Event): SharedBoundary? {
            if (a.id == b.id || a.endAt != b.startAt ||
                a.endAt - a.startAt < MINUTE || b.endAt - b.startAt < MINUTE) return null
            return SharedBoundary(a, b).takeIf { it.earlier > 0 || it.later > 0 }
        }
    }
}
