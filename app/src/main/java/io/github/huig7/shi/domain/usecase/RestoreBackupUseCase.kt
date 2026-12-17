package io.github.huig7.shi.domain.usecase

import io.github.huig7.shi.data.repository.TimeLogRepository
import io.github.huig7.shi.domain.model.ImportMode
import io.github.huig7.shi.domain.model.LedgerSnapshot

internal class RestoreBackupUseCase(private val repository: TimeLogRepository) {
    data class Result(val inserted: Int, val skipped: Int, val skippedPlans: Int)

    suspend operator fun invoke(snapshot: LedgerSnapshot, mode: ImportMode, retainCurrent: suspend () -> Unit): Result {
        val written = repository.restore(snapshot, mode, retainCurrent)
        return Result(written.inserted, snapshot.events.size - written.inserted, written.skippedPlans)
    }
}
