package io.github.huig7.shi.data.repository

import androidx.room.withTransaction
import io.github.huig7.shi.data.local.AppDatabase
import io.github.huig7.shi.data.local.entity.CategoryEntity
import io.github.huig7.shi.data.local.entity.EventEntity
import io.github.huig7.shi.domain.model.ExportedCategory
import io.github.huig7.shi.domain.model.ExportedEvent
import io.github.huig7.shi.domain.model.ImportMode
import io.github.huig7.shi.domain.model.LedgerSnapshot
import io.github.huig7.shi.domain.model.legacyIdentity
import io.github.huig7.shi.domain.model.legacyUuid
import io.github.huig7.shi.data.local.GuessRow
import io.github.huig7.shi.data.local.WishRow
import kotlinx.coroutines.flow.first

data class RestoreCounts(val inserted: Int, val skippedPlans: Int)

internal class BackupRepository(private val database: AppDatabase, private val revision: java.util.concurrent.atomic.AtomicLong) {
    private val eventDao = database.eventDao()
    private val categoryDao = database.categoryDao()
    private val plans = PlanRepository(database)
    private val review = database.reviewDao()

    private suspend fun restoreReview(snapshot: LedgerSnapshot, ids: Map<Long, Long>) {
        snapshot.guesses.forEach { review.add(GuessRow(it.copy(categoryId = ids.getValue(it.categoryId)))) }
        snapshot.wishes.forEach { review.merge(WishRow(it.copy(categoryId = ids.getValue(it.categoryId)))) }
    }

    suspend fun snapshot(): LedgerSnapshot = database.withTransaction {
        LedgerSnapshot(
            exportedAt = System.currentTimeMillis(),
            categories = categoryDao.getAll().map { it.toExport() },
            events = eventDao.getAll().map { it.toExport() },
            plans = plans.exportAll(),
            guesses = review.guesses().first(),
            wishes = review.wishes().first(),
        )
    }

    /**
     * 导入数据。[ImportMode.REPLACE] 先清空再写入；[ImportMode.MERGE] 保留现有数据，
     * 同名同父的分类复用，其余分类新建，事件按旧分类 ID 映射到新分类。
     */
    suspend fun restore(snapshot: LedgerSnapshot, mode: ImportMode, beforeReplace: (suspend () -> Unit)? = null) = database.withTransaction {
        validateSnapshot(snapshot)
        val previousCount = if (mode == ImportMode.MERGE) eventDao.count() else 0
        if (mode == ImportMode.REPLACE) beforeReplace?.invoke()
        val plansWritten = when (mode) {
            ImportMode.REPLACE -> restoreReplace(snapshot)
            ImportMode.MERGE -> {
                val previous = database.budget()
                restoreMerge(snapshot).also { database.checkBudget(previous) }
            }
        }
        revision.incrementAndGet()
        RestoreCounts(eventDao.count() - previousCount, snapshot.plans.size - plansWritten)
    }

    private suspend fun restoreReplace(snapshot: LedgerSnapshot): Int {
        eventDao.deleteAll()
        plans.deleteAll()
        categoryDao.deleteAll()

        // 旧备份可能带着空的系统「未分类」，不再恢复它；被事件引用的系统分类则保留为普通分类。
        val usedCategoryIds = snapshot.events.mapTo(HashSet()) { it.categoryId }
        snapshot.guesses.mapTo(usedCategoryIds) { it.categoryId }
        snapshot.wishes.mapTo(usedCategoryIds) { it.categoryId }
        val idMap = mutableMapOf<Long, Long>()
        orderByDepth(snapshot.categories).forEach { category ->
            if (category.isSystem && category.id !in usedCategoryIds) return@forEach
            val parentNewId = category.parentId?.let(idMap::get)
            val entity = CategoryEntity(
                id = category.id.coerceAtLeast(0L),
                name = category.name.trim(),
                parentId = parentNewId,
                sortOrder = category.sortOrder,
                colorHex = category.colorHex,
                iconKey = category.iconKey,
                isSystem = false,
                archived = category.archived,
            )
            val newId = categoryDao.insert(entity)
            idMap[category.id] = newId
        }
        insertImportedEvents(snapshot.events, idMap, skipExisting = false)
        restoreReview(snapshot, idMap)
        return plans.restore(snapshot.plans, idMap, overwrite = true)
    }

    suspend fun mergeConflict(snapshot: LedgerSnapshot): String? =
        mergeConflict(snapshot, categoryDao.getAll())

    // 旧备份可以有同名兄弟节点。比较整条路径，避免把不同父级下的同名分类误报为冲突。
    private fun mergeConflict(snapshot: LedgerSnapshot, local: List<CategoryEntity>): String? {
        fun paths(rows: List<ExportedCategory>): List<List<String>> {
            val byId = rows.associateBy { it.id }
            return rows.map { row ->
                generateSequence(row) { it.parentId?.let(byId::get) }
                    .map { it.name.trim() }.toList().asReversed()
            }
        }
        val incoming = paths(snapshot.categories).groupingBy { it }.eachCount()
        val existing = paths(local.map { it.toExport() }).groupingBy { it }.eachCount()
        for ((path, count) in incoming) {
            val location = when {
                count > 1 -> "备份"
                (existing[path] ?: 0) > 1 -> "本机"
                else -> continue
            }
            return "${location}中有多个「${path.joinToString(" / ")}」。请先在${if (location == "备份") "原设备" else "本机"}修改重名分类，再合并。"
        }
        return null
    }

    private suspend fun restoreMerge(snapshot: LedgerSnapshot): Int {
        val existing = categoryDao.getAll().toMutableList()
        mergeConflict(snapshot, existing)?.let { throw IllegalArgumentException(it) }
        val usedCategoryIds = snapshot.events.mapTo(HashSet()) { it.categoryId }
        snapshot.guesses.mapTo(usedCategoryIds) { it.categoryId }
        snapshot.wishes.mapTo(usedCategoryIds) { it.categoryId }
        val idMap = mutableMapOf<Long, Long>()

        orderByDepth(snapshot.categories).forEach { category ->
            if (category.isSystem && category.id !in usedCategoryIds) return@forEach
            val parentNewId = category.parentId?.let(idMap::get)
            val reused = existing.firstOrNull {
                it.name == category.name.trim() && it.parentId == parentNewId
            }
            if (reused != null) {
                idMap[category.id] = reused.id
            } else {
                val newId = categoryDao.insert(
                    CategoryEntity(
                        name = category.name.trim(),
                        parentId = parentNewId,
                        sortOrder = category.sortOrder,
                        colorHex = category.colorHex,
                        iconKey = category.iconKey,
                        isSystem = false,
                        archived = category.archived,
                    ),
                )
                idMap[category.id] = newId
                existing.add(
                    CategoryEntity(
                        id = newId,
                        name = category.name.trim(),
                        parentId = parentNewId,
                        sortOrder = category.sortOrder,
                        colorHex = category.colorHex,
                        iconKey = category.iconKey,
                        isSystem = false,
                        archived = category.archived,
                    ),
                )
            }
        }
        insertImportedEvents(snapshot.events, idMap, skipExisting = true)
        // 合并只补上缺少的计划，已有计划以本机为准。
        restoreReview(snapshot, idMap)
        return plans.restore(snapshot.plans, idMap, overwrite = false)
    }

    private suspend fun insertImportedEvents(
        events: List<ExportedEvent>,
        idMap: Map<Long, Long>,
        skipExisting: Boolean,
    ) {
        val legacyOccurrences = mutableMapOf<String, Int>()
        for (page in events.asSequence().chunked(512)) {
            val rows = page.map { event ->
                // 正常导出的备份一定包含事件引用的分类；缺失说明文件不完整，宁可整次导入回滚也不静默改分类。
                val categoryId = idMap[event.categoryId]
                    ?: throw IllegalArgumentException("备份文件缺少事件对应的分类")
                val uuid = event.uuid?.takeIf { it.isNotBlank() } ?: run {
                    val identity = event.legacyIdentity()
                    val occurrence = legacyOccurrences[identity] ?: 0
                    legacyOccurrences[identity] = occurrence + 1
                    event.legacyUuid(occurrence)
                }
                val startAt = event.startAt
                val endAt = event.endAt.coerceAtLeast(startAt + 60_000L)
                EventEntity(
                    note = event.note.cleanNote(),
                    startAt = startAt,
                    endAt = endAt,
                    categoryId = categoryId,
                    createdAt = event.createdAt,
                    updatedAt = event.updatedAt,
                    uuid = uuid,
                )
            }
            val existing = if (skipExisting) eventDao.existing(rows.map { it.uuid }).toSet() else emptySet()
            eventDao.insertAll(rows.filterNot { it.uuid in existing })
        }
    }

    /** 父分类先于子分类插入，避免外键失败；异常数据里的环按根处理。 */
    private fun orderByDepth(categories: List<ExportedCategory>): List<ExportedCategory> {
        val byId = categories.associateBy { it.id }
        val depths = mutableMapOf<Long, Int>()

        fun depthOf(id: Long, visiting: MutableSet<Long>): Int {
            depths[id]?.let { return it }
            if (!visiting.add(id)) return 0
            val parentId = byId[id]?.parentId
            val depth = if (parentId == null || parentId !in byId) {
                0
            } else {
                depthOf(parentId, visiting) + 1
            }
            depths[id] = depth
            return depth
        }

        return categories.sortedBy { depthOf(it.id, mutableSetOf()) }
    }

    private fun String?.cleanNote(): String? = this?.trim()?.ifEmpty { null }

    suspend fun export(writer: java.io.Writer, digest: java.security.MessageDigest? = null) = database.withTransaction {
        val metadata = LedgerSnapshot(System.currentTimeMillis(), categoryDao.getAll().map { it.toExport() },
            emptyList(), plans.exportAll(), review.guesses().first(), review.wishes().first())
        io.github.huig7.shi.data.transfer.BackupStream.write(writer, metadata, digest) { cursor ->
            eventDao.batch(cursor).map { it.id to it.toExport() }
        }
    }

}
