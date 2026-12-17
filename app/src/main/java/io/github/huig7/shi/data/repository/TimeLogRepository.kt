package io.github.huig7.shi.data.repository

import io.github.huig7.shi.domain.model.SharedBoundary
import io.github.huig7.shi.data.local.AppDatabase
import io.github.huig7.shi.data.local.GuessRow
import io.github.huig7.shi.data.local.WishRow
import io.github.huig7.shi.domain.model.TimeGuess
import io.github.huig7.shi.domain.model.YearWish
import io.github.huig7.shi.data.local.entity.EventEntity
import io.github.huig7.shi.domain.OverlapPlan
import io.github.huig7.shi.domain.model.CategoryTree
import io.github.huig7.shi.domain.model.ImportMode
import io.github.huig7.shi.domain.model.LedgerSnapshot
import io.github.huig7.shi.domain.model.TimelineEvent
import io.github.huig7.shi.domain.model.buildCategoryTree
import io.github.huig7.shi.domain.plan.CategoryPlan
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class TimeLogRepository(private val database: AppDatabase, private val scope: CoroutineScope? = null) {
    private val categoryDao = database.categoryDao()
    private val eventDao = database.eventDao()
    private val plans = PlanRepository(database)

    private val revision = java.util.concurrent.atomic.AtomicLong()
    private val events = EventRepository(database, revision)
    private val groups = CategoryRepository(database)
    private val backups = BackupRepository(database, revision)
    private val searches = SearchRepository(database)

    private fun <T> Flow<T>.shared(): Flow<T> = if (scope == null) this else
        flowOn(Dispatchers.Default).shareIn(scope, SharingStarted.WhileSubscribed(5000, 0), replay = 1)

    val clock = flow {
        while (true) {
            val now = System.currentTimeMillis()
            emit(now)
            delay(60_000 - now % 60_000)
        }
    }.shared()

    val categories = categoryDao.observeAll().map { list -> list.map { it.toDomain() } }
    val categoryTree = categories.map(::buildCategoryTree).shared()
    val categoryPlans = plans.plans.shared()
    private val review = database.reviewDao()
    val guesses = review.guesses()
    val wishes = review.wishes()
    suspend fun addGuess(guess: TimeGuess) = review.add(GuessRow(guess)) != -1L
    suspend fun clearGuesses() = review.clearGuesses()
    suspend fun setWish(year: Int, id: Long?) {
        if (id == null) review.removeWish(year) else review.save(WishRow(YearWish(year, id)))
    }
    val earliest = eventDao.earliest()

    fun lastEnds(dayStart: Long) = eventDao.lastEnds(dayStart).map { rows ->
        rows.associate { it.categoryId to it.lastEnd }
    }

    fun range(from: Long, until: Long) = combine(eventDao.range(from, until), categoryTree) { list, tree ->
        list.toTimeline(tree)
    }
    val timeline = range(Long.MIN_VALUE, Long.MAX_VALUE)

    fun searchEvents(query: String, categoryId: Long? = null) =
        search(SearchFilter(query, categoryId, limit = Int.MAX_VALUE)).map { it.events }

    fun search(filter: SearchFilter) = searches.search(filter, categoryTree)
    suspend fun getCategoryPlan(categoryId: Long): CategoryPlan? = plans.get(categoryId)

    suspend fun saveCategoryPlan(
        plan: CategoryPlan,
        now: Long = System.currentTimeMillis(),
    ): CategoryPlan = plans.save(plan, now)

    suspend fun getEvent(id: Long) = events.getEvent(id)
    suspend fun latestEventEnd(now: Long) = events.latestEventEnd(now)
    suspend fun getOverlappingEvents(startAt: Long, endAt: Long, excludeId: Long) = events.getOverlappingEvents(startAt, endAt, excludeId)
    suspend fun saveEventResolved(
        id: Long?,
        note: String?,
        startAt: Long,
        endAt: Long,
        categoryId: Long,
        plan: OverlapPlan,
    ) = events.saveEventResolved(id, note, startAt, endAt, categoryId, plan)
    suspend fun moveBoundary(pair: SharedBoundary, time: Long) = events.moveBoundary(pair, time)
    suspend fun deleteEvent(id: Long) = events.deleteEvent(id)
    fun canUndo(change: UndoSave) = revision.get() == change.revision
    suspend fun undo(change: UndoSave) = events.undo(change)
    suspend fun createCategory(name: String, parentId: Long?, colorHex: Long, iconKey: String = "") =
        groups.createCategory(name, parentId, colorHex, iconKey)
    suspend fun updateCategory(
        id: Long,
        name: String,
        colorHex: Long,
        parentId: Long?,
        iconKey: String = "",
    ) = groups.updateCategory(id, name, colorHex, parentId, iconKey)
    suspend fun moveCategory(categoryId: Long, targetIndex: Int) = groups.moveCategory(categoryId, targetIndex)
    suspend fun countEventsInSubtree(categoryId: Long) = groups.countEventsInSubtree(categoryId)
    suspend fun deleteCategory(
        categoryId: Long,
        moveEventsToId: Long? = null,
    ) = groups.deleteCategory(categoryId, moveEventsToId)
    suspend fun archive(id: Long, value: Boolean) = groups.archive(id, value)
    suspend fun mergeConflict(snapshot: LedgerSnapshot) = backups.mergeConflict(snapshot)
    suspend fun snapshot() = backups.snapshot()
    suspend fun restore(snapshot: LedgerSnapshot, mode: ImportMode, beforeReplace: (suspend () -> Unit)? = null) = backups.restore(snapshot, mode, beforeReplace)
    suspend fun export(writer: java.io.Writer, digest: java.security.MessageDigest? = null) = backups.export(writer, digest)
}

internal fun List<EventEntity>.toTimeline(tree: CategoryTree): List<TimelineEvent> =
        map { entity ->
            val event = entity.toDomain()
            TimelineEvent(
                event = event,
                categoryPath = tree.pathOf(event.categoryId),
                iconKey = tree.iconFor(event.categoryId),
                categoryColor = tree.find(event.categoryId)?.category?.colorHex ?: 0xFF9AA29A,
            )
        }
