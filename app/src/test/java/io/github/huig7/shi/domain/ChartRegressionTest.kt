package io.github.huig7.shi.domain

import io.github.huig7.shi.domain.model.*
import io.github.huig7.shi.domain.plan.*
import io.github.huig7.shi.ui.stats.buildRingSegments
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.*
import org.junit.Test

class ChartRegressionTest {
    @Test fun directParentTimeIsNotAllocatedToChildren() {
        val child = CategoryUsage(2L, "沟通", 1, 30, 1, 1)
        val root = CategoryUsage(1L, "工作", 1, 120, 2, 0, children = listOf(child))
        val outer = buildRingSegments(listOf(root)).last()
        assertEquals(listOf(1L, 2L), outer.path)
        assertTrue(outer.sweepAngle in 85f..90f)
        val drill = buildRingSegments(listOf(child), root.millis).single()
        assertEquals(outer.sweepAngle, drill.sweepAngle, 0.001f)
    }

    @Test fun heatmapMatchesGoalAndStatisticsAtTen() {
        val zone = ZoneOffset.UTC
        val day = LocalDate.of(2026, 12, 15)
        val now = day.atTime(10, 0).toInstant(zone).toEpochMilli()
        val tree = buildCategoryTree(listOf(Category(1, "工作", null, 0, 1)))
        val events = listOf(TimelineEvent(Event(1, null, now - 1800000, now + 1800000, 1, now, now), "工作", 1))
        val plans = listOf(CategoryPlan(1, heatmapEnabled = true, dailyGoalMinutes = 60))
        val heat = CategoryHeatmapBuilder.build(events, tree, plans, day, zone, now = now).single().totalMillis
        assertEquals(1800000L, heat)
        assertEquals(heat, StatsBuilder.build(events, tree, StatsWindows.of(StatsMode.DAY, day, zone), now, zone).totalMillis)
        assertEquals(heat, PlanPromptBuilder.build(plans, tree, events, now, zone).single().goalDoneMillis)
    }
}
