package io.github.huig7.shi.data.transfer

import io.github.huig7.shi.domain.model.TimeGuess
import io.github.huig7.shi.domain.model.YearWish
import org.json.JSONArray
import org.json.JSONObject

internal fun TimeGuess.json() = JSONObject().put("categoryId", categoryId).put("weekDay", weekDay)
    .put("guessedMinutes", guessedMinutes).put("actualMillis", actualMillis).put("revealedAt", revealedAt)

internal fun YearWish.json() = JSONObject().put("year", year).put("categoryId", categoryId)

internal fun JSONObject.toGuess() = TimeGuess(getLong("categoryId"), getLong("weekDay"),
    getInt("guessedMinutes"), getLong("actualMillis"), getLong("revealedAt"))

internal fun JSONObject.toWish() = YearWish(getInt("year"), getLong("categoryId"))

internal fun <T> JSONObject.rows(key: String, decode: JSONObject.() -> T): List<T> {
    if (!has(key)) return emptyList()
    val rows = getJSONArray(key)
    return List(rows.length()) { rows.getJSONObject(it).decode() }
}
