package io.github.huig7.shi.domain.model

/** 每个分类每周只记第一次揭晓时的快照。weekDay 为该周周一的 epochDay。 */
data class TimeGuess(
    val categoryId: Long,
    val weekDay: Long,
    val guessedMinutes: Int,
    val actualMillis: Long,
    val revealedAt: Long,
)

data class YearWish(val year: Int, val categoryId: Long)
