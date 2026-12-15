package io.github.huig7.shi.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.huig7.shi.data.repository.SearchFilter
import io.github.huig7.shi.data.repository.SearchPage
import io.github.huig7.shi.data.repository.TimeLogRepository
import io.github.huig7.shi.domain.model.CategoryTree
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchViewModel(private val repository: TimeLogRepository) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    /** 分类筛选；null 表示全部分类，否则包含所选分类的整棵子树。 */
    private val _selectedCategoryId = MutableStateFlow<Long?>(null)
    val selectedCategoryId: StateFlow<Long?> = _selectedCategoryId.asStateFlow()

    /** 筛选弹窗需要的分类树；与数据库保持同步，分类改名 / 删除后立即反映。 */
    val categoryTree: StateFlow<CategoryTree> = repository.categoryTree.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CategoryTree(),
    )

    private val filters = MutableStateFlow(SearchFilter())
    val filter = filters.asStateFlow()

    val page = filters.flatMapLatest { filter ->
        flow {
            if (!filter.empty) {
                if (filter.limit <= 60) emit(SearchPage(loading = true))
                if (filter.limit <= 60 && filter.query.isNotBlank()) kotlinx.coroutines.delay(250)
            }
            emitAll(repository.search(filter))
        }
    }.flowOn(kotlinx.coroutines.Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SearchPage())

    fun onQueryChange(value: String) {
        _query.value = value
        filters.update { it.copy(query = value, limit = 60) }
    }

    fun onCategorySelected(categoryId: Long?) {
        _selectedCategoryId.value = categoryId
        filters.update { it.copy(category = categoryId, limit = 60) }
    }

    fun dates(first: LocalDate?, last: LocalDate?) {
        val zone = ZoneId.systemDefault()
        filters.update {
            it.copy(from = first?.atStartOfDay(zone)?.toInstant()?.toEpochMilli() ?: Long.MIN_VALUE,
                until = last?.plusDays(1)?.atStartOfDay(zone)?.toInstant()?.toEpochMilli() ?: Long.MAX_VALUE,
                limit = 60)
        }
    }

    fun sort() { filters.update { it.copy(longest = !it.longest, limit = 60) } }
    fun more() { filters.update { it.copy(limit = it.limit + 60) } }

    companion object {
        private const val SEARCH_DEBOUNCE_MILLIS = 250L

        fun factory(repository: TimeLogRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { SearchViewModel(repository) }
        }
    }
}
