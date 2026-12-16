package io.github.huig7.shi.ui.common

import io.github.huig7.shi.util.DateTimeFormat
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class CalendarSelectionTest {
    private val today = LocalDate.of(2026, 1, 1)

    @Test fun relativeLabelsWorkAcrossYears() {
        assertEquals("今天", DateTimeFormat.sectionSubtitle(today, today))
        assertEquals("昨天", DateTimeFormat.sectionSubtitle(today.minusDays(1), today))
        assertEquals("周二", DateTimeFormat.sectionSubtitle(today.minusDays(2), today))
    }

    @Test fun secondTapCanBeEarlierAndThirdTapStartsANewRange() {
        val previous = today.minusDays(2)
        val selection = CalendarSelection(today, null).select(previous)
        assertEquals(CalendarSelection(previous, today), selection)
        assertEquals(CalendarSelection(today, null), selection.select(today))
        assertEquals(CalendarSelection(today, today), selection.select(today).select(today))
    }
}
