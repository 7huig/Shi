package io.github.huig7.shi.domain

import io.github.huig7.shi.domain.annual.annualStories
import io.github.huig7.shi.domain.model.TimeGuess
import org.junit.Assert.*
import org.junit.Test

class ReviewTest : StatisticsTestFixtures() {
    private val minute = 60_000L
    private val latest = event(100, "2026-06-01T11:30", "2026-06-01T12:00")
    private val cut = latest.event.startAt
    private fun sample(day: Int, minutes: Int) = latest.copy(event = latest.event.copy(
        id = day.toLong(), startAt = cut - day * 86400000L, endAt = cut - day * 86400000L + minutes * minute,
    ))

    @Test fun dailySumsWithinDatesAndIntervalUsesFirstAndLastStarts() {
        val rows = listOf(
            event(2, "2026-05-23T10:00", "2026-05-23T10:30"),
            event(3, "2026-05-21T12:00", "2026-05-21T12:15"),
            event(1, "2026-05-21T10:00", "2026-05-21T10:45"),
        )
        val result = referenceOf(rows, setOf(1L), cut, zone)
        assertEquals(2, result.days)
        assertEquals(45 * minute, result.dailyMillis)
        assertEquals(3, result.occurrences)
        assertEquals(24 * 60 * minute, result.intervalMillis)
    }

    @Test fun excludesInvalidFutureUnrelatedAndOldRows() {
        val rows = listOf(sample(29, 8), sample(0, 90), sample(2, 0), sample(2, -4),
            latest.copy(event = sample(6, 30).event.copy(categoryId = 4)))
        val empty = referenceOf(rows, setOf(1L), cut, zone)
        assertNull(empty.dailyMillis)
        assertNull(empty.intervalMillis)
        val one = referenceOf(rows, setOf(1L, 4L), cut, zone)
        assertEquals(30 * minute, one.dailyMillis)
        assertNull(one.intervalMillis)
    }

    @Test fun windowClipsDurationAndCountsEachOccupiedDateOnce() {
        val rows = listOf(
            event(1, "2026-05-04T11:00", "2026-05-04T12:00"),
            event(2, "2026-05-25T23:30", "2026-05-26T01:00"),
            event(3, "2026-05-26T23:00", "2026-05-27T00:00"),
        )
        val result = referenceOf(rows, setOf(1L), cut, zone)
        assertEquals(3, result.days)
        assertEquals(60 * minute, result.dailyMillis)
        assertEquals(2, result.occurrences)
        assertEquals(1410 * minute, result.intervalMillis)
    }

    @Test fun historicalBiasHasSign() {
        assertEquals(-50.0, guessBias(listOf(TimeGuess(1, 4, 30, 60 * minute, cut))), 0.01)
    }

    @Test fun storiesIgnoreCarryOverFutureAndPartialShortRecords() {
        val rows = listOf(
            event(1, "2025-12-31T22:00", "2026-01-01T00:05"),
            event(2, "2026-01-02T10:00", "2026-01-02T10:12"),
            event(3, "2026-01-17T08:00", "2026-01-17T08:15"),
            event(4, "2026-01-17T12:00", "2026-01-17T12:09"),
            event(5, "2026-01-18T12:00", "2026-01-18T12:05"),
            event(6, "2026-12-24T15:00", "2026-12-24T15:01"),
        )
        val story = annualStories(rows.reversed(), 2026, at("2026-01-18T12:03"), zone)
        assertEquals(2, story.smallCount)
        assertEquals(21 * minute, story.smallMillis)
        assertEquals(14L, story.comeback!!.blankDays)
        assertEquals(2, story.comeback.laterCount)
        assertEquals(4, story.mostFrequent!!.second)
        assertTrue(story.moments.isEmpty())
    }
}
