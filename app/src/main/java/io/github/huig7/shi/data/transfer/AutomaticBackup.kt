package io.github.huig7.shi.data.transfer

import java.security.MessageDigest
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import android.app.job.*
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.content.edit
import androidx.core.net.toUri
import io.github.huig7.shi.TimeLogApplication
import io.github.huig7.shi.data.repository.TimeLogRepository
import java.io.File
import java.io.IOException
import kotlinx.coroutines.*

/** 仅轮换本应用在当前目录成功创建并登记的文件，手动导出的备份永远不参与清理。 */
object AutomaticBackup {
    private val lock = Mutex()
    private const val JOB_ID = 781
    private const val FLAGS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    private fun prefs(context: Context) = context.getSharedPreferences("backup", Context.MODE_PRIVATE)
    fun status(context: Context): String {
        val p = prefs(context)
        return if (!p.contains("folder")) "未开启" else p.getString("status", null) ?: "等待首次备份"
    }

    fun schedule(context: Context) {
        if (!prefs(context).contains("folder")) return
        val scheduler = context.getSystemService(JobScheduler::class.java)
        if (scheduler.getPendingJob(JOB_ID) == null) {
            val job = JobInfo.Builder(JOB_ID, ComponentName(context, BackupJob::class.java))
                .setPersisted(true).setPeriodic(24 * 3600_000L).setRequiresStorageNotLow(true).build()
            check(scheduler.schedule(job) == JobScheduler.RESULT_SUCCESS)
        }
    }

    suspend fun configure(context: Context, folder: Uri?) = lock.withLock {
        val p = prefs(context)
        val previous = p.getString("folder", null)?.let(Uri::parse)
        if (folder != null) context.contentResolver.takePersistableUriPermission(folder, FLAGS)
        context.getSystemService(JobScheduler::class.java).cancel(JOB_ID)
        p.edit {
            putString("folder", folder?.toString())
            remove("status")
        }
        if (previous != null && previous != folder) {
            runCatching { context.contentResolver.releasePersistableUriPermission(previous, FLAGS) }
        }
        schedule(context)
    }

    suspend fun run(context: Context, repository: TimeLogRepository) = lock.withLock {
        val p = prefs(context)
        val key = p.getString("folder", null) ?: return@withLock
        val folder = key.toUri()
        val resolver = context.contentResolver
        val parent = DocumentsContract.buildDocumentUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder))
        val temp = File(context.cacheDir, "automatic-backup.tmp")
        val history = p.getString("files:$key", "").orEmpty().lines().filter { it.isNotBlank() }
        try {
            val now = System.currentTimeMillis()
            val last = p.getLong("success:$key", 0L)
            val exists = history.lastOrNull()?.let {
                try {
                    resolver.query(it.toUri(), arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID),
                        null, null, null)?.use { cursor -> cursor.moveToFirst() }
                } catch (_: java.io.FileNotFoundException) {
                    false
                }
            } == true
            if (exists && recentlyBackedUp(now, last)) {
                p.edit { putString("status", "上次成功 ${stamp(last)}") }
                return@withLock
            }
            val digest = MessageDigest.getInstance("SHA-256")
            temp.bufferedWriter().use { repository.export(it, digest) }
            val fingerprint = android.util.Base64.encodeToString(digest.digest(), android.util.Base64.NO_WRAP)
            if (exists && p.getString("digest:$key", null) == fingerprint) {
                p.edit { putString("status", "数据无变化，上次成功 ${stamp(last)}") }
                return@withLock
            }
            currentCoroutineContext().ensureActive()
            val name = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm"))
            val uri = DocumentsContract.createDocument(resolver, parent, "application/json",
                "时-自动备份-$name.json") ?: throw IOException()
            try {
                val stream = resolver.openOutputStream(uri, "wt") ?: throw IOException()
                stream.use { output -> temp.inputStream().use { it.copyTo(output) } }
                currentCoroutineContext().ensureActive()
            } catch (error: Throwable) {
                runCatching { DocumentsContract.deleteDocument(resolver, uri) }
                throw error
            }
            val files = history + uri.toString()
            p.edit(commit = true) {
                putLong("success:$key", now)
                putString("digest:$key", fingerprint)
                putString("files:$key", files.joinToString("\n"))
                putString("status", "上次成功 ${stamp(now)}")
            }
            val leftovers = files.dropLast(5).filterNot {
                runCatching { DocumentsContract.deleteDocument(resolver, it.toUri()) }.getOrDefault(false)
            }
            p.edit {
                putString("files:$key", (leftovers + files.takeLast(5)).joinToString("\n"))
                if (leftovers.isNotEmpty()) putString("status", "上次成功 ${stamp(now)}，部分旧文件未清理")
            }
        } catch (error: Exception) {
            if (error !is CancellationException) {
                p.edit { putString("status", "备份失败，请检查目录权限和剩余空间") }
            }
            throw error
        } finally {
            temp.delete()
        }
    }

    internal fun recentlyBackedUp(now: Long, last: Long) =
        last > 0L && now - last in 0 until 24 * 3600_000L

    private fun stamp(millis: Long) = java.time.Instant.ofEpochMilli(millis)
        .atZone(java.time.ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))

    fun recovery(context: Context) = File(context.noBackupFilesDir, "before-replace.json")

    suspend fun retainCurrent(context: Context, repo: TimeLogRepository) {
        val target = recovery(context)
        val temp = File(context.noBackupFilesDir, "before-replace.tmp")
        try {
            temp.bufferedWriter().use { repo.export(it) }
            if (!temp.renameTo(target)) throw IOException("无法保存恢复快照")
        } finally {
            temp.delete()
        }
    }
}

class BackupJob : JobService() {
    private var job: Job? = null
    override fun onStartJob(params: JobParameters): Boolean {
        job = CoroutineScope(Dispatchers.Main).launch {
            val failed = runCatching {
                withContext(Dispatchers.IO) { AutomaticBackup.run(application, (application as TimeLogApplication).repository) }
            }.isFailure
            if (isActive) jobFinished(params, failed)
        }
        return true
    }
    override fun onStopJob(params: JobParameters): Boolean {
        job?.cancel()
        return true
    }
}
