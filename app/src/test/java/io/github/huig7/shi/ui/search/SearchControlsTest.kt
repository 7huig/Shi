package io.github.huig7.shi.ui.search

import io.github.huig7.shi.data.repository.SearchFilter
import io.github.huig7.shi.domain.StatsMode
import io.github.huig7.shi.domain.StatsWindows
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchControlsTest {
    @Test fun statisticsUsesTheDisplayedPeriodAndCategoryWithoutPreviousFilters() {
        val zone = ZoneId.of("Asia/Shanghai")
        val past = LocalDate.of(2024, 12, 30)
        for (mode in StatsMode.entries) {
            val window = if (mode == StatsMode.CUSTOM) StatsWindows.custom(past, past.plusDays(5), zone)
                else StatsWindows.of(mode, past, zone)
            val selected = SearchControls.forStatistics(window, 29L)
            assertEquals(window, selected.window)
            assertEquals(SearchFilter(category = 29, from = window.startAt, until = window.endAt), selected.filter)
        }
    }

    @Test fun historicalSearchRowsIdentifyTheYearEvenAcrossNewYear() {
        val start = LocalDate.of(2025, 12, 31).atTime(23, 30)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        assertEquals("2025年12月31日  23:30–23:45", searchRangeText(start, start + 900_000, 2026))
        assertEquals("2025年12月31日  23:30–2026年1月1日 00:30", searchRangeText(start, start + 3_600_000, 2026))
    }

    @Test fun highlightUsesOriginalOffsetsAfterUnicodeAndEmoji() {
        val style = androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
        val note = "İstanbul🍃中文BULbul"
        val result = highlightMatches(note, " bul ", style)
        assertEquals(note, result.text)
        assertEquals(listOf("bul", "BUL", "bul"), result.spanStyles.map { note.substring(it.start, it.end) })
        assertEquals("İstanbul", highlightMatches("İstanbul", "bul", style).text)
        assertEquals(0, highlightMatches(note, "  ", style).spanStyles.size)
    }

    @Test fun changingPeriodsPreservesKeywordCategoryAndOrderButResetsPaging() {
        val initial = SearchFilter("读", 17, longest = true, limit = 180)
        val zone = ZoneId.of("Asia/Shanghai")
        val date = LocalDate.of(2026, 12, 16)
        for (mode in StatsMode.entries) {
            val range = if (mode == StatsMode.CUSTOM) StatsWindows.custom(date.minusDays(16), date, zone)
                else StatsWindows.of(mode, date, zone)
            val active = SearchControls(initial).within(range)
            assertEquals(initial.copy(from = range.startAt, until = range.endAt, limit = 60), active.filter)
            assertEquals(initial.copy(limit = 60), active.within(null).filter)
        }
    }
}
