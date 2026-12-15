package io.github.huig7.shi.data.repository

import io.github.huig7.shi.data.local.AppDatabase
import io.github.huig7.shi.domain.model.buildCategoryTree
import io.github.huig7.shi.domain.plan.BudgetException
import io.github.huig7.shi.domain.plan.CategoryPlan
import io.github.huig7.shi.domain.plan.DailyBudget
import io.github.huig7.shi.domain.plan.dailyBudget

internal suspend fun AppDatabase.budget(): DailyBudget {
    val tree = buildCategoryTree(categoryDao().getAll().map { it.toDomain() })
    val plans = categoryPlanDao().getAll().associate {
        it.categoryId to CategoryPlan(it.categoryId, dailyGoalMinutes = it.dailyGoalMinutes, dailyLimit = it.dailyLimit)
    }
    return dailyBudget(tree, plans)
}

internal suspend fun AppDatabase.checkBudget(previous: DailyBudget) {
    budget().errorAfter(previous)?.let { throw BudgetException(it) }
}
