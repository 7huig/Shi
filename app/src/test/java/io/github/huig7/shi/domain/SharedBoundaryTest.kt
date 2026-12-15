package io.github.huig7.shi.domain

import io.github.huig7.shi.domain.model.*
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class SharedBoundaryTest {
    private val zone = ZoneId.of("UTC")
    private val a = Event(1, "a", 12_345, 192_345, 1, 0, 0)
    private val b = a.copy(id = 2, startAt = a.endAt, endAt = 312_345)

    @Test fun stepsKeepSecondsAndAtLeastOneMinuteOnEachSide() {
        val pair = SharedBoundary.from(a, b)!!
        assertEquals(72_345L, pair.shifted(-100))
        assertEquals(252_345L, pair.shifted(100))
        assertFalse(pair.accepts(pair.at))
        assertFalse(pair.accepts(a.startAt))
        assertFalse(pair.accepts(b.endAt))
        assertFalse(pair.accepts(pair.at + 1))
    }

    @Test fun skipsGapsOverlapsAndImmovablePairs() {
        assertNull(SharedBoundary.from(a, b.copy(startAt = a.endAt + 1)))
        assertNull(SharedBoundary.from(a, b.copy(startAt = a.endAt - 1)))
        assertNotNull(SharedBoundary.from(a, b.copy(endAt = 86_400_000)))
        assertNull(SharedBoundary.from(a.copy(startAt = a.endAt - 60_000), b.copy(endAt = b.startAt + 60_000)))
    }

    @Test fun rejectsClustersAndClippedRows() {
        val left = TimelineSegment(a.startAt, a.endAt, listOf(TimelineEvent(a, "A", 0)))
        val right = TimelineSegment(b.startAt, b.endAt, listOf(TimelineEvent(b, "B", 0)))
        assertNotNull(SharedBoundary.between(left, right, zone))
        assertNull(SharedBoundary.between(left.copy(events = left.events + right.events), right, zone))
        assertNull(SharedBoundary.between(left.copy(startAt = a.startAt + 1), right, zone))
        assertNull(SharedBoundary.between(left, right.copy(events = emptyList()), zone))
    }

    @Test fun bothEdgesOfSleepAreRealButTheNightSplitIsNot() {
        val midnight = 86_400_000L
        val minute = 60_000L
        val start = midnight - 10 * minute
        val end = midnight + 450 * minute
        val rows = listOf(
            a.copy(startAt = start - 30 * minute, endAt = start),
            b.copy(startAt = start, endAt = end),
            a.copy(id = 3, startAt = end, endAt = end + 30 * minute),
        ).map { TimelineEvent(it, "A", 0) }
        val days = TimelineBuilder.build(rows, java.time.LocalDate.ofEpochDay(1), end + 30 * minute, zone)
        val evening = days.first().segments
        val morning = days.last().segments
        val bedtime = SharedBoundary.between(evening[1], evening[2], zone)!!
        assertEquals(midnight + 10 * minute, bedtime.shifted(20))
        assertNull(SharedBoundary.between(evening.last(), morning.first(), zone))
        val wake = SharedBoundary.between(morning[0], morning[1], zone)!!
        assertEquals(midnight - 9 * minute, wake.shifted(-999))
    }

    @Test fun twoDistinctEventsMeetingAtMidnightCanMoveInBothDirections() {
        val midnight = 86_400_000L
        val first = a.copy(startAt = midnight - 600_000, endAt = midnight)
        val second = b.copy(startAt = midnight, endAt = midnight + 600_000)
        val boundary = SharedBoundary.between(
            TimelineSegment(first.startAt, midnight, listOf(TimelineEvent(first, "A", 0))),
            TimelineSegment(midnight, second.endAt, listOf(TimelineEvent(second, "B", 0))), zone,
        )!!
        assertTrue(boundary.accepts(midnight - 60_000))
        assertTrue(boundary.accepts(midnight + 60_000))
    }
}
