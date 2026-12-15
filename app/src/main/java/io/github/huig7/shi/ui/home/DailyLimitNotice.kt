package io.github.huig7.shi.ui.home

import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import io.github.huig7.shi.domain.plan.PlanPrompt
import io.github.huig7.shi.util.DateTimeFormat
import java.time.LocalDate

internal fun unreportedLimits(prompts: List<PlanPrompt>, day: String, reported: Set<String>) =
    prompts.filter { it.dailyLimit && it.due && DateTimeFormat.isoDate(it.nowMillis) == day &&
        it.categoryId.toString() !in reported }

// 不占用保存后带撤销操作的 Snackbar，也不申请系统通知权限。
@Composable
internal fun DailyLimitNotice(prompts: List<PlanPrompt>) {
    val context = LocalContext.current
    val day = LocalDate.now(DateTimeFormat.zone()).toString()
    LaunchedEffect(prompts, day) {
        val prefs = context.getSharedPreferences("daily_limits", Context.MODE_PRIVATE)
        val reported = if (prefs.getString("date", null) == day) {
            prefs.getStringSet("ids", emptySet()).orEmpty()
        } else emptySet()
        val fresh = unreportedLimits(prompts, day, reported)
        if (fresh.isEmpty()) return@LaunchedEffect
        val label = if (fresh.size == 1) "「${fresh.first().categoryName}」" else "${fresh.size} 个分类"
        Toast.makeText(context, "${label}已超过今日时长上限", Toast.LENGTH_LONG).show()
        prefs.edit {
            putString("date", day)
            putStringSet("ids", reported + fresh.map { it.categoryId.toString() })
        }
    }
}
