package io.github.huig7.shi.ui.data

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.huig7.shi.data.repository.TimeLogRepository
import io.github.huig7.shi.data.transfer.*
import io.github.huig7.shi.domain.model.ImportMode
import io.github.huig7.shi.domain.model.LedgerSnapshot
import io.github.huig7.shi.util.DateTimeFormat
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 导入 / 导出的状态：busy 期间按钮禁用，message 直接显示在卡片里。 */
data class DataTransferState(
    val preview: LedgerSnapshot? = null,
    val span: String = "",
    val mergeConflict: String? = null,
    val busy: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false,
)

/** SAF 流式导入导出。在 IO 线程校验一次，确认后提交同一份快照。 */
class DataTransferViewModel(
    private val repository: TimeLogRepository,
    private val onReplaced: () -> Unit,
) : ViewModel() {

    private val _state = MutableStateFlow(DataTransferState())
    val state: StateFlow<DataTransferState> = _state.asStateFlow()

    private fun perform(operation: String, work: suspend () -> DataTransferState) {
        if (_state.value.busy) return
        _state.value = DataTransferState(busy = true)
        viewModelScope.launch {
            _state.value = try {
                withContext(Dispatchers.IO) { work() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val reason = when (e) {
                    is SecurityException -> "没有访问该文件的权限"
                    is IllegalArgumentException -> e.message ?: "数据无效"
                    else -> "请检查备份格式、文件权限及可用空间"
                }
                DataTransferState(message = "$operation 失败，$reason", isError = true)
            }
        }
    }

    fun export(context: Context, uri: Uri) = perform("导出") {
        val output = context.contentResolver.openOutputStream(uri, "wt") ?: throw IOException()
        output.bufferedWriter().use { repository.export(it) }
        DataTransferState(message = "已导出")
    }

    fun preview(context: Context, uri: Uri?) = perform("读取") {
        val input = if (uri == null) AutomaticBackup.recovery(context).inputStream()
            else context.contentResolver.openInputStream(uri) ?: throw IOException()
        val snapshot = input.bufferedReader().use(BackupStream::read)
        val span = if (snapshot.events.isEmpty()) "" else {
            val start = snapshot.events.minOf { it.startAt }
            val end = snapshot.events.maxOf { it.endAt }
            DateTimeFormat.isoDate(start) + " 至 " + DateTimeFormat.isoDate(end)
        }
        DataTransferState(preview = snapshot, span = span, mergeConflict = repository.mergeConflict(snapshot))
    }

    fun dismiss() { if (!_state.value.busy) _state.value = DataTransferState() }

    fun restore(context: Context, mode: ImportMode) {
        val snapshot = _state.value.preview ?: return
        perform("导入（写入 0 条，跳过 0 条，失败 ${snapshot.events.size} 条，整批取消）") {
            val restore = io.github.huig7.shi.domain.usecase.RestoreBackupUseCase(repository)
            val result = restore(snapshot, mode) { AutomaticBackup.retainCurrent(context, repository) }
            if (mode == ImportMode.REPLACE) withContext(Dispatchers.Main.immediate) { onReplaced() }
            val plans = if (snapshot.plans.isEmpty()) "" else "。未采用的备份计划 ${result.skippedPlans} 个"
            DataTransferState(message = "记录写入 ${result.inserted} 条，跳过 ${result.skipped} 条，失败 0 条$plans")
        }
    }

    fun auto(context: Context, folder: Uri?) = perform("设置自动备份") {
        AutomaticBackup.configure(context, folder)
        if (folder != null) AutomaticBackup.run(context, repository)
        DataTransferState(message = if (folder == null) "已关闭自动备份" else "已开启自动备份")
    }

    companion object {
        fun factory(repository: TimeLogRepository, onReplaced: () -> Unit): ViewModelProvider.Factory = viewModelFactory {
            initializer { DataTransferViewModel(repository, onReplaced) }
        }
    }
}
