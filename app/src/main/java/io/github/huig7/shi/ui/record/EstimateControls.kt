package io.github.huig7.shi.ui.record

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import io.github.huig7.shi.util.DateTimeFormat

@Composable
internal fun BoxScope.PendingChip(estimate: ActivityEstimate, name: String?, open: () -> Unit, cancel: () -> Unit) {
    var confirm by rememberSaveable(estimate.startAt) { mutableStateOf(false) }
    Surface(
        shape = CircleShape,
        shadowElevation = 3.dp,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 92.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = open, enabled = name != null, modifier = Modifier.weight(1f, fill = false)) {
                Column {
                    Text(name ?: "分类已不可用", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(DateTimeFormat.time(estimate.startAt) + " 开始 · 预估 ${estimate.minutes} 分钟",
                        style = MaterialTheme.typography.labelSmall)
                }
            }
            TextButton(onClick = { confirm = true }) { Text("取消") }
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("取消这次预估？") },
        text = { Text("将清除本次预估和随附备注，已保存的记录不受影响。") },
        confirmButton = { TextButton(onClick = cancel) { Text("取消预估") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("保留") } },
    )
}

@Composable
internal fun EstimateButton(state: RecordUiState, onBegin: (Int) -> Unit) {
    var show by rememberSaveable { mutableStateOf(false) }
    val id = state.selectedCategoryId
    FilledTonalButton(onClick = { show = true }, modifier = Modifier.height(52.dp), enabled = id != null && !state.isSaving) { Text("预估用时") }
    if (show && id != null) {
        var value by rememberSaveable { mutableStateOf("30") }
        val minutes = value.toIntOrNull()?.takeIf { it in 1..1440 }
        AlertDialog(
            onDismissRequest = { show = false },
            title = { Text("预估用时", Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
            text = {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(state.tree.pathOf(id), style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value, { if (it.length <= 4 && it.all(Char::isDigit)) value = it },
                        modifier = Modifier.width(164.dp), singleLine = true, isError = minutes == null,
                        textStyle = MaterialTheme.typography.headlineLarge.copy(textAlign = TextAlign.Center),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    Text("分钟", style = MaterialTheme.typography.labelLarge)
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                        listOf("15", "30", "45", "60").forEach { n ->
                            FilterChip(value == n, { value = n }, label = { Text(n) })
                        }
                    }
                    Text(if (minutes == null) "请输入 1 到 1440 分钟" else
                        "保留分类和备注。结束时点时间轴上的预估，确认实际用时后保存。",
                        style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                }
            },
            confirmButton = {
                TextButton(onClick = { minutes?.let(onBegin) }, enabled = minutes != null) { Text("开始") }
            },
            dismissButton = { TextButton(onClick = { show = false }) { Text("返回") } },
        )
    }
}
