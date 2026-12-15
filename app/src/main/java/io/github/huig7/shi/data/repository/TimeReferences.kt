package io.github.huig7.shi.data.repository

import io.github.huig7.shi.domain.TimeReference
import io.github.huig7.shi.domain.referenceOf
import io.github.huig7.shi.domain.referenceStart
import io.github.huig7.shi.util.DateTimeFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn

fun TimeLogRepository.reference(id: Long): Flow<TimeReference> {
    val now = System.currentTimeMillis()
    val zone = DateTimeFormat.zone()
    return combine(categoryTree, range(referenceStart(now, zone), now)) { tree, rows ->
        referenceOf(rows, tree.subtreeIds(id).toSet(), now, zone)
    }.flowOn(Dispatchers.Default)
}
