package io.github.huig7.shi.data.repository

import androidx.room.withTransaction
import io.github.huig7.shi.data.local.AppDatabase
import io.github.huig7.shi.data.local.entity.CategoryEntity
import io.github.huig7.shi.domain.model.CategoryTree
import io.github.huig7.shi.domain.model.ReparentCheck
import io.github.huig7.shi.domain.model.buildCategoryTree
import io.github.huig7.shi.domain.model.checkReparent
import kotlinx.coroutines.flow.map

internal class CategoryRepository(private val database: AppDatabase) {
    private val eventDao = database.eventDao()
    private val categoryDao = database.categoryDao()
    suspend fun createCategory(name: String, parentId: Long?, colorHex: Long, iconKey: String): Long = database.withTransaction {
        checkName(name, parentId)
        val order = categoryDao.maxSortOrder(parentId) + 1
        categoryDao.insert(
            CategoryEntity(
                name = name.trim(),
                parentId = parentId,
                sortOrder = order,
                colorHex = colorHex,
                iconKey = iconKey,
            ),
        )
    }

    private suspend fun checkName(name: String, parentId: Long?, id: Long? = null) {
        require(categoryDao.getSiblings(parentId).none { it.id != id && it.name.trim() == name.trim() }) {
            "同级已有这个名称，请换一个名称（含已归档分类）"
        }
    }

    /**
     * 保存分类编辑：名称、颜色，以及可选的父级调整。
     *
     * 父级变化时复用 [CategoryTree.checkReparent] 的规则（防环、最多 3 层），
     * 通过后挂到新父级末尾；返回 [ReparentCheck.Ok] 表示保存成功。
     */
    suspend fun updateCategory(
        id: Long,
        name: String,
        colorHex: Long,
        parentId: Long?,
        iconKey: String,
    ): ReparentCheck = database.withTransaction {
        val tree = buildCategoryTree(categoryDao.getAll().map { it.toDomain() })
        val node = tree.find(id) ?: return@withTransaction ReparentCheck.NotFound
        if (parentId != node.category.parentId) {
            when (val check = tree.checkReparent(id, parentId)) {
                ReparentCheck.Ok -> Unit
                else -> return@withTransaction check
            }
        }
        val existing = categoryDao.getById(id) ?: return@withTransaction ReparentCheck.NotFound
        if (existing.parentId != parentId || name.trim() != existing.name.trim()) {
            checkName(name, parentId, id)
        }
        val updated = if (parentId == existing.parentId) {
            existing.copy(name = name.trim(), colorHex = colorHex, iconKey = iconKey)
        } else {
            existing.copy(
                name = name.trim(),
                colorHex = colorHex,
                iconKey = iconKey,
                parentId = parentId,
                sortOrder = categoryDao.maxSortOrder(parentId) + 1,
            )
        }
        if (updated.parentId != null && tree.active().roots.all { it.category.id == id }) {
            return@withTransaction ReparentCheck.NotFound
        }
        val previous = if (updated.parentId != existing.parentId) database.budget() else null
        categoryDao.update(updated)
        if (previous != null) database.checkBudget(previous)
        ReparentCheck.Ok
    }

    /**
     * 同级拖动排序：把 [categoryId] 移动到同一个父分类下的 [targetIndex] 位置。
     * 重写这一组兄弟的 sortOrder 为 0..n-1，保证与列表展示顺序一致（列表按 sortOrder, id 排序）。
     */
    suspend fun moveCategory(categoryId: Long, targetIndex: Int) = database.withTransaction {
        val moving = categoryDao.getById(categoryId) ?: return@withTransaction
        val siblings = categoryDao.getSiblings(moving.parentId)
        val from = siblings.indexOfFirst { it.id == categoryId }
        if (from < 0) return@withTransaction
        val to = targetIndex.coerceIn(0, siblings.lastIndex)
        if (to == from) return@withTransaction
        val reordered = siblings.toMutableList().apply {
            removeAt(from)
            add(to, moving)
        }
        reordered.forEachIndexed { index, entity ->
            if (entity.sortOrder != index) {
                categoryDao.update(entity.copy(sortOrder = index))
            }
        }
    }

    suspend fun countEventsInSubtree(categoryId: Long): Int {
        val tree = buildCategoryTree(categoryDao.getAll().map { it.toDomain() })
        val ids = tree.subtreeIds(categoryId)
        return if (ids.isEmpty()) 0 else eventDao.countByCategoryIds(ids)
    }

    /**
     * 删除分类及其子分类。
     *
     * [moveEventsToId] 为 null 时一并删除子树内的事件；非 null 时保留事件并改挂到该分类
     * （根分类删除时由界面让用户选择目标分类）。目标不能落在被删除的子树里。
     *
     * 至少保留一个分类：否则删除后没有分类可记录，且已经没有系统兜底分类。
     * 事件外键是 RESTRICT，必须先处理事件，才能删除分类；子分类由自引用外键 CASCADE 清理。
     */
    suspend fun deleteCategory(
        categoryId: Long,
        moveEventsToId: Long? = null,
    ): CategoryDeletionResult = database.withTransaction {
        val all = categoryDao.getAll().map { it.toDomain() }
        val tree = buildCategoryTree(all)
        tree.find(categoryId) ?: return@withTransaction CategoryDeletionResult.NotFound

        val ids = tree.subtreeIds(categoryId)
        if (ids.size == all.size || tree.active().roots.none { it.category.id !in ids }) return@withTransaction CategoryDeletionResult.LastCategory

        var movedEventCount = 0
        var movedToName: String? = null
        var deletedEventCount = 0
        if (ids.isNotEmpty()) {
            if (moveEventsToId == null) {
                deletedEventCount = eventDao.deleteByCategoryIds(ids)
            } else {
                val targetExists = moveEventsToId !in ids &&
                    categoryDao.getById(moveEventsToId) != null
                if (!targetExists) {
                    return@withTransaction CategoryDeletionResult.InvalidMoveTarget
                }
                movedEventCount = eventDao.reassignByCategoryIds(
                    ids,
                    moveEventsToId,
                    System.currentTimeMillis(),
                )
                movedToName = tree.find(moveEventsToId)?.category?.name
                    ?: categoryDao.getById(moveEventsToId)?.name
            }
        }
        categoryDao.deleteById(categoryId)
        CategoryDeletionResult.Deleted(
            categoryCount = ids.size,
            deletedEventCount = deletedEventCount,
            movedEventCount = movedEventCount,
            movedToName = movedToName,
        )
    }

    suspend fun archive(id: Long, value: Boolean) = database.withTransaction {
        val item = requireNotNull(categoryDao.getById(id))
        val previous = if (!value) database.budget() else null
        categoryDao.update(item.copy(archived = value))
        if (previous != null) database.checkBudget(previous)
        val tree = buildCategoryTree(categoryDao.getAll().map { it.toDomain() })
        require(tree.active().roots.isNotEmpty()) { "请至少保留一个可用的顶层分类" }
    }

}
