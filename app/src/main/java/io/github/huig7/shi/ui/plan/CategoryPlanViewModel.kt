package io.github.huig7.shi.ui.plan

import io.github.huig7.shi.domain.plan.dailyBudget
import io.github.huig7.shi.domain.plan.BudgetException
import io.github.huig7.shi.data.repository.reference
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.huig7.shi.data.repository.TimeLogRepository
import io.github.huig7.shi.domain.plan.CategoryPlan
import io.github.huig7.shi.domain.plan.FixedTimePlan
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 「分类计划」列表里的一行：分类 + 它当前的计划（未配置时为空计划）。 */
data class CategoryPlanRow(
    val categoryId: Long,
    val name: String,
    val path: String,
    val depth: Int,
    val colorHex: Long,
    val plan: CategoryPlan?,
)

/** 编辑弹窗里的一个固定时间草稿；[key] 只用于 Compose 列表和时间选择器定位。 */
data class FixedTimeDraft(
    val key: Long,
    val minuteOfDay: Int,
    val label: String,
    val leadMinutes: Int,
)

/**
 * 正在编辑的配置草稿。
 *
 * 数字先按字符串保存，允许用户删空重填；保存时再统一校验并给出具体错误。
 */
data class CategoryPlanEditor(
    val categoryId: Long,
    val categoryName: String,
    val categoryPath: String,
    val heatmapEnabled: Boolean,
    val goalEnabled: Boolean,
    val goalMinutes: String,
    val fixedEnabled: Boolean,
    val fixedTimes: List<FixedTimeDraft>,
    val intervalEnabled: Boolean,
    val intervalValue: String,
    val intervalUnit: IntervalUnit,
    val dailyLimit: Boolean,
    val showElapsed: Boolean,
    val intervalLabel: String,
    val allocation: String = "",
    val budgetError: String? = null,
    val error: String? = null,
)

data class CategoryPlanUiState(
    val isLoading: Boolean = true,
    val rows: List<CategoryPlanRow> = emptyList(),
    val editor: CategoryPlanEditor? = null,
)

class CategoryPlanViewModel(private val repository: TimeLogRepository) : ViewModel() {

    private val editor = MutableStateFlow<CategoryPlanEditor?>(null)

    val uiState: StateFlow<CategoryPlanUiState> = combine(
        repository.categoryTree,
        repository.categoryPlans,
        editor,
    ) { tree, plans, draft ->
        val byCategory = plans.associateBy { it.categoryId }
        CategoryPlanUiState(
            isLoading = false,
            rows = tree.flatten().map { (node, depth) ->
                CategoryPlanRow(
                    categoryId = node.category.id,
                    name = node.category.name,
                    path = tree.pathOf(node.category.id),
                    depth = depth,
                    colorHex = node.category.colorHex,
                    plan = byCategory[node.category.id],
                )
            },
            editor = draft?.let {
                val previous = dailyBudget(tree, byCategory)
                val goal = if (it.goalEnabled) it.goalMinutes.toIntOrNull()?.takeIf { n -> n in GOAL_MINUTES } else 0
                val revised = CategoryPlan(it.categoryId, dailyGoalMinutes = goal ?: 0, dailyLimit = it.dailyLimit)
                val budget = dailyBudget(tree, byCategory + (it.categoryId to revised))
                it.copy(
                    allocation = if (goal == null) "" else budget.summary,
                    budgetError = if (goal == null) "每日时长请填 1–1440 分钟" else budget.errorAfter(previous),
                )
            },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CategoryPlanUiState(),
    )

    fun reference(id: Long) = repository.reference(id)

    fun startEdit(categoryId: Long) {
        val row = uiState.value.rows.firstOrNull { it.categoryId == categoryId } ?: return
        val plan = row.plan
        val fixed = plan?.fixedTimes.orEmpty().mapIndexed { index, item ->
            FixedTimeDraft(
                key = item.id.takeIf { it > 0L } ?: -(index + 1L),
                minuteOfDay = item.minuteOfDay,
                label = item.label.orEmpty(),
                leadMinutes = item.leadMinutes,
            )
        }
        val minutes = plan?.intervalMinutes?.takeIf { it > 0 } ?: DEFAULT_INTERVAL_MINUTES
        val unit = IntervalUnit.forMinutes(minutes)
        editor.value = CategoryPlanEditor(
            categoryId = row.categoryId,
            categoryName = row.name,
            categoryPath = row.path,
            heatmapEnabled = plan?.heatmapEnabled == true,
            goalEnabled = plan?.hasDailyGoal == true,
            goalMinutes = (plan?.dailyGoalMinutes?.takeIf { it > 0 } ?: DEFAULT_GOAL_MINUTES)
                .toString(),
            fixedEnabled = plan?.hasFixedTime == true,
            fixedTimes = fixed,
            intervalEnabled = plan?.hasInterval == true,
            intervalUnit = unit,
            intervalValue = (minutes / unit.minutes).toString(),
            dailyLimit = plan?.dailyLimit == true,
            showElapsed = plan?.showElapsed == true,
            intervalLabel = plan?.intervalLabel.orEmpty(),
        )
    }

    fun dismissEditor() {
        editor.value = null
    }

    fun setHeatmapEnabled(enabled: Boolean) = update { it.copy(heatmapEnabled = enabled) }

    fun setGoalEnabled(enabled: Boolean) = update { it.copy(goalEnabled = enabled, error = null) }

    fun setGoalMinutes(value: String) = update {
        it.copy(goalMinutes = value.filter(Char::isDigit), error = null)
    }

    fun setFixedEnabled(enabled: Boolean) = update { draft ->
        val times = if (enabled && draft.fixedTimes.isEmpty()) {
            listOf(draft.newFixedTime())
        } else {
            draft.fixedTimes
        }
        draft.copy(fixedEnabled = enabled, fixedTimes = times, error = null)
    }

    fun addFixedTime() = update { draft ->
        if (draft.fixedTimes.size >= MAX_FIXED_TIMES) {
            draft.copy(error = "每个分类最多设置 $MAX_FIXED_TIMES 个提醒时间")
        } else {
            draft.copy(fixedTimes = draft.fixedTimes + draft.newFixedTime(), error = null)
        }
    }

    fun removeFixedTime(key: Long) = update { draft ->
        draft.copy(fixedTimes = draft.fixedTimes.filterNot { it.key == key }, error = null)
    }

    fun setFixedTimeMinute(key: Long, minute: Int) = update { draft ->
        draft.copy(
            fixedTimes = draft.fixedTimes.map { item ->
                if (item.key == key) {
                    item.copy(minuteOfDay = minute.coerceIn(0, MINUTES_PER_DAY - 1))
                } else {
                    item
                }
            },
            error = null,
        )
    }

    fun setFixedTimeLabel(key: Long, value: String) = update { draft ->
        draft.copy(
            fixedTimes = draft.fixedTimes.map { item ->
                if (item.key == key) item.copy(label = value) else item
            },
            error = null,
        )
    }

    fun setFixedTimeLead(key: Long, minutes: Int) = update { draft ->
        draft.copy(
            fixedTimes = draft.fixedTimes.map { item ->
                if (item.key == key) {
                    item.copy(leadMinutes = minutes.coerceIn(0, MAX_FIXED_LEAD_MINUTES))
                } else {
                    item
                }
            },
            error = null,
        )
    }

    fun setIntervalEnabled(enabled: Boolean) = update { it.copy(intervalEnabled = enabled, error = null) }

    fun applyInterval(minutes: Int) = update {
        val unit = IntervalUnit.forMinutes(minutes)
        it.copy(intervalValue = (minutes / unit.minutes).toString(), intervalUnit = unit, error = null)
    }

    fun setIntervalUnit(unit: IntervalUnit) = update { it.copy(intervalUnit = unit, error = null) }
    fun setDailyLimit(enabled: Boolean) = update { it.copy(dailyLimit = enabled, error = null) }
    fun setShowElapsed(enabled: Boolean) = update { it.copy(showElapsed = enabled) }

    fun setIntervalValue(value: String) = update {
        val clean = value.replace(',', '.')
        if (clean.length <= 10 && clean.count { c -> c == '.' } <= 1 && clean.all { c -> c.isDigit() || c == '.' }) {
            it.copy(intervalValue = clean, error = null)
        } else it
    }

    fun setIntervalLabel(value: String) = update { it.copy(intervalLabel = value) }

    fun save() {
        val draft = editor.value ?: return
        val goalMinutes = draft.goalMinutes.toIntOrNull()
        if (draft.goalEnabled && (goalMinutes == null || goalMinutes !in GOAL_MINUTES)) {
            update { it.copy(error = "每日时长请填 1–1440 分钟") }
            return
        }
        val intervalMinutes = draft.intervalUnit.toMinutes(draft.intervalValue)
        if (
            draft.intervalEnabled &&
            (intervalMinutes == null || intervalMinutes !in REMINDER_MINUTES)
        ) {
            update { it.copy(error = "间隔应为 5 分钟至 7 天，精确到整分钟") }
            return
        }
        val fixedTimes = if (draft.fixedEnabled) {
            if (draft.fixedTimes.isEmpty()) {
                update { it.copy(error = "请添加提醒时间") }
                return
            }
            val duplicate = draft.fixedTimes
                .groupBy { it.minuteOfDay }
                .entries
                .firstOrNull { it.value.size > 1 }
            if (duplicate != null) {
                update { it.copy(error = "同一个时间只能设置一次") }
                return
            }
            draft.fixedTimes.sortedBy { it.minuteOfDay }.map { item ->
                FixedTimePlan(
                    minuteOfDay = item.minuteOfDay,
                    label = item.label.trim().ifEmpty { draft.categoryName },
                    leadMinutes = item.leadMinutes.coerceIn(0, MAX_FIXED_LEAD_MINUTES),
                )
            }
        } else {
            emptyList()
        }

        val plan = CategoryPlan(
            categoryId = draft.categoryId,
            heatmapEnabled = draft.heatmapEnabled,
            dailyLimit = draft.goalEnabled && draft.dailyLimit,
            showElapsed = draft.showElapsed,
            dailyGoalMinutes = if (draft.goalEnabled) goalMinutes ?: 0 else 0,
            fixedTimes = fixedTimes,
            intervalMinutes = if (draft.intervalEnabled) intervalMinutes else null,
            intervalLabel = draft.intervalLabel.trim().ifEmpty {
                if (draft.intervalEnabled) draft.categoryName else null
            },
        )

        viewModelScope.launch {
            try {
                repository.saveCategoryPlan(plan)
                editor.value = null
            } catch (error: CancellationException) {
                throw error
            } catch (error: BudgetException) {
                update { it.copy(error = error.message) }
            } catch (_: Exception) {
                update { it.copy(error = "保存失败，请重试") }
            }
        }
    }

    private fun CategoryPlanEditor.newFixedTime(): FixedTimeDraft {
        val used = fixedTimes.mapTo(HashSet()) { it.minuteOfDay }
        val preferred = (DEFAULT_FIXED_MINUTE..(22 * 60) step 60)
            .firstOrNull { it !in used }
            ?: (0 until MINUTES_PER_DAY step 30).firstOrNull { it !in used }
            ?: DEFAULT_FIXED_MINUTE
        val key = (fixedTimes.minOfOrNull { it.key } ?: 0L).coerceAtMost(0L) - 1L
        return FixedTimeDraft(
            key = key,
            minuteOfDay = preferred,
            label = "",
            leadMinutes = 0,
        )
    }

    private fun update(transform: (CategoryPlanEditor) -> CategoryPlanEditor) {
        editor.update { current -> current?.let(transform) }
    }

    companion object {
        private const val MINUTES_PER_DAY = 24 * 60
        private const val DEFAULT_GOAL_MINUTES = 60
        private const val DEFAULT_FIXED_MINUTE = 9 * 60
        private const val DEFAULT_INTERVAL_MINUTES = 120
        private const val MAX_FIXED_TIMES = 8
        private const val MAX_FIXED_LEAD_MINUTES = 180

        fun factory(repository: TimeLogRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { CategoryPlanViewModel(repository) }
        }
    }
}
