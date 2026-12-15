package io.github.huig7.shi.domain.plan

import io.github.huig7.shi.domain.StatisticsTestFixtures
import io.github.huig7.shi.ui.home.elapsedText
import io.github.huig7.shi.ui.home.unreportedLimits
import io.github.huig7.shi.ui.plan.IntervalUnit
import io.github.huig7.shi.ui.record.alignedStart
import io.github.huig7.shi.util.DateTimeFormat
import java.time.LocalDateTime
import org.junit.Assert.*
import org.junit.Test

class DailyPlanTest : StatisticsTestFixtures() {
    @Test
    fun subtreeMinimumIsSharedAndLimitDoesNotReserveTime() {
        val plans = mapOf(
            1L to CategoryPlan(1, dailyGoalMinutes = 120),
            3L to CategoryPlan(3, dailyGoalMinutes = 60),
            4L to CategoryPlan(4, dailyGoalMinutes = 600, dailyLimit = true),
            5L to CategoryPlan(5, dailyGoalMinutes = 30),
        )
        val budget = dailyBudget(tree(), plans)
        assertEquals(150L, budget.minutes)
        val more = plans + (3L to CategoryPlan(3, dailyGoalMinutes = 180))
        assertEquals(210L, dailyBudget(tree(), more).minutes)
        val conflict = plans + (1L to CategoryPlan(1, dailyGoalMinutes = 59, dailyLimit = true))
        assertNotNull(dailyBudget(tree(), conflict).errorAfter(budget))
    }

    @Test
    fun legacyExcessCanBeReduced() {
        val old = DailyBudget(1500, null)
        assertNull(DailyBudget(1490, null).errorAfter(old))
        assertNotNull(DailyBudget(1510, null).errorAfter(old))
    }

    @Test
    fun onlyOverLimitNotAtLimitAndOncePerDay() {
        val events = listOf(event(1, "2026-11-01T09:00", "2026-11-01T10:00", categoryId = 3))
        fun prompts(limit: Int) = PlanPromptBuilder.build(
            listOf(CategoryPlan(1, dailyGoalMinutes = limit, dailyLimit = true)), tree(), events, nowMillis, zone,
        )
        val day = DateTimeFormat.isoDate(nowMillis)
        assertFalse(prompts(60).single().due)
        assertFalse(prompts(61).single().due)
        val over = prompts(59)
        assertTrue(over.single().due)
        assertEquals(1, unreportedLimits(over, day, emptySet()).size)
        assertTrue(unreportedLimits(over, day, setOf("1")).isEmpty())
        assertTrue(unreportedLimits(over, "2026-11-02", emptySet()).isEmpty())
    }

    @Test
    fun elapsedUsesLatestChildFromAllHistory() {
        val last = nowMillis - 27 * 3600_000L
        val plan = CategoryPlan(1, showElapsed = true, intervalMinutes = 60)
        val cards = PlanPromptBuilder.build(listOf(plan), tree(), emptyList(), nowMillis, zone,
            mapOf(1L to last - 1, 3L to last))
        assertEquals(2, cards.size)
        val elapsed = cards.single { it.kind == PlanPromptKind.ELAPSED }
        assertFalse(elapsed.due)
        assertEquals("距上次 1 天 3 小时", elapsedText(elapsed.lastEndAt, nowMillis))
        assertEquals("暂无记录", elapsedText(null, nowMillis))
        assertEquals("刚刚", elapsedText(nowMillis, nowMillis))
    }

    @Test
    fun historyFillsTheSameWholeMinutesAsShown() {
        fun rounded(ms: Long) = io.github.huig7.shi.ui.plan.historyMinutes(ms)
        assertEquals(1, rounded(1))
        assertEquals(42, rounded(42 * 60000L + 29999))
        assertEquals(43, rounded(42 * 60000L + 30000))
        for (minutes in listOf(5, 61, 120, 4320, 10080)) {
            val unit = IntervalUnit.forMinutes(minutes)
            assertEquals(minutes, unit.toMinutes((minutes / unit.minutes).toString()))
        }
    }

    @Test
    fun intervalConversionIsExact() {
        assertEquals(90, IntervalUnit.HOUR.toMinutes("1.5"))
        assertEquals(10080, IntervalUnit.DAY.toMinutes("7"))
        assertEquals(720, IntervalUnit.DAY.toMinutes("0.5"))
        assertNull(IntervalUnit.HOUR.toMinutes("0.001"))
        assertNull(IntervalUnit.DAY.toMinutes("999999999"))
        assertEquals(IntervalUnit.MINUTE, IntervalUnit.forMinutes(61))
    }

    @Test
    fun newRecordsStartAtLastEndTodayOrMidnight() {
        val now = LocalDateTime.parse("2026-11-01T23:30")
        val first = now.toLocalDate().atStartOfDay()
        fun millis(t: LocalDateTime) = DateTimeFormat.toEpochMillis(t.toLocalDate(), t.toLocalTime())
        assertEquals(first, alignedStart(now, 0))
        assertEquals(first, alignedStart(now, millis(first.minusMinutes(1))))
        assertEquals(first.plusHours(2), alignedStart(now, millis(first.plusHours(2))))
        assertEquals(now, alignedStart(now, millis(now)))
    }
}
