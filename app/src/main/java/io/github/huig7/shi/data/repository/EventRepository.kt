package io.github.huig7.shi.data.repository

import io.github.huig7.shi.domain.model.SharedBoundary
import androidx.room.withTransaction
import io.github.huig7.shi.data.local.AppDatabase
import io.github.huig7.shi.data.local.entity.EventEntity
import io.github.huig7.shi.domain.OverlapPlan
import io.github.huig7.shi.domain.model.Event
import io.github.huig7.shi.domain.resolveOverlap
import java.util.UUID
import kotlinx.coroutines.flow.map

internal class EventRepository(private val database: AppDatabase, private val revision: java.util.concurrent.atomic.AtomicLong) {
    private val eventDao = database.eventDao()
    private val categoryDao = database.categoryDao()
    suspend fun getEvent(id: Long): Event? = eventDao.getById(id)?.toDomain()

    suspend fun latestEventEnd(now: Long): Long = eventDao.latestEnd(now)


    suspend fun getOverlappingEvents(startAt: Long, endAt: Long, excludeId: Long): List<Event> =
        eventDao.getOverlapping(startAt, endAt, excludeId).map { it.toDomain() }

    /**
     * 保存正在编辑的区间，并按 [plan] 让其它重叠记录让路。
     * 事务内重新查询并比较方案；确认期间发生冲突变化时不写入任何内容。
     */
    suspend fun saveEventResolved(
        id: Long?,
        note: String?,
        startAt: Long,
        endAt: Long,
        categoryId: Long,
        plan: OverlapPlan,
    ): SaveEventResult = database.withTransaction {
        val original = id?.let { eventDao.getById(it) ?: return@withTransaction SaveEventResult.EventNotFound }
        val before = mutableListOf<EventEntity>()
        val after = mutableListOf<EventEntity>()
        suspend fun result(savedId: Long): SaveEventResult.Saved {
            after += checkNotNull(eventDao.getById(savedId))
            return SaveEventResult.Saved(savedId, UndoSave(before, after, revision.get()))
        }
        if (original != null) {
            before += original
            if (original.startAt == startAt && original.endAt == endAt) {
                eventDao.update(original.copy(note = note.cleanNote(), categoryId = categoryId,
                    updatedAt = System.currentTimeMillis()))
                return@withTransaction result(original.id)
            }
        }
        val currentOthers = eventDao.getOverlapping(startAt, endAt, id ?: -1L).map { it.toDomain() }
        if (resolveOverlap(startAt, endAt, currentOthers) != plan) {
            return@withTransaction SaveEventResult.OverlapChanged
        }

        val now = System.currentTimeMillis()
        val cleanNote = note.cleanNote()
        val safeEndAt = endAt.coerceAtLeast(startAt + 60_000L)

        (plan.victims + plan.updates.map { it.event }).forEach {
            before += checkNotNull(eventDao.getById(it.id))
        }
        plan.victims.forEach { victim -> eventDao.deleteById(victim.id) }
        plan.updates.forEach { update ->
            eventDao.getById(update.event.id)?.let { existing ->
                eventDao.update(
                    existing.copy(
                        startAt = update.startAt,
                        endAt = update.endAt,
                        updatedAt = now,
                    ),
                )
            }
        }
        plan.updates.forEach { after += checkNotNull(eventDao.getById(it.event.id)) }
        plan.clones.forEach { clone ->
            val cloneEnd = clone.endAt.coerceAtLeast(clone.startAt + 60_000L)
            val cloneId = eventDao.insert(
                EventEntity(
                    note = clone.note.cleanNote(),
                    startAt = clone.startAt,
                    endAt = cloneEnd,
                    categoryId = clone.categoryId,
                    createdAt = clone.createdAt,
                    updatedAt = now,
                    uuid = UUID.randomUUID().toString(),
                ),
            )
            after += checkNotNull(eventDao.getById(cloneId))
        }

        if (id == null) {
            val newId = eventDao.insert(
                EventEntity(
                    note = cleanNote,
                    startAt = startAt,
                    endAt = safeEndAt,
                    categoryId = categoryId,
                    createdAt = now,
                    updatedAt = now,
                    uuid = UUID.randomUUID().toString(),
                ),
            )
            result(newId)
        } else {
            val existing = eventDao.getById(id)!!
            eventDao.update(
                existing.copy(
                    note = cleanNote,
                    startAt = startAt,
                    endAt = safeEndAt,
                    categoryId = categoryId,
                    updatedAt = now,
                ),
            )
            result(id)
        }
    }

    /** 事务内复核整段区间，拒绝过期手势、新增重叠。 */
    suspend fun moveBoundary(pair: SharedBoundary, time: Long): UndoSave? = database.withTransaction {
        val rows = eventDao.getOverlapping(pair.before.startAt, pair.after.endAt, -1L)
        if (rows.size != 2) return@withTransaction null
        val (a, b) = rows
        if (a.toDomain() != pair.before || b.toDomain() != pair.after) return@withTransaction null
        val current = SharedBoundary.from(pair.before, pair.after)
        if (current?.accepts(time) != true) return@withTransaction null
        val now = System.currentTimeMillis()
        val changed = listOf(a.copy(endAt = time, updatedAt = now), b.copy(startAt = time, updatedAt = now))
        changed.forEach { eventDao.update(it) }
        UndoSave(rows, changed, revision.get())
    }

    suspend fun deleteEvent(id: Long) {
        eventDao.deleteById(id)
    }

    /**
     * 撤销删除：按新 id 重新插入同一条记录。
     *
     * 不重新走重叠裁剪，撤销只应该把用户刚删的那一条原样放回去。
     * 分类若在删除记录之后也被删掉，已经没有「未分类」可以兜底，返回 false 由界面提示撤销失败。
     */
    suspend fun restoreEvent(event: Event): Boolean = database.withTransaction {
        val categoryId = event.categoryId.takeIf { categoryDao.getById(it) != null }
            ?: return@withTransaction false
        if (event.uuid.isNotBlank() && eventDao.getByUuid(event.uuid) != null) return@withTransaction false
        val now = System.currentTimeMillis()
        eventDao.insert(
            EventEntity(
                note = event.note.cleanNote(),
                startAt = event.startAt,
                endAt = event.endAt.coerceAtLeast(event.startAt + 60_000L),
                categoryId = categoryId,
                createdAt = event.createdAt,
                updatedAt = now,
                uuid = event.uuid.ifBlank { UUID.randomUUID().toString() },
            ),
        )
        true
    }

    private fun String?.cleanNote(): String? = this?.trim()?.ifEmpty { null }

    suspend fun undo(change: UndoSave): Boolean = database.withTransaction {
        if (revision.get() != change.revision || change.after.any { eventDao.getById(it.id) != it }) {
            return@withTransaction false
        }
        if (change.before.any { categoryDao.getById(it.categoryId) == null }) return@withTransaction false
        change.after.forEach { eventDao.deleteById(it.id) }
        change.before.forEach { eventDao.insert(it) }
        true
    }

}
