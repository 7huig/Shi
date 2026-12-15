package io.github.huig7.shi.domain.plan

import io.github.huig7.shi.domain.model.CategoryNode
import io.github.huig7.shi.domain.model.CategoryTree

internal data class DailyBudget(val minutes: Long, val conflict: String?) {
    fun errorAfter(previous: DailyBudget): String? = when {
        conflict != null -> conflict
        minutes > 1440 && minutes > previous.minutes ->
            "超过 24 小时，请减少 ${duration(minutes - 1440)}"
        else -> null
    }

    val summary: String get() = "每日已规划 ${duration(minutes)} · " +
        if (minutes <= 1440) "可规划 ${duration(1440 - minutes)}" else "超出 ${duration(minutes - 1440)}"

    private fun duration(value: Long): String = when {
        value < 60 -> "${value} 分钟"
        value % 60 == 0L -> "${value / 60} 小时"
        else -> "${value / 60} 小时 ${value % 60} 分钟"
    }
}

internal class BudgetException(message: String) : IllegalArgumentException(message)

// 子分类的投入也计入祖先分类。上限不预占时间，只约束子树最低投入。
internal fun dailyBudget(tree: CategoryTree, plans: Map<Long, CategoryPlan>): DailyBudget {
    var conflict: String? = null
    fun required(node: CategoryNode): Long {
        val children = node.children.sumOf { required(it) }
        val plan = plans[node.category.id]?.takeIf { it.hasDailyGoal } ?: return children
        if (!plan.dailyLimit) return maxOf(children, plan.dailyGoalMinutes.toLong())
        if (children > plan.dailyGoalMinutes && conflict == null) {
            conflict = "「${node.category.name}」的子分类至少需要 ${children} 分钟，超过了该分类上限"
        }
        return children
    }
    return DailyBudget(tree.active().roots.sumOf { required(it) }, conflict)
}
