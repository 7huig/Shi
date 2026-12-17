package io.github.huig7.shi.ui.record

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.huig7.shi.util.DateTimeFormat

@Composable
internal fun DeleteRecordDialog(
    description: String? = null,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("删除这段记录？") },
        text = {
            Column {
                description?.let { Text(it) }
                Text("删除后，可在底部提示条中撤销。")
            }
        },
        confirmButton = {
            TextButton(onClick = onDelete) {
                Text("删除", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        },
    )
}

@Composable
internal fun DiscardChangesDialog(
    onDiscard: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("放弃未保存修改？") },
        text = { Text("这次修改还没有保存，关闭后将无法恢复。") },
        confirmButton = {
            TextButton(onClick = onDiscard) {
                Text("放弃修改", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("继续编辑")
            }
        },
    )
}

/** 保存会整段覆盖已有记录时的确认框：逐条列出会被删掉的记录。 */
@Composable
internal fun OverlapConfirmDialog(
    categoryPath: (Long) -> String,
    plan: io.github.huig7.shi.domain.OverlapPlan,
    isSaving: Boolean,
    errorMessage: String?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    fun entry(id: Long, from: Long, to: Long): String {
        val date = if (DateTimeFormat.isoDate(from) == DateTimeFormat.isoDate(to)) {
            DateTimeFormat.isoDate(from) + " "
        } else ""
        return categoryPath(id) + " · " + date + DateTimeFormat.rangeText(from, to)
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text("时间重叠") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("删除 ${plan.victims.size} 条，调整 ${plan.updates.size} 条，拆出 ${plan.clones.size} 条")
                plan.updates.forEach {
                    Text(entry(it.event.categoryId, it.event.startAt, it.event.endAt) + " → " +
                        DateTimeFormat.rangeText(it.startAt, it.endAt))
                }
                plan.clones.forEach { Text("拆出 " + entry(it.categoryId, it.startAt, it.endAt)) }
                plan.victims.forEach { victim ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "删除 " + entry(victim.categoryId, victim.startAt, victim.endAt),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    victim.note?.let { note ->
                        Text(
                            text = note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                errorMessage?.let { message ->
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !isSaving) {
                Text("仍要保存", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) { Text("取消") }
        },
    )
}
