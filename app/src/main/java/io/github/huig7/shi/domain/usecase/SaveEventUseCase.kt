package io.github.huig7.shi.domain.usecase

import io.github.huig7.shi.data.repository.TimeLogRepository
import io.github.huig7.shi.domain.OverlapPlan
import io.github.huig7.shi.domain.model.Event
import io.github.huig7.shi.domain.resolveOverlap

internal class SaveEventUseCase(private val repository: TimeLogRepository) {
    data class Request(
        val session: Long,
        val id: Long?,
        val note: String?,
        val startAt: Long,
        val endAt: Long,
        val categoryId: Long,
        val plan: OverlapPlan?,
    )

    suspend fun preview(request: Request, original: Event?): OverlapPlan = with(request) {
        if (original != null && original.startAt == startAt && original.endAt == endAt) return OverlapPlan()
        resolveOverlap(startAt, endAt, repository.getOverlappingEvents(startAt, endAt, id ?: -1L))
    }

    suspend fun commit(request: Request) = with(request) {
        repository.saveEventResolved(id, note, startAt, endAt, categoryId, checkNotNull(plan))
    }
}
