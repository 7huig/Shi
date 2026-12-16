package io.github.huig7.shi.domain.model

data class Category(
    val id: Long,
    val name: String,
    val parentId: Long?,
    val sortOrder: Int,
    val colorHex: Long,
    val archived: Boolean = false,
    val iconKey: String = "",
)
