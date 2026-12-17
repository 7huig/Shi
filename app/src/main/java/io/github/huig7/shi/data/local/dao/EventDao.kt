package io.github.huig7.shi.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import io.github.huig7.shi.data.local.entity.EventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {
    @Query("SELECT * FROM event ORDER BY startAt ASC, id ASC")
    fun observeAll(): Flow<List<EventEntity>>

    @Query("SELECT * FROM event ORDER BY startAt ASC, id ASC")
    suspend fun getAll(): List<EventEntity>

    @Query("SELECT * FROM event WHERE id = :id")
    suspend fun getById(id: Long): EventEntity?

    @Query("SELECT * FROM event WHERE uuid = :uuid")
    suspend fun getByUuid(uuid: String): EventEntity?

    @Query("SELECT COALESCE(MAX(endAt), 0) FROM event WHERE endAt <= :now")
    suspend fun latestEnd(now: Long): Long

    @Insert
    suspend fun insert(event: EventEntity): Long

    @Insert
    suspend fun insertAll(events: List<EventEntity>)

    @Query("SELECT uuid FROM event WHERE uuid IN (:ids)")
    suspend fun existing(ids: List<String>): List<String>

    @Update
    suspend fun update(event: EventEntity)

    @Query("DELETE FROM event WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM event")
    suspend fun deleteAll()

    @Query("DELETE FROM event WHERE categoryId IN (:categoryIds)")
    suspend fun deleteByCategoryIds(categoryIds: List<Long>): Int

    /** 删除分类时保留记录：把子树内的事件改挂到用户指定的分类。 */
    @Query(
        "UPDATE event SET categoryId = :targetId, updatedAt = :updatedAt " +
            "WHERE categoryId IN (:categoryIds)",
    )
    suspend fun reassignByCategoryIds(
        categoryIds: List<Long>,
        targetId: Long,
        updatedAt: Long,
    ): Int

    @Query("SELECT COUNT(*) FROM event WHERE categoryId IN (:categoryIds)")
    suspend fun countByCategoryIds(categoryIds: List<Long>): Int

    /** 与 [startAt, endAt) 有交集的事件；excludeId 用来排除正在编辑的那条。 */
    @Query(
        "SELECT * FROM event " +
            "WHERE startAt < :endAt AND endAt > :startAt AND id != :excludeId " +
            "ORDER BY startAt ASC, id ASC",
    )
    suspend fun getOverlapping(startAt: Long, endAt: Long, excludeId: Long): List<EventEntity>

    @Query("SELECT * FROM event WHERE startAt < :until AND endAt > :from ORDER BY startAt, id")
    fun range(from: Long, until: Long): Flow<List<EventEntity>>

    @Query("SELECT COUNT(*) FROM event")
    suspend fun count(): Int

    @Query("SELECT MIN(startAt) FROM event")
    fun earliest(): Flow<Long?>

    @Query("SELECT * FROM event WHERE id > :cursor ORDER BY id LIMIT 512")
    suspend fun batch(cursor: Long): List<EventEntity>

    @Query("SELECT categoryId, MAX(endAt) AS lastEnd FROM event WHERE endAt <= :dayStart GROUP BY categoryId")
    fun lastEnds(dayStart: Long): Flow<List<LastEnd>>

    @Query("SELECT * FROM event " + FILTER +
        " ORDER BY CASE WHEN :longest THEN endAt - startAt END DESC, startAt DESC, id DESC LIMIT :limit")
    fun matches(keyword: String, ids: List<Long>, all: Boolean, from: Long, until: Long,
                longest: Boolean, limit: Int): Flow<List<EventEntity>>

    @Query("SELECT COUNT(*) AS count, COALESCE(SUM(endAt - startAt),0) AS millis, " +
        "COALESCE(SUM(MIN(endAt, :until) - MAX(startAt, :from)),0) AS withinMillis FROM event " + FILTER)
    fun totals(keyword: String, ids: List<Long>, all: Boolean, from: Long, until: Long): Flow<SearchTotals>

    companion object {
        const val FILTER = "WHERE startAt < :until AND endAt > :from AND (:all OR categoryId IN (:ids)) " +
            "AND (:keyword = '' OR instr(lower(note), lower(:keyword)) > 0)"
    }
}

data class LastEnd(val categoryId: Long, val lastEnd: Long)
data class SearchTotals(val count: Int = 0, val millis: Long = 0, val withinMillis: Long = 0)
