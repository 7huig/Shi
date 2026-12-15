package io.github.huig7.shi.data.repository

import io.github.huig7.shi.data.local.entity.EventEntity

data class UndoSave(val before: List<EventEntity>, val after: List<EventEntity>, val revision: Long)
