package io.github.huig7.shi.ui.record

import io.github.huig7.shi.domain.model.CategoryTree
import io.github.huig7.shi.domain.model.Event
import io.github.huig7.shi.util.DateTimeFormat
import java.time.LocalDate
import java.time.LocalTime

data class RecordUiState(
    val isEditing: Boolean = false,
    val eventId: Long? = null,
    val isGapFill: Boolean = false,
    val estimate: ActivityEstimate? = null,
    val note: String = "",
    val startDate: LocalDate = LocalDate.now(DateTimeFormat.zone()),
    val startTime: LocalTime = LocalTime.now(DateTimeFormat.zone()).withSecond(0).withNano(0),
    val endDate: LocalDate = LocalDate.now(DateTimeFormat.zone()),
    val endTime: LocalTime = LocalTime.now(DateTimeFormat.zone()).withSecond(0).withNano(0),
    val tree: CategoryTree = CategoryTree(),
    val selectedCategoryId: Long? = null,
    val timeError: Boolean = false,
    val isLoading: Boolean = false,
    val isReady: Boolean = false,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val errorMessage: String? = null,
    val isDirty: Boolean = false,
    val timeDirty: Boolean = false,
    val conflicts: Int = 0,
    val pendingPlan: io.github.huig7.shi.domain.OverlapPlan? = null,
    val pendingOverwrite: List<Event> = emptyList(),
) {
    val presentable get() = !isLoading && (isReady || errorMessage != null)
}
