package io.github.huig7.shi.ui.search

import io.github.huig7.shi.data.repository.SearchFilter
import io.github.huig7.shi.domain.StatsMode
import io.github.huig7.shi.domain.StatsWindows
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchControlsTest {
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
