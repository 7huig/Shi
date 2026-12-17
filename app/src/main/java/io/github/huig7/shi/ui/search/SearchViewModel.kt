package io.github.huig7.shi.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.huig7.shi.data.repository.SearchFilter
import io.github.huig7.shi.domain.StatsMode
import io.github.huig7.shi.domain.StatsWindow
import io.github.huig7.shi.domain.StatsWindows
import io.github.huig7.shi.data.repository.TimeLogRepository
import io.github.huig7.shi.domain.model.CategoryTree
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*

internal data class SearchControls(
    val filter: SearchFilter = SearchFilter(),
    val window: StatsWindow? = null,
) {
    companion object {
        fun forStatistics(window: StatsWindow, categoryId: Long) =
            SearchControls(SearchFilter(category = categoryId)).within(window)
    }

    fun within(range: StatsWindow?) = copy(
        window = range,
        filter = filter.copy(
            from = range?.startAt ?: Long.MIN_VALUE,
            until = range?.endAt ?: Long.MAX_VALUE,
            limit = 60,
        ),
    )
}

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModel(private val repository: TimeLogRepository) : ViewModel() {
    /** 筛选弹窗需要的分类树；与数据库保持同步，分类改名 / 删除后立即反映。 */
    val categoryTree: Flow<CategoryTree> = repository.categoryTree

    private val controls = MutableStateFlow(SearchControls())
    internal val state = controls.asStateFlow()

    // 输入时保留上一页，避免每次击键都清空再重绘整页。
    val page = controls.map { it.filter }.distinctUntilChanged().flatMapLatest { filter ->
        flow {
            if (filter.limit <= 60 && filter.query.isNotBlank()) kotlinx.coroutines.delay(SEARCH_DEBOUNCE_MILLIS)
            emitAll(repository.search(filter))
        }
    }.flowOn(kotlinx.coroutines.Dispatchers.Default)

    fun clearFilters() { controls.value = SearchControls() }

    fun openStatistics(window: StatsWindow, categoryId: Long) {
        controls.value = SearchControls.forStatistics(window, categoryId)
    }

    private fun updateFilter(change: (SearchFilter) -> SearchFilter) {
        controls.update { it.copy(filter = change(it.filter)) }
    }

    fun onQueryChange(value: String) = updateFilter { it.copy(query = value, limit = 60) }
    fun onCategorySelected(categoryId: Long?) = updateFilter { it.copy(category = categoryId, limit = 60) }
    fun sort() = updateFilter { it.copy(longest = !it.longest, limit = 60) }
    fun more() = updateFilter { it.copy(limit = it.limit + 60) }

    fun selectMode(mode: StatsMode?) {
        val zone = ZoneId.systemDefault()
        controls.update { c -> c.within(mode?.let { StatsWindows.of(it, LocalDate.now(zone), zone) }) }
    }

    fun dates(first: LocalDate, last: LocalDate) {
        controls.update { it.within(StatsWindows.custom(first, last, ZoneId.systemDefault())) }
    }

    fun shift(steps: Int) {
        controls.update {
            val target = StatsWindows.shift(it.window ?: return@update it, steps, ZoneId.systemDefault())
            if (target.startAt > System.currentTimeMillis()) it else it.within(target)
        }
    }

    companion object {
        private const val SEARCH_DEBOUNCE_MILLIS = 250L

        fun factory(repository: TimeLogRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { SearchViewModel(repository) }
        }
    }
}
