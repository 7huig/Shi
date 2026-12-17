package io.github.huig7.shi.ui.data

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.huig7.shi.data.transfer.AutomaticBackup
import io.github.huig7.shi.domain.model.ImportMode
import io.github.huig7.shi.domain.model.LedgerSnapshot
import io.github.huig7.shi.util.DateTimeFormat

/** 打开 SAF 文件选择器时接受的 MIME：不同文件管理器对 .json 的声明不一致，多给几个。 */
private val ImportMimeTypes = arrayOf(
    "application/json",
    "text/plain",
    "application/octet-stream",
)

/**
 * 数据备份入口：导出（SAF 新建 .json）或导入（先选文件，再选导入方式）。
 * 具体的读写逻辑全部在 [DataTransferViewModel] 里，这里只负责 SAF 交互和状态展示。
 */
@Composable
fun DataTransferSection(
    viewModel: DataTransferViewModel,
    contentPadding: PaddingValues = PaddingValues(horizontal = 24.dp),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val directory = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) {
        if (it != null) viewModel.auto(context.applicationContext, it)
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) viewModel.export(context, uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.preview(context.applicationContext, uri)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(contentPadding),
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
        Spacer(Modifier.height(14.dp))
        if (state.busy) {
            CircularProgressIndicator(
                modifier = Modifier
                    .size(18.dp)
                    .semantics { contentDescription = "正在处理数据" },
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(10.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TransferButton(
                text = "导出数据",
                enabled = !state.busy,
                filled = true,
                onClick = {
                    val fileName = "时-" +
                        DateTimeFormat.isoDate(System.currentTimeMillis()) + ".json"
                    exportLauncher.launch(fileName)
                },
                modifier = Modifier.weight(1f),
            )
            TransferButton(
                text = "导入数据",
                enabled = !state.busy,
                filled = false,
                onClick = { importLauncher.launch(ImportMimeTypes) },
                modifier = Modifier.weight(1f),
            )
        }
        if (AutomaticBackup.recovery(context).exists()) {
            TextButton(enabled = !state.busy, onClick = { viewModel.preview(context.applicationContext, null) }) {
                Text("查看上次覆盖前的快照")
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("每日自动备份 · " + AutomaticBackup.status(context))
        Text("首次选择目录即备份，之后由系统择时执行。同一目录 24 小时内或数据未变时跳过。保留最近 5 份明文 JSON，含备注、周回顾和年度心愿。关闭后已有文件保留。",
            style = MaterialTheme.typography.bodySmall)
        Row {
            TextButton(enabled = !state.busy, onClick = { directory.launch(null) }) { Text("选择目录") }
            if (AutomaticBackup.status(context) != "未开启") {
                TextButton(enabled = !state.busy, onClick = { viewModel.auto(context.applicationContext, null) }) {
                    Text("关闭自动备份")
                }
            }
        }
        state.message?.let { message ->
            Spacer(Modifier.height(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.labelSmall,
                color = if (state.isError) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                },
            )
        }
    }

    state.preview?.let { snapshot ->
        ImportModeDialog(snapshot, state.span, state.mergeConflict, viewModel::dismiss) { viewModel.restore(context.applicationContext, it) }
    }
}

@Composable
private fun TransferButton(
    text: String,
    enabled: Boolean,
    filled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (filled) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.height(48.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Text(text = text, style = MaterialTheme.typography.labelLarge)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.height(48.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) {
            Text(text = text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun ImportModeDialog(
    snapshot: LedgerSnapshot,
    span: String,
    mergeConflict: String?,
    onDismiss: () -> Unit,
    onSelect: (ImportMode) -> Unit,
) {
    var confirm by rememberSaveable(snapshot.exportedAt) { mutableStateOf(false) }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("覆盖本机全部数据？") },
            text = { Text("将替换分类、记录、计划、周回顾和年度心愿，覆盖前自动保留一份本机恢复快照。进行中的预估会清除，不包含在快照中。") },
            confirmButton = { TextButton(onClick = { onSelect(ImportMode.REPLACE) }) { Text("确认覆盖") } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("返回") } },
        )
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("导入数据") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (snapshot.exportedAt > 0) Text("备份日期 " + DateTimeFormat.isoDate(snapshot.exportedAt))
                Text("${snapshot.categories.size} 个分类 · ${snapshot.events.size} 条记录 · ${snapshot.plans.size} 个计划")
                Text("${snapshot.guesses.size} 次周回顾 · ${snapshot.wishes.size} 个年度心愿")
                if (span.isNotEmpty()) Text(span)
                Spacer(Modifier.height(10.dp))
                if (mergeConflict != null) {
                    Text("暂停合并 · $mergeConflict", color = MaterialTheme.colorScheme.error)
                } else {
                    ImportModeOption(
                        title = "合并导入",
                        description = "复用同名同父分类，保留已有计划，跳过已导入记录。",
                        warning = false,
                        onClick = { onSelect(ImportMode.MERGE) },
                    )
                }
                Spacer(Modifier.height(10.dp))
                ImportModeOption(
                    title = "覆盖导入",
                    description = "替换现有数据，保留覆盖前的快照。",
                    warning = true,
                    onClick = { confirm = true },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        },
    )
}

@Composable
private fun ImportModeOption(
    title: String,
    description: String,
    warning: Boolean,
    onClick: () -> Unit,
) {
    val accent = if (warning) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
