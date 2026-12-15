package io.github.huig7.shi.ui.record

import android.content.SharedPreferences
import androidx.core.content.edit
import io.github.huig7.shi.util.DateTimeFormat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

/** 进行中的预估只是一份本地草稿，不用未来时间创建事件。 */
data class ActivityEstimate(
    val categoryId: Long,
    val startAt: Long,
    val minutes: Int,
    val note: String,
) {
    fun comparison(actual: Long): String {
        val delta = actual - minutes * 60_000L
        val label = when {
            delta == 0L -> "和预想的一样"
            delta > 0 -> "比预想多用了 " + DateTimeFormat.durationText(delta)
            else -> "比预想少用了 " + DateTimeFormat.durationText(abs(delta))
        }
        return "预估 $minutes 分钟 · $label"
    }
}

internal class EstimateBook(private val prefs: SharedPreferences) {
    private val current = MutableStateFlow(
        prefs.getLong("estimate.category", 0L).takeIf { it > 0 }?.let { id ->
            ActivityEstimate(id, prefs.getLong("estimate.start", 0L),
                prefs.getInt("estimate.minutes", 0), prefs.getString("estimate.note", null).orEmpty())
        },
    )
    val pending = current.asStateFlow()

    fun begin(id: Long, minutes: Int, note: String) {
        if (current.value != null || minutes !in 1..1440) return
        val start = System.currentTimeMillis() / 60_000L * 60_000L
        restore(ActivityEstimate(id, start, minutes, note))
    }

    fun restore(estimate: ActivityEstimate) {
        if (current.value != null) return
        prefs.edit {
            putLong("estimate.category", estimate.categoryId)
            putLong("estimate.start", estimate.startAt)
            putInt("estimate.minutes", estimate.minutes)
            putString("estimate.note", estimate.note)
        }
        current.value = estimate
    }

    fun clear(estimate: ActivityEstimate) {
        if (current.value != estimate) return
        prefs.edit {
            remove("estimate.category")
            remove("estimate.start")
            remove("estimate.minutes")
            remove("estimate.note")
        }
        current.value = null
    }
}
