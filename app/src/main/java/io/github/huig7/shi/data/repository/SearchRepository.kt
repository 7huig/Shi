package io.github.huig7.shi.data.repository

import io.github.huig7.shi.data.local.AppDatabase
import io.github.huig7.shi.data.local.dao.SearchTotals
import io.github.huig7.shi.domain.model.*
import kotlinx.coroutines.flow.*

data class SearchFilter(
    val query: String = "",
    val category: Long? = null,
    val from: Long = Long.MIN_VALUE,
    val until: Long = Long.MAX_VALUE,
    val longest: Boolean = false,
    val limit: Int = 60,
) {
    val empty get() = query.isBlank() && category == null && from == Long.MIN_VALUE
}

data class SearchPage(
    val events: List<TimelineEvent> = emptyList(),
    val totals: SearchTotals = SearchTotals(),
    val loading: Boolean = false,
)

internal class SearchRepository(db: AppDatabase) {
    private val dao = db.eventDao()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun search(filter: SearchFilter, trees: Flow<CategoryTree>): Flow<SearchPage> {
        if (filter.empty) return flowOf(SearchPage())
        return trees.flatMapLatest { tree ->
            val ids = filter.category?.let(tree::subtreeIds).orEmpty()
            val all = filter.category == null
            val keyword = filter.query.trim()
            combine(
                dao.matches(keyword, ids, all, filter.from, filter.until, filter.longest, filter.limit),
                dao.totals(keyword, ids, all, filter.from, filter.until),
            ) { events, totals -> SearchPage(events.toTimeline(tree), totals) }
        }
    }
}
