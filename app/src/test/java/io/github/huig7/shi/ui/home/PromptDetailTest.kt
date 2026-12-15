package io.github.huig7.shi.ui.home

import io.github.huig7.shi.domain.plan.PlanPrompt
import io.github.huig7.shi.domain.plan.PlanPromptKind
import org.junit.Assert.assertEquals
import org.junit.Test

class PromptDetailTest {
    private val goal = PlanPrompt(1, "阅读", 0, PlanPromptKind.GOAL, "阅读", true,
        goalDoneMillis = 42 * 60000L, goalTargetMillis = 3600000)

    @Test fun dailyDifferencesRespectExactLimits() {
        assertEquals("还差 18 分钟", detailText(goal))
        assertEquals("今日已完成", detailText(goal.copy(goalDoneMillis = 3600000)))
        val limit = goal.copy(dailyLimit = true, goalDoneMillis = 48 * 60000L)
        assertEquals("还可用 12 分钟", detailText(limit))
        assertEquals("已到上限", detailText(limit.copy(goalDoneMillis = 3600000)))
        assertEquals("已超出 不足 1 分钟", detailText(limit.copy(goalDoneMillis = 3600001)))
    }

    @Test fun fixedCountdownUsesActualDeadlineEvenDuringLeadTime() {
        val meeting = goal.copy(kind = PlanPromptKind.FIXED_TIME, fixedTimeMinuteOfDay = 880,
            nowMillis = 1000, fixedAt = 1000 + 33 * 60000L)
        assertEquals("14:40 · 还有 33 分钟", detailText(meeting))
        assertEquals("14:40 · 已记录", detailText(meeting.copy(fixedDone = true)))
    }
}
