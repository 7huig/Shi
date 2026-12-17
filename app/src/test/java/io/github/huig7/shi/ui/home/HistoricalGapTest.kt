package io.github.huig7.shi.ui.home

import io.github.huig7.shi.util.DateTimeFormat
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoricalGapTest {
    @Test fun backfillStaysOnTheSelectedDateEvenJustAfterMidnight() {
        val date = LocalDate.of(2025, 12, 31)
        for (time in listOf(LocalTime.of(0, 7), LocalTime.of(15, 56, 41))) {
            val (start, end) = historicalGap(date, time)
            assertEquals(date.toString(), DateTimeFormat.isoDate(start))
            assertEquals(date.toString(), DateTimeFormat.isoDate(end))
            assertEquals(30 * 60_000L, end - start)
        }
    }
}
