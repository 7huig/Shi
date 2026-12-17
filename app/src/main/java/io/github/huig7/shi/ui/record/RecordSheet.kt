package io.github.huig7.shi.ui.record

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.huig7.shi.ui.common.DatePickerSheet
import io.github.huig7.shi.util.DateTimeFormat
import java.time.LocalDate
import java.time.LocalTime

private enum class PickerTarget { StartDate, StartTime, EndDate, EndTime }

@Composable
fun RecordSheet(
    state: RecordUiState,
    onDismiss: () -> Unit,
    onNoteChange: (String) -> Unit,
    onCategorySelected: (Long) -> Unit,
    onStartDateSelected: (LocalDate) -> Unit,
    onStartTimeSelected: (LocalTime) -> Unit,
    onEndDateSelected: (LocalDate) -> Unit,
    onEndTimeSelected: (LocalTime) -> Unit,
    canEstimate: Boolean,
    onBeginEstimate: (Int) -> Unit,
    onSeparateRecord: () -> Unit,
    onSave: () -> Unit,
    onRange: (Long, Long) -> Unit,
    onDelete: () -> Unit,
    onConfirmOverwrite: () -> Unit,
    onCancelOverwrite: () -> Unit,
) {
    var picker by remember { mutableStateOf<PickerTarget?>(null) }
    var showDiscardConfirmation by rememberSaveable { mutableStateOf(false) }
    var showDeleteConfirmation by rememberSaveable { mutableStateOf(false) }
    val requestDismiss = {
        if (!state.isSaving) {
            if (state.isDirty) showDiscardConfirmation = true else onDismiss()
        }
    }
    BackHandler { requestDismiss() }
    // 在数据就绪前保持来源页画面，避免默认草稿和加载页依次闪过。
    if (!state.presentable) {
        var slow by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            delay(350)
            slow = true
        }
        Surface(Modifier.fillMaxSize(), color = Color.Transparent) {
            Box(contentAlignment = Alignment.Center) {
                if (slow) CircularProgressIndicator()
            }
        }
        return
    }
    val controls = remember { EditorControls() }
    val startAt = DateTimeFormat.toEpochMillis(state.startDate, state.startTime)
    val endAt = DateTimeFormat.toEpochMillis(state.endDate, state.endTime)
    val invalidRange = endAt <= startAt && (!state.isEditing || state.timeDirty)
    val durationLabel = if (endAt > startAt) {
        "共 ${DateTimeFormat.durationText(endAt - startAt)}"
    } else {
        null
    }
    val title = if (state.isEditing) "编辑记录" else "记录这段时间"

    Surface(Modifier.fillMaxSize().recordSwipe(controls, requestDismiss), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                // 常规竖屏只滚动分类列。横屏、键盘和放大字体时保留完整操作路径。
                val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
                val fallback = maxHeight < 446.dp + 156.dp * (scale - 1f)
                val compact = maxHeight < 600.dp
                val body = if (fallback) Modifier.verticalScroll(rememberScrollState()) else Modifier
                Column(body.padding(horizontal = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (state.isEditing && state.isReady) {
                            IconButton(onClick = { showDeleteConfirmation = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "删除记录",
                                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                )
                            }
                        }
                        IconButton(onClick = requestDismiss) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "关闭",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Spacer(Modifier.height(if (compact) 0.dp else 8.dp))
                    RecordTimes(state, startAt, endAt, durationLabel,
                        { picker = PickerTarget.StartDate }, { picker = PickerTarget.EndDate },
                        { picker = PickerTarget.StartTime }, { picker = PickerTarget.EndTime },
                        onRange, controls, compact)
                    state.estimate?.let { estimate ->
                        val text = when {
                            estimate.categoryId != state.selectedCategoryId -> "分类已变更，原预估会保留"
                            invalidRange -> "预估 ${estimate.minutes} 分钟 · 结束时将滑条拉到最右侧"
                            else -> estimate.comparison(endAt - startAt)
                        }
                        Text(text, style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp).align(Alignment.End))
                    }
                    if (state.conflicts > 0) Text("与 ${state.conflicts} 条记录重叠，保存前可预览调整",
                        color = MaterialTheme.colorScheme.tertiary)
                    if (state.timeError || (invalidRange && (state.estimate == null || state.timeDirty))) {
                        Text(
                            text = "结束时间需要晚于开始时间",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    state.errorMessage?.let { message ->
                        Text(
                            text = message,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }

                    Spacer(Modifier.height(if (compact) 6.dp else 12.dp))
                    CategoryCascadePicker(state.tree, state.selectedCategoryId, onCategorySelected,
                        if (fallback) Modifier.height(230.dp) else Modifier.weight(1f))
                    Spacer(Modifier.height(if (compact) 6.dp else 12.dp))
                    OutlinedTextField(
                        value = state.note,
                        onValueChange = onNoteChange,
                        modifier = Modifier.fillMaxWidth().onGloballyPositioned { controls.note = it.boundsInRoot() },
                        placeholder = {
                            Text("添加备注", style = MaterialTheme.typography.bodyMedium)
                        },
                        minLines = 1,
                        maxLines = if (compact && !fallback) 1 else 3,
                        shape = RoundedCornerShape(14.dp),
                        textStyle = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(if (compact) 4.dp else 10.dp))
                }

            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    when {
                        state.estimate != null && !state.isDirty ->
                            TextButton(onClick = onSeparateRecord, enabled = !state.isSaving) { Text("新建记录") }
                        canEstimate && !state.isEditing && !state.isGapFill -> EstimateButton(state, onBeginEstimate)
                        else -> TextButton(onClick = requestDismiss) { Text("取消") }
                    }
                    Spacer(Modifier.widthIn(min = 12.dp))
                    Button(
                        onClick = onSave,
                        enabled = state.isReady && !state.isSaving && state.selectedCategoryId != null && !invalidRange,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.weight(1f).height(52.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        if (state.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Text("保存", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirmation) {
        DeleteRecordDialog(
            onDelete = {
                showDeleteConfirmation = false
                onDelete()
            },
            onDismiss = { showDeleteConfirmation = false },
        )
    }

    if (showDiscardConfirmation) {
        DiscardChangesDialog(
            onDiscard = {
                showDiscardConfirmation = false
                onDismiss()
            },
            onDismiss = { showDiscardConfirmation = false },
        )
    }

    // 保存时如果会整段盖掉已有记录，先让用户确认；同时预览裁剪和拆分。
    if (state.pendingOverwrite.isNotEmpty()) {
        OverlapConfirmDialog(
            categoryPath = state.tree::pathOf,
            plan = state.pendingPlan ?: return,
            isSaving = state.isSaving,
            errorMessage = state.errorMessage,
            onConfirm = onConfirmOverwrite,
            onDismiss = onCancelOverwrite,
        )
    }

    when (picker) {
        PickerTarget.StartDate -> DatePickerSheet(
            initialDate = state.startDate,
            onDismiss = { picker = null },
            onConfirm = { date ->
                picker = null
                onStartDateSelected(date)
            },
        )

        PickerTarget.EndDate -> DatePickerSheet(
            initialDate = state.endDate,
            onDismiss = { picker = null },
            onConfirm = { date ->
                picker = null
                onEndDateSelected(date)
            },
        )

        PickerTarget.StartTime -> TimePickerDialog(
            initialTime = state.startTime,
            onDismiss = { picker = null },
            onConfirm = { time ->
                picker = null
                onStartTimeSelected(time)
            },
        )

        PickerTarget.EndTime -> TimePickerDialog(
            initialTime = state.endTime,
            onDismiss = { picker = null },
            onConfirm = { time ->
                picker = null
                onEndTimeSelected(time)
            },
        )

        null -> Unit
    }
}
